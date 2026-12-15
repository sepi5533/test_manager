# CpadAsocPopup 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.31. `CpadAsocPopupController`(`/cpad/asoc/popup/*`)는 광고심의 건의 **협회정보(협회심의필번호)** 를 등록·조회·수정·삭제하는 팝업 프로그램입니다. 현업 메뉴(협회심의필번호 등록)는 **등록**을, 관리부서 메뉴(준법심의 및 현황)는 **조회·수정·삭제**를 맡아 같은 URL 묶음을 나눠 씁니다. 또 `CpadAsocPopupService.list`는 진입 Controller 2개가 직접 주입받아 상세 화면의 협회정보 목록(`asocList`)을 만듭니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_020304 | 내부통제 관리 > 광고선전물 심의 > 협회심의필번호 등록 | 현업 CPS (COM_005_003) | 팝업(등록) + ajax 호출(목록 갱신) + Service 호출(진입 시 목록) | `/cpad/asoc/popup/regist.do`, `insert.do`, `view.do`(insert 후 redirect), `ajaxListAll.do` | cpad/asoc/CpadAsocView.jsp:L214,L311~L315,L336~L353 / CpadAsocPopupRegist.jsp:L78 / CpadAsocPopupView.jsp:L61~L73 |
| CPW_020301 | 내부통제 관리 > 광고선전물 심의 > 준법심의 및 현황 | 관리부서 CPW (COM_005_002) | 팝업(상세·수정) + ajax 호출(목록·삭제) + Service 호출 | `/cpad/asoc/popup/view.do`, `modify.do`, `update.do`, `ajaxListAll.do`, `ajaxDelete.do` | cpad/dlbrtsttus/CpadDlbrtsttusView.jsp:L251~L255,L341~L345,L372~L392,L394~L402 / CpadAsocPopupView.jsp:L52~L54 / CpadAsocPopupRegist.jsp:L78 |

출처: 메뉴 blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L69(CPW_020301),L207(CPS_020304). (이하 경로 표기에서 `blueit/cpms/src/main/java/com/tyli/cpms/`, `blueit/cpms/WebContent/WEB-INF/jsp/`, `blueit/cpms/src/main/resources/sqlmap/mappers/oracle/`는 생략)

**Service 공유 (Controller 밖 사용처)** — 상세 화면 진입 시 `CpadAsocPopupService.list(advrtsDlbrtId)`로 `asocList`를 만듭니다.

| 사용 Controller | 메뉴 | 호출 위치 | 조건 |
|---|---|---|---|
| CpadAsocController.addViewReference | CPS_020304 | cpad/asoc/CpadAsocController.java:L65~L67 | 항상 |
| CpadDlbrtsttusController.addViewReference | CPW_020301 | cpad/dlbrtsttus/CpadDlbrtsttusController.java:L64~L74 | 단계 `CPW_118_004`(최종완료) **이고** `asocDlbrtAt = 'Y'`일 때만 |

### 메뉴별 동작 분기

서버(Controller·Service·SQL)에는 메뉴·부서 구분에 따른 분기가 **없습니다**. 차이는 모두 화면(JSP)에서 만듭니다.

| 분기 지점 | CPS_020304 (협회심의필번호 등록, 현업) | CPW_020301 (준법심의 및 현황, 관리부서) | 출처 |
|---|---|---|---|
| 협회정보 탭 노출 | 항상 | `cpadRequstVO.asocDlbrtAt eq 'Y'`일 때만 | CpadAsocView.jsp:L97,L211 / CpadDlbrtsttusView.jsp:L103,L228 |
| 등록(추가) 버튼 | 있음 → `regist.do` 팝업 | **없음** | CpadAsocView.jsp:L214 / CpadDlbrtsttusView.jsp:L229~L262 (추가 버튼 없음) |
| 상세 팝업 `modifyAt` 파라미터 | `"N"` → 상세 팝업에 수정 버튼 숨김 | `"Y"` → 수정 버튼 노출 | CpadAsocView.jsp:L319 / CpadDlbrtsttusView.jsp:L342; CpadAsocPopupView.jsp:L52~L54 |
| 행 삭제 버튼 | **없음** (`fn_delete` 함수는 정의만 있고 호출하는 버튼 없음) | 행마다 삭제 버튼 → `ajaxDelete.do` | CpadAsocView.jsp:L325~L333 / CpadDlbrtsttusView.jsp:L255,L384,L394~L402 |
| 목록 행 | 제목·번호·등록일·등록자 4열 | 4열 + 삭제열 | CpadAsocView.jsp:L344~L348 / CpadDlbrtsttusView.jsp:L380~L385 |
| 저장 후 부모 갱신 | 팝업이 `opener.fn_asocPopupList()` 호출 → 부모가 `ajaxListAll.do` 재조회 | 동일 (같은 이름의 함수를 각 부모 JSP가 각자 정의) | CpadAsocPopupView.jsp:L69~L73; CpadAsocView.jsp:L336; CpadDlbrtsttusView.jsp:L372 |

`modifyAt`는 화면 제어용 파라미터일 뿐이며, `modify.do`·`update.do`·`ajaxDelete.do`는 서버에서 메뉴·부서·작성자를 검증하지 않습니다(8장).

### 교차 참조

- 짝 프로그램 **CpadDscndtaPopup**(확정자료, `/cpad/dscndta/popup/*`, No.32)와 구조가 같습니다(같은 시기 복제 코드). 두 프로그램을 함께 전환하는 것이 효율적입니다. → [CpadDscndtaPopup_pgm_request.md](CpadDscndtaPopup_pgm_request.md)
- 같은 광고심의 건의 의견 팝업 **CpadAcptncOpn**(No.8)과 부모 화면(CpadAsocView, CpadDlbrtsttusView)을 공유합니다. 팝업 이름(`"acptnc"`)도 같아 협회정보 팝업과 의견 팝업이 같은 창을 재사용합니다(`goPopupPost(..., "acptnc")`). → [CpadAcptncOpn_pgm_request.md](CpadAcptncOpn_pgm_request.md), [CpadAcptnc_pgm_request.md](CpadAcptnc_pgm_request.md). 출처: CpadAsocView.jsp:L314,L321
- 같은 패키지의 `CpadAsocController`(`/cpad/asoc/*`)와 URL이 겹치지 않습니다. 클래스 패턴 `/cpad/asoc/popup/*`와 `/cpad/asoc/*`는 세그먼트 수가 달라 AntPathMatcher에서 서로 매칭되지 않습니다. 출처: CpadAsocPopupController.java:L22, cosy/generic/GenericController.java:L889~L893
- 협회정보 테이블(TB_CPAD_DLBRT_ASOCINFO)은 이 프로그램만 씁니다(쓰기). 읽기는 CpadAsocMapper.xml(목록의 협회심의번호 XMLAGG, `srchTy='ano'` 검색, 협회정보 조인)과 CpadDlbrtsttusMapper.xml도 합니다. 출처: cpad/asoc/CpadAsocMapper.xml:L48~L50,L83~L86,L170~L171; cpad/dlbrtsttus/CpadDlbrtsttusMapper.xml:L61,L102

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpadAsocPopupController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 팝업 JSP 2개(CpadAsocPopupRegist/View)와 부모 화면 2개의 협회정보 탭은 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpadAsocPopupController(117줄), CpadAsocPopupService(7줄), CpadAsocPopupServiceImpl(14줄), CpadAsocPopupMapper(10줄), CpadAsocPopupVO(82줄), cpad/asoc/CpadAsocPopupMapper.xml(115줄, SQL 5개), 검증 규칙 validator/cpad/asoc/CpadAsocPopup.xml |
| 제외 범위 | CpadAsocController(협회심의필번호 등록 진입, 별개 프로그램), CpadDlbrtsttus(준법심의 및 현황), CpadDscndtaPopup(별도 문서), GenericController/GenericServiceImpl, 첨부파일 공통 |
| 전환 원칙 | 협회정보 CRUD 로직은 유지, 상속으로 생긴 미사용 URL은 제거, 메뉴별 기능 분리(현업=등록, 관리=수정·삭제)를 서버 권한으로 명시 |
| 전제 조건 | DB 스키마(TB_CPAD_DLBRT_ASOCINFO) 변경 없음 |
| 제약 사항 | 두 메뉴 화면이 같은 목록·상세 API를 쓰므로 계약을 메뉴 공통으로 고정 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| 협회정보(ASOCINFO) | 광고심의 건에 대해 협회 심의 결과(승인여부·승인일자·협회심의번호·제목·의견·첨부)를 기록. TB_CPAD_DLBRT_ASOCINFO, PK(ADVRTS_DLBRT_ID, ASOCINFO_SN) (DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql:L5030~L5048) |
| asocDlbrtAt | 광고심의 건의 "협회심의 대상 여부". Y일 때만 관리부서 화면에 협회정보 탭이 보임 |
| 단계 CPW_118_004 | 광고심의 최종완료 단계. 관리부서 화면은 이 단계에서만 협회정보·확정자료 목록을 조회 (CpadDlbrtsttusController.java:L64) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpadAsocPopupController.java:L3 |
| 퍼시스턴스 | MyBatis | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3(tilespopup) | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

공통 기준선과 같습니다. `@SessionAttributes(types=CpadAsocPopupVO.class)`로 VO를 세션에 보관합니다. 출처: CpadAsocPopupController.java:L23

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpad.asoc (이 문서 범위) | 협회정보 팝업 | 5 (CpadAsocPopup*) | 같은 패키지에 CpadAsoc* 5개(진입 프로그램) 별도 |
| com.tyli.cpms.cpad.dlbrtsttus (사용처) | 준법심의 및 현황 | CpadDlbrtsttusController | Service 직접 주입 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller / Service / ServiceImpl / Mapper / VO |
| Controller 수 / URL 수 | 1 / 상속 24 (오버라이드 5: regist, view, modify, ajaxListAll, ajaxDelete) | 화면에서 실제 호출 7 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 5 | select 2, insert 1, update 1, delete 1 |
| JSP 수 | 2 (팝업) | 부모 화면 2개는 다른 프로그램 소유 |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte:egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpadAsocPopupController.java:L18~L19 |
| 2 | egovframework.rte:egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap(list resultType) | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpadAsocPopupMapper.java:L5,L7; XML:L6 |
| 3 | commons-validator | 미확인 | 서버·클라이언트 검증 | Bean Validation | Boot 관리 | 대체 | validator/cpad/asoc/CpadAsocPopup.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| 해당 없음(직접 사용분) | - | - | - | paginator·POI 사용 안 함(목록 전체 조회, 엑셀 없음) |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 (import 전수 확인).

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | 제목·의견 입력 치환 | 출력 이스케이프 + 입력 검증 | web.xml:L51 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | URL 인가(TB_COSY_RSC) | SecurityFilterChain | web.xml:L101 |
| Servlet | DispatcherServlet | - | *.do | /api/... | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice + `*Impl.*` pointcut | insert/update/delete(첨부 + SQL) 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-mapper.xml | MapperConfigurer | CpadAsocPopupMapper 등록 | @MapperScan | 변경 | 공통 기준선 |
| context-validator.xml | beanValidator | CpadAsocPopup.xml 규칙 | Bean Validation | 대체 | 공통 기준선 |
| layout.xml (Tiles) | `tilespopup/**`, `tilessub/**` | 팝업·서브 레이아웃 | 제거 | 제거 | WebContent/WEB-INF/config/tiles/layout.xml |

### 4.3 Properties·환경별 설정

이 프로그램 전용 설정 키는 없습니다. 팝업 제목 메시지 키 `cpw.cpad.asoc.info`만 사용합니다. 출처: CpadAsocPopupController.java:L37,L57,L73

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<T,S> | 상속(4-인자 생성자) | CpadAsocPopupController.java:L24,L27 | URL 24개 자동 생성, 팝업 뷰 경로 지정 | 상속 제거, 협회정보 API 5개 명시 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속(오버라이드 없음) | CpadAsocPopupServiceImpl.java:L8 | list/view/insert/update/delete 공통 처리(첨부 포함) | @Service에서 명시 구현 | 중 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애너테이션 | CpadAsocPopupMapper.java:L5,L7 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 결과 | XML:L6 (list resultType) | 목록 | DTO | 하 |
| BaseException / EgovBizException | throws·catch | CpadAsocPopupController.java:L31~L109 | 예외 | 업무 예외 | 하 |
| EgovMessageSource | 상속 주입 | CpadAsocPopupController.java:L37,L57,L73,L95,L100 | 팝업 제목, 삭제 메시지 | MessageSource 또는 프론트 i18n | 하 |
| EgovUserDetailsHelper(간접) | CommonVO 초기화 | cocm/com/CommonVO.java:L126,L129 | 작성자 ID·이력시작일(suserId, suserBgnde) | 인증 주체 주입 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y | 협회정보 첨부(UNITY_ID), 화면에서 필수 | 업로드 API | GenericServiceImpl.java:L111~L113,L124~L126,L143 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | **사용 안 함** (요청에 `sanctnVriablNm`이 없어 getSanctnId·comSanctn이 아무 것도 하지 않음) | 결재 호출 제거 | SanctnServiceImpl.java:L73~L76,L104~L110; 팝업 JSP에 결재선 include 없음 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 기준 |
| API 위치 | 독립 Controller 유지 / 광고심의 하위 리소스로 통합 | 하위 리소스 권고 (`/api/cpad/dlbrt/{advrtsDlbrtId}/asoc-infos`) | CpadAcptncOpn 문서의 `/api/cpad/dlbrt/{id}/opinions`와 같은 계층 |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 기준선과 같습니다. 전용 DataSource 없음.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cpad/asoc/CpadAsocPopupMapper.xml | MyBatis 3 | CpadAsocPopupMapper (GenericMapper 상속, 추가 메서드 없음) | 5 | NVL, SYSDATE, TO_CHAR, TO_DATE | 채번 서브쿼리 개선 후 유지 | 하 | src/main/resources/sqlmap/mappers/oracle/cpad/asoc/CpadAsocPopupMapper.xml |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 주요 조건·특징 | Oracle 종속 | 호출 위치 | 출처 |
|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPAD_DLBRT_ASOCINFO ⟕ TB_COSY_PSN_USER_HIST(작성자명) | `ADVRTS_DLBRT_ID = #{advrtsDlbrtId}`, `ORDER BY UPD_DT DESC`. CONFM_DE를 YYYY-MM-DD로 변환 | TO_CHAR, TO_DATE | ajaxListAll.do, CpadAsocController·CpadDlbrtsttusController의 asocList, (상속) list/listAll/ajaxList | XML:L6~L28 |
| view | select (CpadAsocPopupVO) | 위와 동일 | advrtsDlbrtId + asocinfoSn | TO_CHAR, TO_DATE | view.do, modify.do, (상속) ajaxView | XML:L31~L53 |
| insert | insert | TB_CPAD_DLBRT_ASOCINFO | `ASOCINFO_SN = (SELECT NVL(MAX(ASOCINFO_SN),0)+1 ... WHERE 심의ID)` 서브쿼리 채번, WRTER_ID·RGS/UPD_USER_ID = `#{suserId}`, WRTER_BGNDE = `#{suserBgnde}`, CONFM_DE는 `REPLACE(#{confmDe},'-','')` | NVL, SYSDATE | insert.do, (상속) ajaxInsert | XML:L56~L90 |
| update | update | TB_CPAD_DLBRT_ASOCINFO | 승인여부·일자·번호·제목·의견·UNITY_ID 변경 + **WRTER_ID·WRTER_BGNDE를 수정자로 덮어씀** | SYSDATE | update.do, (상속) ajaxUpdate | XML:L93~L107 |
| delete | delete | TB_CPAD_DLBRT_ASOCINFO | PK 2개 조건, 작성자·부서 조건 없음 | - | ajaxDelete.do, (상속) delete.do | XML:L110~L114 |

**${} 사용 위치 (SQL Injection 위험)**: 없음 (전수 검색). 이 프로그램은 PageBounds 페이징을 쓰지 않습니다(ajaxListAll은 `service.list(vo)`, GenericServiceImpl.java:L63~L77). 요청에 `sortString`을 넣으면 paginator `Order.formString`으로 정렬이 적용되는 경로가 있으므로(GenericServiceImpl.java:L72~L73) paginator의 정렬 문자열 검증 방식은 확인 필요.

GenericMapper에는 있으나 XML에 SQL id가 **없는** 메서드: `duplchk`, `save`, `updateSttus`. 해당 상속 URL은 호출 시 실패합니다(7.1 B).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice rollback-for=Exception + @Transactional(GenericServiceImpl) | CpadAsocPopupServiceImpl(상속 메서드 전체) | @Transactional | GenericServiceImpl.java:L26 |
| insert/update 처리 단위 | 첨부 저장(fileService.comFile "S") → 결재 ID(무동작) → SQL → 결재 등록(무동작) | 한 트랜잭션 | 첨부 저장 + SQL만 | GenericServiceImpl.java:L110~L133 |
| delete 처리 단위 | 첨부 삭제(comFile "D") → 결재 삭제(무동작) → SQL | 한 트랜잭션 | 첨부 삭제 명시 | GenericServiceImpl.java:L142~L146 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 협회정보 순번 ASOCINFO_SN | INSERT 서브쿼리 `NVL(MAX(ASOCINFO_SN),0)+1` (심의ID 단위). 동시 등록 시 같은 값을 읽어 PK 위반 가능 | TB_CPAD_DLBRT_ASOCINFO | PK 위반 재시도 또는 행 잠금, 생성 키 반환 (XML:L74~L76) |
| 등록 후 키 반환 | selectKey 없음 → insert 후 VO의 asocinfoSn이 비어 있음. insert 후 redirect된 view.do는 asocinfoSn 없이 조회 → 결과 없음(팝업은 resultCd S면 바로 닫히므로 화면 영향 없음) | - | 생성 키를 응답에 포함 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

뷰 경로 규칙: 4-인자 생성자 `super(VO, Service, "/cpad/asoc/", "CpadAsocPopup")` → `pathBase=/cpad/asoc/`, `filePath=tilessub/cpad/asoc/`, `fileSuffix=CpadAsocPopup`, `urlBase=/cpad/asoc/popup` (GenericController.java:L84~L91,L889~L893,L906~L915). 오버라이드한 regist/view/modify는 `tilespopup` + pathBase + fileSuffix로 팝업 레이아웃을 직접 지정합니다. 권한 등록 열은 TB_COSY_RSC 등록 여부(INSERT_CPSOL_MENU.sql:L1062~L1068, 메뉴 연결 L2437~L2446).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| CpadAsocPopupController(오버라이드) | /cpad/asoc/popup/regist.do | POST(goPopupPost) | String(뷰) | tilespopup/cpad/asoc/CpadAsocPopupRegist (advrtsDlbrtId만 유지, 나머지 초기화) | CPS_020304 "추가" 버튼, 저장 실패 시 재진입 | CPS_020304_06 | 화면 전용 → API 불필요(프론트 폼) | 제거 | CpadAsocPopupController.java:L30~L39; CpadAsocView.jsp:L311~L315; CpadAsocPopupView.jsp:L64~L65 |
| CpadAsocPopupController(상속) | /cpad/asoc/popup/insert.do | POST(multipart) | ModelAndView(RedirectView) | 성공·실패 모두 `/cpad/asoc/popup/view.do` redirect + Flash(resultCd). 검증 실패 시 `tilessub/cpad/asoc//CpadAsocPopupRegist`(서브 레이아웃) | 등록 팝업 "저장"(CPS_020304) | CPS_020304_08 | POST /api/cpad/dlbrt/{advrtsDlbrtId}/asoc-infos (생성 asocinfoSn 반환) | 변경 | GenericController.java:L308~L332; CpadAsocPopupRegist.jsp:L65~L79 |
| CpadAsocPopupController(오버라이드) | /cpad/asoc/popup/view.do | POST(goPopupPost)/redirect | String(뷰) | tilespopup/cpad/asoc/CpadAsocPopupView. `modifyAt`을 요청값으로 유지. Flash resultCd S면 `opener.fn_asocPopupList()` 후 닫기, F면 regist.do 재진입 | CPW_020301·(CPS_020304 행 클릭) 상세, insert/update 후 redirect | CPS_020304_05 | GET /api/cpad/dlbrt/{id}/asoc-infos/{asocinfoSn} | 변경 | CpadAsocPopupController.java:L41~L59; CpadAsocView.jsp:L318~L322; CpadDlbrtsttusView.jsp:L341~L345; CpadAsocPopupView.jsp:L59~L73 |
| CpadAsocPopupController(오버라이드) | /cpad/asoc/popup/modify.do | POST(goAction) | String(뷰) | 조회 후 tilespopup/.../CpadAsocPopupRegist (registFlag=update) | 상세 팝업 "수정"(modifyAt=Y, CPW_020301만) | CPS_020304_07 | 화면 전용 → 상세 API 재사용 | 제거 | CpadAsocPopupController.java:L61~L75; CpadAsocPopupView.jsp:L52~L54 |
| CpadAsocPopupController(상속) | /cpad/asoc/popup/update.do | POST(multipart) | ModelAndView(RedirectView) | `/cpad/asoc/popup/view.do` redirect + Flash | 수정 팝업 "저장"(CPW_020301) | CPS_020304_09 | PUT /api/cpad/dlbrt/{id}/asoc-infos/{asocinfoSn} | 변경 | GenericController.java:L343~L367; CpadAsocPopupRegist.jsp:L78 |
| CpadAsocPopupController(오버라이드) | /cpad/asoc/popup/ajaxListAll.do | POST(goAjax) | ModelAndView(jsonView) | `{list:[...]}` | CPS_020304·CPW_020301 `fn_asocPopupList()` | CPS_020304_04 | GET /api/cpad/dlbrt/{id}/asoc-infos | 변경 | CpadAsocPopupController.java:L78~L89 (상속 메서드 L494와 동작 동일, 중복 정의); CpadAsocView.jsp:L338; CpadDlbrtsttusView.jsp:L374 |
| CpadAsocPopupController(오버라이드) | /cpad/asoc/popup/ajaxDelete.do | POST(goAjax) | ModelAndView(jsonView) | `{resultCd, message}` | CPW_020301 행 삭제 | CPS_020304_10 | DELETE /api/cpad/dlbrt/{id}/asoc-infos/{asocinfoSn} | 변경 | CpadAsocPopupController.java:L91~L109 (상속 L669와 동일); CpadDlbrtsttusView.jsp:L394~L402 |

**(B) 상속으로 생기지만 화면에서 쓰지 않는 URL**

| URL | 결과 (소스 기준) | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|
| /cpad/asoc/popup/list.do, search.do, listAll.do, searchAll.do | 실패: 조회는 되나 뷰 `tilessub/cpad/asoc//CpadAsocPopupList` JSP 없음 | 미등록 | 제거 | GenericController.java:L143,L174,L840 |
| /cpad/asoc/popup/delete.do | 삭제 후 `/cpad/asoc/popup/list.do` redirect → 목록 JSP 없음 | 미등록 | 제거 | L407, L846 |
| /cpad/asoc/popup/save.do, ajaxSave.do | 실패(`save` SQL 없음) | 미등록 | 제거 | L273, L537 |
| /cpad/asoc/popup/updateSttus.do, ajaxUpdateSttus.do | 실패(`updateSttus` SQL 없음) | 미등록 | 제거 | L378, L642 |
| /cpad/asoc/popup/ajaxDuplChk.do | 실패(`duplchk` SQL 없음) | 미등록 | 제거 | L436 |
| /cpad/asoc/popup/ajaxList.do, ajaxView.do | 동작(JSON) | 미등록 | 제거 | L472, L515 |
| /cpad/asoc/popup/ajaxInsert.do, ajaxUpdate.do | 동작(insert/update와 같은 저장, JSON) | 미등록 | 제거(정식 API로 통합) | L572, L607 |
| /cpad/asoc/popup/exceldown.do | 빈 응답(오버라이드 없음) | 미등록 | 제거 | L697~L701 |
| /cpad/asoc/popup/exceldownJxls.do, exceldownJsp.do | 실패(템플릿·JSP 없음) | 미등록 | 제거 | L710, L739 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpad/asoc/popup/{동작}.do | /api/cpad/dlbrt/{advrtsDlbrtId}/asoc-infos[/{asocinfoSn}] |
| 요청 파라미터 | @ModelAttribute VO + multipart | JSON DTO (confmAt, confmDe, asocDlbrtNo, asocinfoSj, asocOpn, unityId), 첨부는 업로드 API |
| 응답 형식 | 팝업 JSP + Flash, opener 콜백(`fn_asocPopupList`) | { code, message, data }, 프론트 상태 갱신 |
| 오류 응답 | view·ajaxListAll 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | 없음(전체) | 유지(건수 적음) |
| 날짜 형식 | CONFM_DE 'YYYY-MM-DD' ↔ 저장 시 '-' 제거(8자리) | ISO-8601 date |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS = {} | WebDataBinder | 차단 필드 없음 → `suserId`·`suserBgnde`가 요청으로 덮어써져 WRTER_ID·RGS/UPD_USER_ID 위조 가능 | 이 Controller 전체 | 요청 DTO에서 제외 | CpadAsocPopupController.java:L111~L116 |
| @SessionAttributes(types=CpadAsocPopupVO) | 세션 | modify.do가 세션에 VO를 넣고 update.do가 그 세션 VO에 바인딩. 수정 폼에 `asocinfoSn` hidden이 없는데도 update가 되는 것은 세션 VO의 asocinfoSn 덕분으로 보임(확인 필요). 같은 세션에서 팝업 2개를 열면 값이 섞일 수 있음 | 이 Controller 전체 | 제거, 키는 URL 경로로 전달 | CpadAsocPopupController.java:L23; CpadAsocPopupRegist.jsp:L7~L10 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| view·modify·ajaxListAll: 예외 로그 후 삼킴 → 빈 화면·빈 목록 | CpadAsocPopupController.java:L52~L56,L68~L72,L83~L87 | 오류 응답 |
| view: 조회 결과가 없으면 `vo.setModifyAt` NPE → Exception으로 삼킴 → 빈 팝업 | CpadAsocPopupController.java:L47~L49 | 404 응답 |
| insert/update: 예외 메시지 Flash → View에서 F면 regist.do 재진입(수정 중 실패해도 **등록 화면**으로 감) | GenericController.java:L320~L331,L355~L366; CpadAsocPopupView.jsp:L64~L65 | 422/500 + 메시지, 입력 유지 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 협회정보 첨부 업로드 | 등록·수정 팝업 `/file/fileUpload.do` include → insert/update 시 GenericServiceImpl이 fileService.comFile("S"). 첨부 1건 이상 화면 필수 | 파라미터 미지정(공통 기본값, 확인 필요) | 업로드 API, 필수·제한을 서버에서 검증 (CpadAsocPopupRegist.jsp:L47~L54,L70~L75) |
| 첨부 조회 | 상세 팝업 `/file/fileList.do` | - | 파일 목록 API (CpadAsocPopupView.jsp:L41~L48) |
| 첨부 삭제 | ajaxDelete가 comFile("D")를 부르지만 요청에 `fileVriablNm`이 없어 첨부가 지워지지 않는 것으로 보임 → 고아 첨부 발생(확인 필요) | - | 삭제 시 첨부 함께 삭제 (GenericServiceImpl.java:L143; cocm/file/FileServiceImpl.java:L61~L64) |
| 엑셀 | 없음 | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 팝업 → 부모 갱신 | AS-IS는 `eval("opener.fn_asocPopupList()")`로 두 부모 화면의 함수 이름에 의존. React에서는 공통 협회정보 컴포넌트 + 상태 갱신으로 대체 (CpadAsocPopupView.jsp:L69~L73) |
| 인증 | 작성자는 서버 인증 주체에서 결정 |
| CSRF | insert/update/ajaxDelete에 토큰 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 작성자 | CommonVO 초기값 `suserId`·`suserBgnde`(세션) → INSERT/UPDATE에 사용, 요청으로 덮어쓰기 가능 | 서버 주입 | CommonVO.java:L126,L129; XML:L77~L78,L95~L96 |
| URL 권한 등록 | CPS_020304 메뉴에 ajaxListAll/view/regist/modify/insert/update/ajaxDelete 7개 등록(04~10). 화면 사용 URL은 모두 등록됨 | 화면 사용 API 기준 재작성 | INSERT_CPSOL_MENU.sql:L1062~L1068, L2440~L2446 |
| 관리부서 메뉴에서의 호출 | CPW_020301 화면이 view/modify/update/ajaxListAll/ajaxDelete를 호출하지만 권한은 **현업 메뉴 CPS_020304 자원으로만** 등록. CPS_* 현업 메뉴 자원은 ROLE_MANAGE(관리)·ROLE_STOPRT 등에도 부여되어 관리부서 사용자도 통과 | 메뉴별 권한 분리 여부 결정 | INSERT_CPSOL_MENU.sql:L3114~L3117,L3138~L3142; context-security.xml:L106~L134 |
| 기능 분리(현업=등록, 관리=수정·삭제) | **화면 버튼으로만 분리**. 현업 사용자도 update.do·ajaxDelete.do를 직접 호출하면 수정·삭제 가능(같은 CPS_020304 자원) | 서버 권한으로 분리 | 공유 현황 분기 표 |
| 수정·삭제 대상 검증 | 작성자·부서·심의 단계 검증 없음 | 정책에 따라(관리부서만, 또는 작성자) | XML:L93~L114 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 없음
- [ ] XSS: 부모 화면 ajax 렌더링은 `clearXSS(vo.asocinfoSj)` + jQuery `.text()` 사용(CpadAsocView.jsp:L342~L347, CpadDlbrtsttusView.jsp:L378~L383). React 전환 시 기본 이스케이프로 대체
- [ ] CSRF: insert/update/ajaxDelete 토큰 없음
- [ ] **바인딩 위조**: DISALLOWED_FIELDS 빈 배열 → `suserId`·`suserBgnde` 요청값으로 작성자 위조 (CpadAsocPopupController.java:L111~L116)
- [ ] **기능 권한 우회**: `modifyAt=N`(현업 화면)은 수정 버튼만 숨김. `modifyAt=Y`를 직접 보내거나 update.do·ajaxDelete.do를 직접 호출하면 현업 사용자도 수정·삭제 가능
- [ ] 임의 조회: ajaxListAll·view는 advrtsDlbrtId만 알면 어느 심의 건이든 조회(부서 조건 없음)
- [ ] 첨부 확장자·용량 제한 미지정, 필수 여부는 화면에서만 검사

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 이 프로그램 소스에 @Scheduled·Quartz 사용 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 | 사내 결재 모듈(com.tyli.cpms.cosy.sanctn) | - | - | **연동 없음**. GenericServiceImpl.insert/update/delete가 sanctnService를 부르지만 `sanctnVriablNm` 파라미터가 없어 무동작 | - | 결재 호출 제거 | GenericServiceImpl.java:L110~L146; SanctnServiceImpl.java:L73~L76,L104~L110 |
| 알림·메일 | - | - | - | 없음 (TrsmUtil 호출 없음) | - | 해당 없음 | 소스 확인 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg 후 삼킴 | SLF4J + 예외 전파 |
| 접속 로그 | CustomInterceptor 공통 시스템 로그 | 공통 문서 |
| 헬스체크·모니터링 | 공통 기준선 | Actuator |

## 12. 빌드·배포·운영 환경

공통 기준선과 같습니다. 이 프로그램 고유 항목은 없습니다.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 동시성 | 같은 심의 건에 협회정보 동시 등록 시 PK 위반 없이 모두 저장 | 동시 5건 성공 | 동시성 테스트 |
| NF-002 | 성능 | 협회정보 목록 조회 | 평균 300ms 이내 | API 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 등록·수정·삭제, 첨부 저장·삭제 | 분기 100% |
| SQL 결과 비교 | list/view AS-IS 비교 | 100% 일치 |
| 메뉴별 통합 | CPS_020304: 등록 → 목록 갱신 / CPW_020301: 상세 → 수정 → 목록 갱신, 삭제 | 시나리오 통과 |
| 보안 | 작성자 위조, 현업 사용자의 수정·삭제 직접 호출 | 차단 확인 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet을 jakarta로 바꾸고 Java 21에서 빌드한다 | 2.1 | TC-ENV-001 | |
| REQ-EGV-001 | GenericController 상속을 없애고 협회정보 목록·상세·등록·수정·삭제 API 5개를 명시 작성한다 (regist/modify 화면 이동은 프론트로 이전) | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | EgovAbstractServiceImpl·EgovMap·BaseException 의존을 제거한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | insert/update/delete 경로의 불필요한 결재 호출(getSanctnId/comSanctn)을 제거한다 | 5.2, 10 | TC-EGV-003 | |
| REQ-DAT-001 | CpadAsocPopupMapper.xml SQL 5개를 이관하고 list·view 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | ASOCINFO_SN 채번을 동시 등록에 안전한 방식으로 바꾸고 생성 키를 반환한다 | 6.4, NF-001 | TC-DAT-002 | |
| REQ-DAT-003 | 수정 시 WRTER_ID를 수정자로 덮어쓰는 현행 규칙 유지 여부를 결정한다(원작성자 보존 권고, 수정자는 UPD_USER_ID) | 6.2 update | TC-DAT-003 | |
| REQ-DAT-004 | 협회정보 삭제 시 첨부(UNITY_ID)도 함께 삭제한다 | 7.5 | TC-DAT-004 | |
| REQ-WEB-001 | 협회정보 목록·상세 API를 메뉴 공통으로 설계해 CPS_020304·CPW_020301 화면이 같은 계약으로 호출하게 한다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 진입 Controller 2개(CpadAsocController, CpadDlbrtsttusController)가 쓰는 목록 조회(CpadAsocPopupService.list)를 공통 조회 서비스로 유지하고, 시그니처 변경 시 2곳을 함께 수정한다 | 공유 현황(Service 공유) | TC-WEB-002 | |
| REQ-WEB-003 | 팝업 저장 후 부모 목록 갱신(`opener.fn_asocPopupList`)을 React 공통 컴포넌트 + 상태 갱신으로 대체한다 | 7.1 view.do, 7.6 | TC-WEB-003 | |
| REQ-WEB-004 | 그 밖의 상속 URL(실패·미사용)은 TO-BE에서 만들지 않는다 | 7.1(B) | TC-WEB-004 | |
| REQ-WEB-005 | 저장 실패 시 등록 화면으로 강제 이동하지 않고 입력값을 유지한 채 오류를 표시한다 | 7.4 | TC-WEB-005 | |
| REQ-SEC-001 | 작성자(suserId·suserBgnde)는 요청에서 받지 않고 인증 주체로 설정한다 | 7.3, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 메뉴별 기능 분리(현업 CPS_020304=등록, 관리부서 CPW_020301=수정·삭제)를 화면이 아닌 서버 권한으로 적용한다 | 메뉴별 동작 분기, 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 협회정보 API 권한을 관리부서 메뉴(CPW_020301)에도 명시 등록할지, 현업 메뉴 자원 공유를 유지할지 결정한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | @SessionAttributes 세션 바인딩을 없애고 수정·삭제 대상 키는 경로 변수로 받는다 | 7.3 | TC-SEC-004 | |
| REQ-LOG-001 | 조회 실패를 삼키지 말고 오류 응답으로 반환한다 | 7.4 | TC-LOG-001 | |
| REQ-NF-001 | 첨부 필수·용량·확장자 제한을 서버에서 검증한다 | 7.5 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 (팝업·목록 API)**: view/ajaxListAll/update/ajaxDelete를 현업(CPS_020304)과 관리부서(CPW_020301) 화면이 함께 씀. 예를 들어 현업 요구로 "등록자 본인만 수정"을 서버에 넣으면 관리부서의 수정·삭제가 막힘. 반대로 관리부서 요구로 응답 필드를 바꾸면 현업 목록이 깨짐 | 상 | 중 | API 계약 고정, 권한 정책을 메뉴별로 정의(REQ-SEC-002), 두 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 (Service)**: CpadAsocPopupService.list를 진입 Controller 2개가 직접 호출. 반환 타입(EgovMap→DTO)·정렬을 바꾸면 두 상세 화면이 동시에 영향 | 중 | 중 | 공통 조회 서비스로 유지(REQ-WEB-002) | |
| RSK-003 | **공유로 인한 변경 영향 (opener 계약)**: 상세 팝업이 부모의 `fn_asocPopupList` 함수 이름에 의존. 한쪽 부모 JSP에서 함수명을 바꾸면 저장 후 목록 갱신이 안 됨 | 중 | 중 | React 공통 컴포넌트 1개로 통합 | |
| RSK-004 | **공유로 인한 변경 영향 (팝업 창 이름)**: 협회정보·의견 팝업이 같은 창 이름 `"acptnc"`를 써서 한쪽을 열면 다른 쪽 팝업 내용이 바뀜. 팝업 하나만 고쳐도 다른 팝업 동작에 영향 | 하 | 중 | React 모달로 대체 | |
| RSK-005 | 화면 버튼으로만 기능을 나눠 현업 사용자가 수정·삭제 URL을 직접 호출 가능. 그대로 이관하면 취약점도 이관 | 상 | 중 | REQ-SEC-002 | |
| RSK-006 | ASOCINFO_SN MAX+1 채번 동시성 PK 위반 | 하 | 하 | REQ-DAT-002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 협회정보 수정·삭제 주체 정책(관리부서만 / 작성자 / 둘 다) | 8.1, REQ-SEC-002 | 업무 담당 | | 미결 | |
| 3 | 현업 화면(CPS_020304)의 미사용 `fn_delete`(삭제 기능) 제공 여부 | 메뉴별 동작 분기 | 업무 담당 | | 미결 | |
| 4 | 수정 시 WRTER_ID 덮어쓰기 유지 여부 | 6.2, REQ-DAT-003 | 업무 담당 | | 미결 | |
| 5 | ajaxDelete 시 첨부 미삭제 여부(FileService "D" 동작) 실측 | 7.5 | 개발팀 | | 미결 | |
| 6 | paginator `sortString` 정렬 문자열이 SQL에 그대로 붙는지(주입 가능성) | 6.2 | 개발팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(URL 24개), 4-인자 생성자로 JSP 경로 지정 | @RestController 명시 API 5개 |
| tilespopup 팝업 JSP 2개 + opener 콜백 | React 모달 컴포넌트 |
| GenericServiceImpl 상속(첨부 + 무의미한 결재 호출) | @Service에서 첨부만 명시 호출 |
| @SessionAttributes 세션 VO 바인딩 | 경로 변수 + 요청 DTO |
| EgovMap(목록) | DTO |
| `NVL(MAX(ASOCINFO_SN),0)+1` 서브쿼리 | 재시도·잠금 또는 시퀀스 |
| commons-validator(CpadAsocPopup.xml: confmAt 필수, confmDe 필수·yyyy-MM-dd, asocDlbrtNo 100byte, asocinfoSj 필수·500byte, asocOpn 4000byte) | Bean Validation |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 점검 결과)

- [x] extends GenericController / GenericServiceImpl — 5.1
- [x] egovframework.rte.* import — CpadAsocPopupController.java:L18~L19, CpadAsocPopupMapper.java:L5
- [x] `${` — Mapper XML 없음
- [x] Oracle 종속 — NVL, SYSDATE, TO_CHAR, TO_DATE
- [x] 뷰 반환 — tilespopup 2종(Regist, View)
- [x] 결함성 소스: ajaxListAll·ajaxDelete 오버라이드가 상속 메서드와 동작이 같은 중복 코드(CpadAsocPopupController.java:L78~L109)
- [x] 결함성 소스: CpadAsocView.jsp `fn_delete` 미사용 함수(L325~L333)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 메뉴별 기능 권한 정책 확정(현업=등록, 관리부서=수정·삭제 등)
2. 협회정보 API 5개 계약 확정(CpadDscndtaPopup과 같은 형태)
3. Mapper SQL 5개 이관, ASOCINFO_SN 채번 개선
4. 진입 Controller 2개의 목록 조회를 공통 서비스 호출로 정리
5. 권한 매핑 재작성(관리부서 메뉴 포함 여부 결정)
6. CPS_020304·CPW_020301 화면 회귀 테스트
