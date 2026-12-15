# CpadDscndtaPopup 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.32. `CpadDscndtaPopupController`(`/cpad/dscndta/popup/*`)는 광고심의 최종완료 건의 **확정자료**(확정 내용 + 첨부)를 등록·조회·수정·삭제하는 팝업 프로그램입니다. 현업 메뉴(확정자료 등록)는 **등록**을, 관리부서 메뉴(준법심의 및 현황)는 **조회·수정·삭제**를 맡습니다. 또 `CpadDscndtaPopupService.list`는 이 Controller 밖에서 진입 Controller **5개**가 직접 주입받아 상세 화면의 확정자료 목록(`dscndtaList`)을 만듭니다(매핑서의 2개 메뉴보다 영향 범위가 넓음).

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_020303 | 내부통제 관리 > 광고선전물 심의 > 확정자료 등록 | 현업 CPS (COM_005_003) | 팝업(등록) + Service 호출(진입 시 목록) | `/cpad/dscndta/popup/regist.do`, `insert.do`, `view.do`(insert 후 redirect) | cpad/dscndta/CpadDscndtaView.jsp:L175,L279~L283,L304~L306 / CpadDscndtaPopupRegist.jsp:L53 / CpadDscndtaPopupView.jsp:L37~L50 |
| CPW_020301 | 내부통제 관리 > 광고선전물 심의 > 준법심의 및 현황 | 관리부서 CPW (COM_005_002) | 팝업(상세·수정) + ajax 호출(삭제) + Service 호출 | `/cpad/dscndta/popup/view.do`, `modify.do`, `update.do`, `ajaxDelete.do` | cpad/dlbrtsttus/CpadDlbrtsttusView.jsp:L210,L221,L348~L352,L355~L363,L366~L369 / CpadDscndtaPopupView.jsp:L31 / CpadDscndtaPopupRegist.jsp:L53 |

출처: 메뉴 blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L69(CPW_020301),L206(CPS_020303). (이하 경로 표기에서 `blueit/cpms/src/main/java/com/tyli/cpms/`, `blueit/cpms/WebContent/WEB-INF/jsp/`, `blueit/cpms/src/main/resources/sqlmap/mappers/oracle/`는 생략)

`ajaxListAll.do`는 권한(CPS_020303_04)만 등록되어 있고 **어느 화면도 호출하지 않습니다**. 두 메뉴 모두 저장·삭제 후 부모 화면 전체를 다시 불러와(goAction) 목록을 갱신합니다.

**Service 공유 (Controller 밖 사용처)** — 상세 화면 진입 시 `CpadDscndtaPopupService.list(advrtsDlbrtId)`로 `dscndtaList`를 만듭니다. 화면은 모두 읽기 전용 표로 출력합니다.

| 사용 Controller | 메뉴 | 호출 위치 | 조건 | 출력 JSP |
|---|---|---|---|---|
| CpadDscndtaController.addViewReference | CPS_020303 | cpad/dscndta/CpadDscndtaController.java:L56~L58 | 항상 | CpadDscndtaView.jsp:L193 |
| CpadDlbrtsttusController.addViewReference | CPW_020301 | cpad/dlbrtsttus/CpadDlbrtsttusController.java:L64~L67 | 단계 `CPW_118_004`(최종완료)일 때만 | CpadDlbrtsttusView.jsp:L208 |
| CpadAsocController.addViewReference | CPS_020304 (협회심의필번호 등록, 매핑서 No.32 미기재) | cpad/asoc/CpadAsocController.java:L61~L63 | 항상 | CpadAsocView.jsp:L191 |
| CpadAcptncController.addViewReference | CPS_020302 (검수, 미기재) | cpad/acptnc/CpadAcptncController.java:L57~L60 | 항상 | cpad/acptnc/CpadAcptncView.jsp:L208 |
| CpadRequstController(상세 조회) | CPS_020301 (심의 요청, 미기재) | cpad/requst/CpadRequstController.java:L69~L74 | 단계 `CPW_118_004`일 때만 | cpad/requst/CpadRequstAcptncView.jsp:L200 |

또 확정자료 테이블 TB_CPAD_DLBRT_DCSNDTA의 **건수**로 "확정자료 등록/미등록"을 판단하는 SQL이 다른 프로그램 3개에 있습니다(목록 표시 `DSCNDTA_AT`, 검색 `srchDscndtaAt`). 출처: cpad/dscndta/CpadDscndtaMapper.xml:L49,L83,L88,L161,L168; cpad/asoc/CpadAsocMapper.xml:L51~L54,L89~L98; cpad/dlbrtsttus/CpadDlbrtsttusMapper.xml:L56,L109,L114

### 메뉴별 동작 분기

서버에는 메뉴·부서 구분에 따른 분기가 **없습니다**. 차이는 모두 JSP에서 만듭니다.

| 분기 지점 | CPS_020303 (확정자료 등록, 현업) | CPW_020301 (준법심의 및 현황, 관리부서) | 출처 |
|---|---|---|---|
| 확정자료 목록 조회 조건 | 항상 | 단계 CPW_118_004일 때만 | CpadDscndtaController.java:L56~L58 / CpadDlbrtsttusController.java:L64 |
| 등록(추가) 버튼 | 있음 → `regist.do` 팝업 | **없음** | CpadDscndtaView.jsp:L175 / CpadDlbrtsttusView.jsp:L188~L226 |
| 행 클릭(상세 팝업) | **없음** (행에 onclick 없음, `fn_dscndtaPopupView` 정의만 있음) | 내용 칸 클릭 → `view.do` | CpadDscndtaView.jsp:L193~L195,L286~L290 / CpadDlbrtsttusView.jsp:L210,L348~L352 |
| 상세 팝업 수정 버튼 | 해당 없음(상세 팝업은 insert 직후 잠깐 열렸다 닫힘) | **항상 노출**(CpadAsocPopup의 `modifyAt` 같은 제어 없음) | CpadDscndtaPopupView.jsp:L30~L32 |
| 행 삭제 | **없음** (`fn_delete` 정의만 있음) | 행마다 삭제 버튼 → `ajaxDelete.do` | CpadDscndtaView.jsp:L293~L301 / CpadDlbrtsttusView.jsp:L221,L355~L363 |
| 저장·삭제 후 목록 갱신 | `opener.fn_dscndtaPopupList()` → `goAction('/cpad/dscndta/view.do')` 부모 전체 재조회 | `fn_dscndtaPopupList()` → `dscndtaAt=Y` 설정 후 `goAction('/cpad/dlbrtsttus/view.do')` (확정자료 탭 선택 유지) | CpadDscndtaPopupView.jsp:L46~L50; CpadDscndtaView.jsp:L304~L306; CpadDlbrtsttusView.jsp:L366~L369,L274~L279 |

### 교차 참조

- 짝 프로그램 **CpadAsocPopup**(협회정보, `/cpad/asoc/popup/*`, No.31)과 구조가 같습니다. 두 문서의 API·권한 결정을 함께 내리는 것이 좋습니다. → [CpadAsocPopup_pgm_request.md](CpadAsocPopup_pgm_request.md)
- 검수 화면(CPS_020302)도 이 Service로 확정자료를 보여줍니다. → [CpadAcptnc_pgm_request.md](CpadAcptnc_pgm_request.md) 공유 현황, [CpadAcptncOpn_pgm_request.md](CpadAcptncOpn_pgm_request.md)(같은 부모 화면, 같은 팝업 창 이름 `"acptnc"`)
- 같은 패키지의 `CpadDscndtaController`(`/cpad/dscndta/*`)와 URL이 겹치지 않습니다(`/cpad/dscndta/popup/*`는 세그먼트 수가 다름). 출처: CpadDscndtaPopupController.java:L22, cosy/generic/GenericController.java:L889~L893
- 철자 혼재: 패키지·URL은 `dscndta`, 테이블·VO 필드는 `dcsndta`(DCSNDTA_SN, dcsndtaCn). TO-BE에서 이름을 하나로 정할 때 DB 컬럼명은 그대로 두고 DTO 이름만 정리합니다. 출처: CpadDscndtaPopupVO.java:L10,L13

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpadDscndtaPopupController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 팝업 JSP 2개(CpadDscndtaPopupRegist/View)와 부모 화면 5개의 확정자료 탭은 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpadDscndtaPopupController(115줄), CpadDscndtaPopupService(7줄), CpadDscndtaPopupServiceImpl(14줄), CpadDscndtaPopupMapper(10줄), CpadDscndtaPopupVO(47줄), cpad/dscndta/CpadDscndtaPopupMapper.xml(95줄, SQL 5개), 검증 규칙 validator/cpad/dscndta/CpadDscndtaPopup.xml |
| 제외 범위 | CpadDscndtaController(확정자료 등록 진입), CpadDlbrtsttus·CpadAsoc·CpadAcptnc·CpadRequst(Service 사용처, 각 문서), GenericController/GenericServiceImpl, 첨부파일 공통 |
| 전환 원칙 | 확정자료 CRUD 로직 유지, 미사용 상속 URL 제거, 메뉴별 기능 분리를 서버 권한으로 명시 |
| 전제 조건 | DB 스키마(TB_CPAD_DLBRT_DCSNDTA) 변경 없음 |
| 제약 사항 | 진입 Controller 5개가 같은 목록 조회를 쓰므로 반환 형태를 공통으로 고정 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| 확정자료(DCSNDTA) | 광고심의 최종완료 후 확정된 광고물 내용·첨부. TB_CPAD_DLBRT_DCSNDTA, PK(ADVRTS_DLBRT_ID, DCSNDTA_SN) (DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql:L5001~L5015) |
| 확정자료 등록 여부 | 확정자료가 1건 이상이면 '등록'. 확정자료 등록·준법심의 및 현황·협회심의필번호 등록 목록에 표시·검색 조건으로 사용 |
| 단계 CPW_118_004 | 광고심의 최종완료 단계 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpadDscndtaPopupController.java:L3 |
| 퍼시스턴스 | MyBatis | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3(tilespopup) | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

공통 기준선과 같습니다. `@SessionAttributes(types=CpadDscndtaPopupVO.class)`. 출처: CpadDscndtaPopupController.java:L23

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpad.dscndta (이 문서 범위) | 확정자료 팝업 | 5 (CpadDscndtaPopup*) | 같은 패키지에 CpadDscndta* 5개(진입) 별도 |
| cpad.acptnc / asoc / dlbrtsttus / requst (사용처) | 광고심의 각 화면 | Controller 4개 + CpadDscndtaController | Service 직접 주입 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller / Service / ServiceImpl / Mapper / VO |
| Controller 수 / URL 수 | 1 / 상속 24 (오버라이드 5: regist, view, modify, ajaxListAll, ajaxDelete) | 화면에서 실제 호출 6 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 5 | select 2, insert 1, update 1, delete 1 |
| JSP 수 | 2 (팝업) | 부모 화면은 다른 프로그램 소유 |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte:egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpadDscndtaPopupController.java:L18~L19 |
| 2 | egovframework.rte:egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpadDscndtaPopupMapper.java:L5,L7; XML:L6 |
| 3 | commons-validator | 미확인 | 검증 | Bean Validation | Boot 관리 | 대체 | validator/cpad/dscndta/CpadDscndtaPopup.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| 해당 없음(직접 사용분) | - | - | - | paginator·POI 사용 안 함 |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 (import 전수 확인).

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | 확정자료 내용 입력 치환 | 출력 이스케이프 + 입력 검증 | web.xml:L51 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | URL 인가 | SecurityFilterChain | web.xml:L101 |
| Servlet | DispatcherServlet | - | *.do | /api/... | web.xml:L81 |

참고: 부모 화면이 확정자료 내용을 `<c:out value="${cf:crlfToBr(r.dcsndtaCn)}" escapeXml="false"/>`로 출력합니다(이스케이프 해제). 입력 시 HTMLTagFilter 치환에 의존하는 구조이므로 React 전환 시 출력 이스케이프 + 줄바꿈 처리로 바꿉니다. 출처: CpadDscndtaView.jsp:L195, CpadDlbrtsttusView.jsp:L210

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice + `*Impl.*` pointcut | insert/update/delete 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-mapper.xml | MapperConfigurer | CpadDscndtaPopupMapper 등록 | @MapperScan | 변경 | 공통 기준선 |
| context-validator.xml | beanValidator | CpadDscndtaPopup.xml | Bean Validation | 대체 | 공통 기준선 |
| layout.xml (Tiles) | `tilespopup/**` | 팝업 레이아웃 | 제거 | 제거 | WebContent/WEB-INF/config/tiles/layout.xml |

### 4.3 Properties·환경별 설정

전용 설정 키 없음. 팝업 제목 메시지 키 `cpw.cpad.dscndta.info`. 출처: CpadDscndtaPopupController.java:L37,L55,L71

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<T,S> | 상속(4-인자 생성자) | CpadDscndtaPopupController.java:L24,L27 | URL 24개 자동 생성, 팝업 뷰 경로 | 상속 제거, API 명시 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속(오버라이드 없음) | CpadDscndtaPopupServiceImpl.java:L8 | CRUD 공통(첨부 포함) | @Service 명시 구현 | 중 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애너테이션 | CpadDscndtaPopupMapper.java:L5,L7 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 결과 | XML:L6 | 목록 (진입 Controller 5개가 그대로 모델에 넣음) | DTO | 중 (5개 화면 동시 변경) |
| BaseException / EgovBizException | throws·catch | CpadDscndtaPopupController.java:L31~L107 | 예외 | 업무 예외 | 하 |
| EgovMessageSource | 상속 주입 | CpadDscndtaPopupController.java:L37,L55,L71,L93,L98 | 팝업 제목·메시지 | MessageSource | 하 |
| EgovUserDetailsHelper(간접) | CommonVO 초기화 | cocm/com/CommonVO.java:L126,L129 | 작성자 | 인증 주체 주입 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y | 확정자료 첨부(UNITY_ID), 화면 필수 | 업로드 API | GenericServiceImpl.java:L111~L113,L124~L126,L143 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | **사용 안 함** (`sanctnVriablNm` 없음 → 무동작) | 결재 호출 제거 | SanctnServiceImpl.java:L73~L76,L104~L110 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 기준 |
| API 위치 | 독립 Controller / 광고심의 하위 리소스 | 하위 리소스 권고 (`/api/cpad/dlbrt/{advrtsDlbrtId}/confirmed-materials`) | CpadAsocPopup·CpadAcptncOpn 문서와 같은 계층 |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 기준선과 같습니다.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cpad/dscndta/CpadDscndtaPopupMapper.xml | MyBatis 3 | CpadDscndtaPopupMapper (GenericMapper 상속, 추가 메서드 없음) | 5 | NVL, SYSDATE, TO_CHAR | 채번 개선 후 유지 | 하 | src/main/resources/sqlmap/mappers/oracle/cpad/dscndta/CpadDscndtaPopupMapper.xml |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 주요 조건·특징 | Oracle 종속 | 호출 위치 | 출처 |
|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPAD_DLBRT_DCSNDTA ⟕ TB_COSY_PSN_USER_HIST | `ADVRTS_DLBRT_ID = #{advrtsDlbrtId}`, `ORDER BY UPD_DT DESC` | TO_CHAR | **진입 Controller 5개의 dscndtaList**, (화면 미사용) ajaxListAll.do | XML:L6~L24 |
| view | select (CpadDscndtaPopupVO) | 위와 동일 | advrtsDlbrtId + dcsndtaSn | TO_CHAR | view.do, modify.do | XML:L27~L45 |
| insert | insert | TB_CPAD_DLBRT_DCSNDTA | `DCSNDTA_SN = (SELECT NVL(MAX(DCSNDTA_SN),0)+1 ... WHERE 심의ID)`, 작성자 `#{suserId}`·`#{suserBgnde}` | NVL, SYSDATE | insert.do | XML:L48~L74 |
| update | update | TB_CPAD_DLBRT_DCSNDTA | DCSNDTA_CN, UNITY_ID 변경 + **WRTER_ID·WRTER_BGNDE를 수정자로 덮어씀**(관리부서가 수정하면 작성자가 관리부서 사용자로 바뀜) | SYSDATE | update.do | XML:L77~L87 |
| delete | delete | TB_CPAD_DLBRT_DCSNDTA | PK 2개 조건, 작성자·부서·단계 조건 없음 | - | ajaxDelete.do | XML:L90~L94 |

**${} 사용 위치 (SQL Injection 위험)**: 없음 (전수 검색). sortString 경로는 CpadAsocPopup 문서 6.2와 같음(확인 필요).

GenericMapper에는 있으나 XML에 SQL id가 **없는** 메서드: `duplchk`, `save`, `updateSttus` → 해당 상속 URL은 호출 시 실패(7.1 B).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice rollback-for=Exception + @Transactional(GenericServiceImpl) | 상속 메서드 전체 | @Transactional | GenericServiceImpl.java:L26 |
| insert/update | 첨부 저장 → (결재 무동작) → SQL | 한 트랜잭션 | 첨부 + SQL | GenericServiceImpl.java:L110~L133 |
| delete | 첨부 삭제(comFile "D") → SQL | 한 트랜잭션 | 첨부 삭제 명시 | GenericServiceImpl.java:L142~L146 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 확정자료 순번 DCSNDTA_SN | INSERT 서브쿼리 `NVL(MAX(DCSNDTA_SN),0)+1` (심의ID 단위). 동시 등록 시 PK 위반 가능 | TB_CPAD_DLBRT_DCSNDTA | 재시도·잠금, 생성 키 반환 (XML:L62~L64) |
| 등록 후 키 반환 | 없음 → insert 후 redirect된 view.do는 결과 없음(팝업은 바로 닫힘) | - | 생성 키 응답 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

뷰 경로 규칙: `super(VO, Service, "/cpad/dscndta/", "CpadDscndtaPopup")` → `pathBase=/cpad/dscndta/`, `fileSuffix=CpadDscndtaPopup`, `urlBase=/cpad/dscndta/popup` (GenericController.java:L84~L91,L889~L893). 권한 등록 열은 TB_COSY_RSC(INSERT_CPSOL_MENU.sql:L1050~L1056, 메뉴 연결 L2428~L2434).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| CpadDscndtaPopupController(오버라이드) | /cpad/dscndta/popup/regist.do | POST(goPopupPost) | String(뷰) | tilespopup/cpad/dscndta/CpadDscndtaPopupRegist (advrtsDlbrtId만 유지) | CPS_020303 "추가", 저장 실패 시 재진입 | CPS_020303_06 | 화면 전용 → 프론트 폼 | 제거 | CpadDscndtaPopupController.java:L30~L39; CpadDscndtaView.jsp:L279~L283 |
| CpadDscndtaPopupController(상속) | /cpad/dscndta/popup/insert.do | POST(multipart) | ModelAndView(RedirectView) | `/cpad/dscndta/popup/view.do` redirect + Flash. 검증 실패 시 서브 레이아웃 Regist | 등록 팝업 "저장"(CPS_020303) | CPS_020303_08 | POST /api/cpad/dlbrt/{advrtsDlbrtId}/confirmed-materials | 변경 | GenericController.java:L308~L332; CpadDscndtaPopupRegist.jsp:L91~L106 |
| CpadDscndtaPopupController(오버라이드) | /cpad/dscndta/popup/view.do | POST(goPopupPost)/redirect | String(뷰) | tilespopup/cpad/dscndta/CpadDscndtaPopupView. resultCd S면 `opener.fn_dscndtaPopupList()` 후 닫기, F면 regist.do | CPW_020301 행 클릭, insert/update 후 redirect | CPS_020303_05 | GET /api/cpad/dlbrt/{id}/confirmed-materials/{dcsndtaSn} | 변경 | CpadDscndtaPopupController.java:L41~L57; CpadDlbrtsttusView.jsp:L348~L352; CpadDscndtaPopupView.jsp:L36~L50 |
| CpadDscndtaPopupController(오버라이드) | /cpad/dscndta/popup/modify.do | POST(goAction) | String(뷰) | 조회 후 tilespopup/.../CpadDscndtaPopupRegist (registFlag=update) | 상세 팝업 "수정"(CPW_020301) | CPS_020303_07 | 화면 전용 | 제거 | CpadDscndtaPopupController.java:L59~L73; CpadDscndtaPopupView.jsp:L31 |
| CpadDscndtaPopupController(상속) | /cpad/dscndta/popup/update.do | POST(multipart) | ModelAndView(RedirectView) | view.do redirect + Flash | 수정 팝업 "저장"(CPW_020301) | CPS_020303_09 | PUT /api/cpad/dlbrt/{id}/confirmed-materials/{dcsndtaSn} | 변경 | GenericController.java:L343~L367; CpadDscndtaPopupRegist.jsp:L53 |
| CpadDscndtaPopupController(오버라이드) | /cpad/dscndta/popup/ajaxDelete.do | POST(goAjax) | ModelAndView(jsonView) | `{resultCd, message}` → 성공 시 부모 전체 재조회 | CPW_020301 행 삭제 | CPS_020303_10 | DELETE /api/cpad/dlbrt/{id}/confirmed-materials/{dcsndtaSn} | 변경 | CpadDscndtaPopupController.java:L89~L107 (상속 L669와 동일); CpadDlbrtsttusView.jsp:L355~L363 |

**(B) 상속·오버라이드로 생기지만 화면에서 쓰지 않는 URL**

| URL | 결과 (소스 기준) | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|
| /cpad/dscndta/popup/ajaxListAll.do (오버라이드) | 동작(JSON 목록). **호출 화면 없음** | **등록됨(CPS_020303_04)** | 목록 API로 제공(React에서 부분 갱신용으로 사용 권고) | CpadDscndtaPopupController.java:L76~L87 |
| /cpad/dscndta/popup/list.do, search.do, listAll.do, searchAll.do | 실패: 목록 JSP 없음 | 미등록 | 제거 | GenericController.java:L143,L174,L840 |
| /cpad/dscndta/popup/delete.do | 삭제 후 list.do redirect → JSP 없음 | 미등록 | 제거 | L407, L846 |
| /cpad/dscndta/popup/save.do, ajaxSave.do | 실패(`save` 없음) | 미등록 | 제거 | L273, L537 |
| /cpad/dscndta/popup/updateSttus.do, ajaxUpdateSttus.do | 실패(`updateSttus` 없음) | 미등록 | 제거 | L378, L642 |
| /cpad/dscndta/popup/ajaxDuplChk.do | 실패(`duplchk` 없음) | 미등록 | 제거 | L436 |
| /cpad/dscndta/popup/ajaxList.do, ajaxView.do, ajaxInsert.do, ajaxUpdate.do | 동작(JSON) | 미등록 | 제거 | L472, L515, L572, L607 |
| /cpad/dscndta/popup/exceldown.do, exceldownJxls.do, exceldownJsp.do | 빈 응답 / 실패 | 미등록 | 제거 | L697~L755 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpad/dscndta/popup/{동작}.do | /api/cpad/dlbrt/{advrtsDlbrtId}/confirmed-materials[/{dcsndtaSn}] |
| 요청 파라미터 | @ModelAttribute VO + multipart | JSON DTO (dcsndtaCn, unityId) + 업로드 API |
| 응답 형식 | 팝업 JSP + Flash, opener 콜백 → 부모 전체 재조회 | { code, message, data }, 목록만 부분 갱신 |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | 없음 | 유지 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS = {} | WebDataBinder | 차단 필드 없음 → `suserId`·`suserBgnde` 위조로 WRTER_ID·RGS/UPD_USER_ID 조작 가능 | 이 Controller 전체 | 요청 DTO에서 제외 | CpadDscndtaPopupController.java:L109~L114 |
| @SessionAttributes(types=CpadDscndtaPopupVO) | 세션 | modify.do가 세션에 둔 VO에 update.do가 바인딩. 수정 폼에 `dcsndtaSn` hidden이 없어 세션 값에 의존하는 것으로 보임(확인 필요) | 이 Controller 전체 | 제거, 키는 경로 변수 | CpadDscndtaPopupController.java:L23; CpadDscndtaPopupRegist.jsp:L58~L61 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| view·modify·ajaxListAll 예외 삼킴 | CpadDscndtaPopupController.java:L50~L54,L66~L70,L81~L85 | 오류 응답 |
| insert/update 실패 시 Flash F → regist.do(등록 화면) 재진입(수정 실패도 등록 화면으로) | CpadDscndtaPopupView.jsp:L41~L43 | 입력 유지 + 오류 표시 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | `/file/fileUpload.do` include, 화면에서 1건 이상 필수 → comFile("S") | 공통 기본값(확인 필요) | 업로드 API, 서버 필수 검증 (CpadDscndtaPopupRegist.jsp:L73~L80,L96~L101) |
| 첨부 조회 | 상세 팝업·부모 목록 `/file/fileList.do` | - | 파일 목록 API (CpadDscndtaPopupView.jsp:L20~L27; CpadDscndtaView.jsp:L196~L200) |
| 첨부 삭제 | ajaxDelete가 comFile("D")를 부르나 `fileVriablNm` 파라미터가 없어 첨부가 남는 것으로 보임(확인 필요) | - | 삭제 시 첨부 함께 삭제 |
| 엑셀 | 없음 | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 팝업 → 부모 갱신 | AS-IS는 `opener.fn_dscndtaPopupList()` → 부모 전체 페이지 재조회(goAction). React에서는 목록 API로 부분 갱신 |
| CSRF | insert/update/ajaxDelete 토큰 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 작성자 | CommonVO 초기값(세션) → 요청으로 덮어쓰기 가능 | 서버 주입 | CommonVO.java:L126,L129; XML:L65~L66,L79~L80 |
| URL 권한 등록 | CPS_020303 메뉴에 ajaxListAll/view/regist/modify/insert/update/ajaxDelete(04~10) | 화면 사용 API 기준 재작성 | INSERT_CPSOL_MENU.sql:L1050~L1056, L2428~L2434 |
| 관리부서 메뉴에서의 호출 | CPW_020301 화면이 view/modify/update/ajaxDelete를 호출하지만 권한은 **현업 메뉴 CPS_020303 자원으로만** 등록. ROLE_MANAGE 등이 CPS_* 자원도 가져 통과 | 메뉴별 권한 분리 여부 결정 | INSERT_CPSOL_MENU.sql:L3114~L3117,L3138~L3142; context-security.xml:L106~L134 |
| 기능 분리(현업=등록, 관리=수정·삭제) | **화면 버튼으로만 분리**. 현업 사용자도 update.do·ajaxDelete.do 직접 호출 가능 | 서버 권한으로 분리 | 메뉴별 동작 분기 |
| 단계 검증 | 최종완료(CPW_118_004) 전 심의 건에도 등록·수정·삭제 가능(서버 검증 없음) | 단계 검증 추가 여부 결정 | XML:L48~L94 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 없음
- [ ] **XSS**: 부모 화면이 `escapeXml="false"`로 확정자료 내용 출력(CpadDscndtaView.jsp:L195, CpadDlbrtsttusView.jsp:L210, CpadAsocView.jsp:L193 등). HTMLTagFilter에만 의존
- [ ] CSRF: insert/update/ajaxDelete 토큰 없음
- [ ] **바인딩 위조**: DISALLOWED_FIELDS 빈 배열 → 작성자 위조 (CpadDscndtaPopupController.java:L109~L114)
- [ ] **기능 권한 우회**: 현업 사용자가 수정·삭제 URL 직접 호출 가능
- [ ] 첨부 확장자·용량 제한 미지정

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 이 프로그램 소스에 스케줄러 사용 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 | 사내 결재 모듈 | - | - | **연동 없음** (GenericServiceImpl의 sanctnService 호출은 무동작) | - | 결재 호출 제거 | GenericServiceImpl.java:L110~L146 |
| 알림·메일 | - | - | - | 없음 | - | 해당 없음 | 소스 확인 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg 후 삼킴 | SLF4J + 예외 전파 |
| 헬스체크·모니터링 | 공통 기준선 | Actuator |

## 12. 빌드·배포·운영 환경

공통 기준선과 같습니다. 이 프로그램 고유 항목은 없습니다.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 동시성 | 같은 심의 건 확정자료 동시 등록 시 PK 위반 없음 | 동시 5건 성공 | 동시성 테스트 |
| NF-002 | 성능 | 확정자료 목록 조회(진입 화면 5개 공통) | 평균 300ms 이내 | API 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 등록·수정·삭제, 첨부 처리 | 분기 100% |
| SQL 결과 비교 | list/view AS-IS 비교 | 100% 일치 |
| 메뉴별 통합 | CPS_020303 등록 / CPW_020301 상세·수정·삭제 / CPS_020302·CPS_020304·CPS_020301 확정자료 표시 | 시나리오 통과 |
| 연관 화면 | 등록·삭제 후 확정자료 등록·준법심의 및 현황·협회심의필번호 등록 목록의 "등록/미등록" 표시와 검색 결과 | 일치 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet을 jakarta로 바꾸고 Java 21에서 빌드한다 | 2.1 | TC-ENV-001 | |
| REQ-EGV-001 | GenericController 상속을 없애고 확정자료 목록·상세·등록·수정·삭제 API 5개를 명시 작성한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EgovAbstractServiceImpl·EgovMap·BaseException 의존을 제거한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | 불필요한 결재 호출을 제거한다 | 5.2, 10 | TC-EGV-003 | |
| REQ-DAT-001 | CpadDscndtaPopupMapper.xml SQL 5개를 이관하고 list·view 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | DCSNDTA_SN 채번을 동시 등록에 안전한 방식으로 바꾸고 생성 키를 반환한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 수정 시 WRTER_ID를 수정자로 덮어쓰는 규칙의 유지 여부를 결정한다 | 6.2 update | TC-DAT-003 | |
| REQ-DAT-004 | 확정자료 삭제 시 첨부도 함께 삭제한다 | 7.5 | TC-DAT-004 | |
| REQ-WEB-001 | 확정자료 목록 조회를 메뉴 공통 서비스로 설계해 진입 Controller 5개(CpadDscndta·CpadDlbrtsttus·CpadAsoc·CpadAcptnc·CpadRequst)가 같은 반환 계약으로 호출하게 한다 | 공유 현황(Service 공유) | TC-WEB-001 | |
| REQ-WEB-002 | 목록·상세 API를 CPS_020303·CPW_020301 화면 공통으로 제공하고, 저장·삭제 후 부모 전체 재조회 대신 목록 API로 부분 갱신한다 | 7.1, 7.6 | TC-WEB-002 | |
| REQ-WEB-003 | 그 밖의 상속 URL(실패·미사용)은 TO-BE에서 만들지 않는다 | 7.1(B) | TC-WEB-003 | |
| REQ-WEB-004 | 저장 실패 시 입력값을 유지한 채 오류를 표시한다 | 7.4 | TC-WEB-004 | |
| REQ-SEC-001 | 작성자는 요청에서 받지 않고 인증 주체로 설정한다 | 7.3, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 메뉴별 기능 분리(현업 CPS_020303=등록, 관리부서 CPW_020301=수정·삭제)를 서버 권한으로 적용한다 | 메뉴별 동작 분기, 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 관리부서 메뉴(CPW_020301)용 권한 등록 여부를 결정한다(현재 현업 메뉴 자원 공유) | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 확정자료 내용 출력 시 이스케이프를 적용한다(escapeXml="false" 제거) | 4.1, 8.2 | TC-SEC-004 | |
| REQ-SEC-005 | @SessionAttributes 세션 바인딩을 없애고 대상 키는 경로 변수로 받는다 | 7.3 | TC-SEC-005 | |
| REQ-LOG-001 | 조회 실패를 삼키지 말고 오류 응답으로 반환한다 | 7.4 | TC-LOG-001 | |
| REQ-NF-001 | 첨부 필수·용량·확장자 제한을 서버에서 검증한다 | 7.5 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 (Service 5곳)**: CpadDscndtaPopupService.list를 진입 Controller 5개(매핑서 기재 2개 메뉴 + 검수·협회심의필번호 등록·심의 요청)가 직접 호출. 반환 타입·정렬·필드명을 바꾸면 5개 상세 화면이 동시에 깨짐 | 상 | 중 | 공통 조회 서비스·DTO 고정(REQ-WEB-001), 5개 화면 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 (팝업 API)**: view/modify/update/ajaxDelete를 현업·관리부서 화면이 함께 씀. "작성자 본인만 수정" 같은 현업 기준 검증을 넣으면 관리부서 수정·삭제가 막힘 | 상 | 중 | 메뉴별 권한 정책 확정(REQ-SEC-002) | |
| RSK-003 | **공유로 인한 변경 영향 (등록 여부 판정)**: 확정자료 건수로 "등록/미등록"을 판단하는 SQL이 다른 프로그램 3개에 있음. 삭제 방식을 논리 삭제(DEL_AT 등)로 바꾸면 세 목록의 판정·검색이 모두 틀어짐 | 중 | 하 | 삭제 방식 변경 시 3개 Mapper 동시 수정 | |
| RSK-004 | **공유로 인한 변경 영향 (opener 계약)**: 두 부모 JSP가 같은 이름 `fn_dscndtaPopupList`를 서로 다른 동작(다른 view.do 재조회)으로 정의 | 중 | 중 | React 공통 컴포넌트 | |
| RSK-005 | 화면 버튼으로만 기능 분리 → 현업 사용자의 수정·삭제 직접 호출 가능 | 상 | 중 | REQ-SEC-002 | |
| RSK-006 | escapeXml="false" 출력으로 저장형 XSS 가능(HTMLTagFilter 우회 시) | 중 | 하 | REQ-SEC-004 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 확정자료 수정·삭제 주체 정책, 최종완료 단계 검증 필요 여부 | 8.1 | 업무 담당 | | 미결 | |
| 3 | 현업 화면(CPS_020303)에서 상세 조회·삭제 기능(정의만 있는 `fn_dscndtaPopupView`, `fn_delete`) 제공 여부 | 메뉴별 동작 분기 | 업무 담당 | | 미결 | |
| 4 | 매핑서에 없는 Service 사용 메뉴 3개(CPS_020302, CPS_020304, CPS_020301)를 공유 범위에 추가할지 | 공유 현황 | 분석 PM | | 미결 | |
| 5 | ajaxDelete 시 첨부 미삭제 여부 실측 | 7.5 | 개발팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(URL 24개) | @RestController 명시 API 5개 |
| tilespopup 팝업 JSP 2개 + opener 콜백 + 부모 전체 재조회 | React 모달 + 목록 부분 갱신 |
| GenericServiceImpl 상속 | @Service 명시 구현 |
| EgovMap(목록, 5개 화면 공용) | 공통 DTO |
| `NVL(MAX(DCSNDTA_SN),0)+1` | 재시도·잠금 또는 시퀀스 |
| commons-validator(dcsndtaCn 필수·4000byte) | Bean Validation |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 점검 결과)

- [x] extends GenericController / GenericServiceImpl — 5.1
- [x] egovframework.rte.* import — CpadDscndtaPopupController.java:L18~L19, CpadDscndtaPopupMapper.java:L5
- [x] `${` — 없음
- [x] Oracle 종속 — NVL, SYSDATE, TO_CHAR
- [x] 뷰 반환 — tilespopup 2종
- [x] 결함성 소스: 권한 등록된 ajaxListAll.do를 어떤 화면도 호출하지 않음, CpadDscndtaView.jsp의 `fn_dscndtaPopupView`·`fn_delete` 미사용

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 메뉴별 기능 권한 정책 확정(CpadAsocPopup과 함께)
2. 확정자료 공통 조회 DTO 확정 → 진입 Controller 5개 동시 반영
3. API 5개 작성, Mapper SQL 이관, 채번 개선
4. 등록 여부 판정 SQL 3곳 영향 확인
5. 5개 화면 회귀 테스트
