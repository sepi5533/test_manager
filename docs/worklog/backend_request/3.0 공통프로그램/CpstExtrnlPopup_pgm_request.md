# CpstExtrnlPopup 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.57. `CpstExtrnlPopupController`(`/cpst/extrnl/popup/*`)는 기초서류 심의 의뢰 건에 딸린 **대외정보(기초서류 등록 정보)**(TB_CPST_EXTRNL)를 등록·조회·수정·삭제하는 팝업 프로그램입니다. 현업 메뉴(기초서류 등록)는 **등록·조회**를, 관리부서 메뉴(기초서류 검토)는 **조회·수정·삭제**를 맡아 같은 URL 묶음을 나눠 씁니다. 두 진입 화면의 첫 목록(`extrnlList`)은 이 프로그램의 Service가 아니라 별개 프로그램인 `CpstExtrnlService.extrnlList`(같은 테이블을 읽는 별도 SQL)로 만들어집니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_020502 | 내부통제 관리(현업) > 기초서류 심의 > 기초서류 등록 | 현업 CPS (COM_005_003) | 팝업(등록·상세) + ajax 호출(목록 갱신) | `/cpst/extrnl/popup/regist.do`, `insert.do`, `view.do`(modifyAt=N, insert 후 redirect), `ajaxListAll.do` (`ajaxDelete.do` 호출 코드는 주석 처리) | cpst/extrnl/CpstExtrnlView.jsp:L101~L105,L147~L193 / CpstExtrnlPopupRegist.jsp:L49 / CpstExtrnlPopupView.jsp:L44~L56 |
| CPW_020501 | 내부통제 관리 > 기초서류 심의 > 기초서류 검토 | 관리부서 CPW (COM_005_002) | 팝업(상세·수정) + ajax 호출(목록·삭제) | `/cpst/extrnl/popup/view.do`(modifyAt=Y), `modify.do`, `update.do`, `ajaxListAll.do`, `ajaxDelete.do` | cpst/exmnt/CpstExmntView.jsp:L107~L138,L148~L185 / CpstExtrnlPopupView.jsp:L35~L37 / CpstExtrnlPopupRegist.jsp:L49 |

출처: 메뉴 blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L77~L78(CPW_020500·CPW_020501, 상위 CPW_020000 '내부통제 관리'),L212~L214(CPS_020500~CPS_020502). 리소스 L1113~L1118(CPW_020501_01~06, `/cpst/exmnt/*`만), L1120~L1130(CPS_020502_01~11, 팝업은 04~10), 메뉴-리소스 L2490~L2495(CPW_020501), L2497~L2507(CPS_020502). (이하 경로 표기에서 `blueit/cpms/src/main/java/com/tyli/cpms/`, `blueit/cpms/WebContent/WEB-INF/jsp/`, `blueit/cpms/src/main/resources/sqlmap/mappers/oracle/`는 생략)

**목록 조회의 이중 경로 (Controller 밖 사용처)** — 진입 화면의 초기 목록과 팝업 저장 후 갱신 목록이 서로 다른 SQL에서 옵니다.

| 사용 위치 | 메뉴 | 호출 | SQL | 출처 |
|---|---|---|---|---|
| CpstExtrnlController.addViewReference | CPS_020502 | `service.extrnlList(vo)` → `extrnlList` | cpst/extrnl/CpstExtrnlMapper.xml `extrnlList` | cpst/extrnl/CpstExtrnlController.java:L39~L44; CpstExtrnlMapper.xml:L149~L164 |
| CpstExmntController.addViewReference | CPW_020501 | `cpstExtrnlService.extrnlList(...)` (CpstExtrnlService 직접 주입) | 위와 동일 | cpst/exmnt/CpstExmntController.java:L41~L42,L52~L61 |
| 두 화면의 `fn_PopupList()` | 두 메뉴 | `/cpst/extrnl/popup/ajaxListAll.do` | 이 프로그램 CpstExtrnlPopupMapper.xml `list` | CpstExtrnlView.jsp:L174~L176; CpstExmntView.jsp:L167~L169 |

두 SQL(`extrnlList`와 `list`)은 조건·정렬이 같고 선택 컬럼만 다릅니다(`list`는 UNITY_ID·RGS_*·UPD_USER_ID 추가). 한쪽만 고치면 화면 진입 직후와 팝업 저장 후 목록이 달라질 수 있습니다(15.1 RSK-002).

### 메뉴별 동작 분기

서버(Controller·Service·SQL)에는 메뉴·부서·심의 상태에 따른 분기가 **없습니다**. 차이는 모두 화면(JSP)에서 만듭니다.

| 분기 지점 | CPS_020502 (기초서류 등록, 현업) | CPW_020501 (기초서류 검토, 관리부서) | 출처 |
|---|---|---|---|
| 대외정보 영역 노출 | 항상 | 검토 상태 `exmntSttusCdId eq 'COM_023_007'`(업무상태 '완료')일 때만 | CpstExtrnlView.jsp:L101~L134 / CpstExmntView.jsp:L107; INSERT_COMSOL_CODE.sql:L207 |
| 등록(행 추가) 버튼 | 있음 → `regist.do` 팝업(창 이름 `"extrnl"`) | **없음** | CpstExtrnlView.jsp:L104,L148~L152 / CpstExmntView.jsp:L108~L110 |
| 상세 팝업 `modifyAt` 파라미터 | `"N"` → 수정 버튼 숨김 | `"Y"` → 수정 버튼 노출 → `modify.do` | CpstExtrnlView.jsp:L156 / CpstExmntView.jsp:L150; CpstExtrnlPopupView.jsp:L35~L37 |
| 행 삭제 버튼 | 버튼은 보이나 `fn_delete`가 alert "삭제할수 없습니다. 관리부서에 요청하세요."만 띄움(ajaxDelete 호출부 주석) | 행마다 삭제 → `ajaxDelete.do` → 성공 시 `fn_PopupList()` | CpstExtrnlView.jsp:L129,L162~L171; message-common.properties:L2395 / CpstExmntView.jsp:L133,L156~L163 |
| 저장 후 부모 갱신 | 팝업이 `eval("opener.fn_PopupList()")` → 부모가 `ajaxListAll.do` 재조회 | 동일(같은 이름의 함수를 각 부모 JSP가 따로 정의) | CpstExtrnlPopupView.jsp:L44~L56; CpstExtrnlView.jsp:L174; CpstExmntView.jsp:L167 |
| 초기 목록 범위 | 진입 목록 SQL이 의뢰자 부서(`UH.DEPT_ID = #{sdeptId}`)로 제한 → 자기 부서 의뢰 건만 상세 진입 | 관리부서 전체 | cpst/extrnl/CpstExtrnlMapper.xml:L60 (확인 필요: exmnt 목록 조건) |

`modifyAt`과 삭제 alert는 화면 제어일 뿐이며, `modify.do`·`update.do`·`ajaxDelete.do`는 서버에서 메뉴·부서·작성자·심의 상태를 검증하지 않습니다(8장).

### 교차 참조

- 같은 구조의 팝업 **CpadAsocPopup**(No.31, 광고심의 협회정보)과 코드가 거의 같습니다(오버라이드 5개, `modifyAt`, opener 콜백, DISALLOWED_FIELDS 빈 배열). 함께 전환하면 효율적입니다. → [CpadAsocPopup_pgm_request.md](CpadAsocPopup_pgm_request.md)
- 같은 패키지의 `CpstExtrnlController`(`/cpst/extrnl/*`, CPS_020502 진입)는 별개 프로그램입니다. 클래스 패턴 `/cpst/extrnl/popup/*`와 `/cpst/extrnl/*`는 세그먼트 수가 달라 서로 매칭되지 않습니다. 출처: CpstExtrnlPopupController.java:L22; CpstExtrnlController.java:L22
- 관리부서 진입 `CpstExmntController`(`/cpst/exmnt/*`)는 `CpstExtrnlService`(이 프로그램 아님)에 의존합니다. 출처: CpstExmntController.java:L26,L41~L42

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpstExtrnlPopupController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 팝업 JSP 2개(CpstExtrnlPopupRegist/View)와 부모 화면 2개(CpstExtrnlView, CpstExmntView)의 대외정보 영역은 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpstExtrnlPopupController(117줄), CpstExtrnlPopupService(7줄), CpstExtrnlPopupServiceImpl(14줄), CpstExtrnlPopupMapper(9줄), CpstExtrnlPopupVO(76줄), cpst/extrnl/CpstExtrnlPopupMapper.xml(100줄, SQL 5개), 검증 규칙 validator/cpst/extrnl/CpstExtrnlPopup.xml |
| 제외 범위 | CpstExtrnlController·CpstExtrnlService(기초서류 등록 진입), CpstExmntController(기초서류 검토 진입), GenericController/GenericServiceImpl, 첨부파일 공통(cocm/file), 결재(cosy/sanctn) |
| 전환 원칙 | 대외정보 CRUD 로직 유지, 상속으로 생긴 미사용 URL 제거, 메뉴별 기능 분리(현업=등록, 관리부서=수정·삭제)를 서버 권한으로 명시 |
| 전제 조건 | DB 스키마(TB_CPST_EXTRNL) 변경 없음 |
| 제약 사항 | 두 메뉴 화면이 같은 목록·상세 API를 쓰므로 계약을 메뉴 공통으로 고정 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| 대외정보(EXTRNL) | 기초서류 심의 의뢰 건에 대한 대외(기관) 정보·첨부. TB_CPST_EXTRNL, PK(BSIS_REQEST_ID, EXTRNL_INFO_ID), 테이블 설명 '기초서류 심의 대외정보' (DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql:L5170~L5198). 화면 제목은 "기초서류 등록"(message-common.properties:L2383 `cpw.cpst.extrnl.info`) |
| bsisReqestId | 기초서류 심의 의뢰ID (부모 키) |
| COM_023_007 | 업무상태[7단계] 그룹의 '완료'. 관리부서 화면은 검토 완료 건에서만 대외정보 영역 표시 (INSERT_COMSOL_CODE.sql:L34,L207) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpstExtrnlPopupController.java:L3 |
| 퍼시스턴스 | MyBatis | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3(tilespopup) | 제거 (REST + React) | 제거 | GenericCode.java:L20 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

공통 기준선과 같습니다. `@SessionAttributes(types=CpstExtrnlPopupVO.class)`로 VO를 세션에 보관합니다. 출처: CpstExtrnlPopupController.java:L23

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpst.extrnl (이 문서 범위) | 대외정보 팝업 | 5 (CpstExtrnlPopup*) | 같은 패키지에 CpstExtrnl* 5개(진입 프로그램) 별도 |
| com.tyli.cpms.cpst.exmnt (사용처) | 기초서류 검토 | CpstExmntController | 팝업 URL을 JSP에서 호출 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller / Service / ServiceImpl / Mapper / VO |
| Controller 수 / URL 수 | 1 / 상속 24 (오버라이드·재정의 5: regist, view, modify, ajaxListAll, ajaxDelete) | 화면에서 실제 호출 7 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 5 | select 2, insert 1(selectKey 1), update 1, delete 1 |
| JSP 수 | 2 (팝업) | 부모 화면 2개는 다른 프로그램 소유 |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte:egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpstExtrnlPopupController.java:L18~L19 |
| 2 | egovframework.rte:egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap(list resultType) | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpstExtrnlPopupMapper.java:L5,L7; XML:L6 |
| 3 | commons-validator | 미확인 | 서버·클라이언트 검증 | Bean Validation | Boot 관리 | 대체 | validator/cpst/extrnl/CpstExtrnlPopup.xml |
| 4 | commons-fileupload (CommonsMultipartResolver, 간접) | 미확인 | 첨부 업로드 | StandardServletMultipartResolver | Boot 관리 | 대체 | context-common.xml:L70~L74 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| Commons FileUpload(간접) | 미확인 | Jakarta 미지원 | Spring 표준 Multipart | context-common.xml:L71 |
| 그 밖의 직접 사용분 | - | 해당 없음 | - | paginator·POI 사용 안 함(목록 전체 조회, 엑셀 없음) |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 (import 전수 확인).

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | **주석 처리되어 동작하지 않음**. 제목·내용은 원문 그대로 저장 | 출력 이스케이프(React 기본) + 입력 검증 | WebContent/WEB-INF/web.xml:L42~L58 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | URL 인가(TB_COSY_RSC, regex 매처) | SecurityFilterChain | web.xml:L101; context-security.xml:L93 |
| Servlet | DispatcherServlet | - | *.do | /api/... | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice + `*Impl.*` pointcut | insert/update/delete(첨부 + SQL) 트랜잭션 | @Transactional | 변경 | 공통 기준선 |
| context-mapper.xml | MapperConfigurer | CpstExtrnlPopupMapper 등록 | @MapperScan | 변경 | 공통 기준선 |
| context-validator.xml | beanValidator | CpstExtrnlPopup.xml 규칙 | Bean Validation | 대체 | 공통 기준선 |
| context-common.xml | CommonsMultipartResolver, `maxUploadSize` **주석**(무제한), maxInMemorySize 200000000 | 첨부 업로드 | spring.servlet.multipart.max-file-size 지정 | 변경 | context-common.xml:L65~L74 |
| layout.xml (Tiles) | `tilespopup/**` | 팝업 레이아웃 | 제거 | 제거 | WebContent/WEB-INF/config/tiles/layout.xml |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| egovProps/globals.properties | Globals.FileCheckTy | B | 첨부 확장자 검사 방식(블랙리스트) | app.file.check-type | src/main/resources/egovProps/globals.properties:L135 |
| egovProps/globals.properties | Globals.FileBlackList | exe, com, bat, dll, … jsp, html, htm, js, xml … | 제한 확장자 | app.file.black-list | L139 (svg·jspx 외 변형 확장자 누락 여부 확인 필요) |
| message-common.properties | cpw.cpst.extrnl.info | 기초서류 등록 | 팝업 제목 | 프론트 i18n | L2383 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<T,S> | 상속(4-인자 생성자) | CpstExtrnlPopupController.java:L24,L27 | URL 24개 자동 생성, 팝업 뷰 경로 지정 | 상속 제거, 대외정보 API 5개 명시 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속(오버라이드 없음) | CpstExtrnlPopupServiceImpl.java:L8 | list/view/insert/update/delete 공통 처리(첨부 포함) | @Service에서 명시 구현 | 중 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애너테이션 | CpstExtrnlPopupMapper.java:L5,L7 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 결과 | XML:L6 (list resultType) | 목록 | DTO | 하 |
| BaseException / EgovBizException | throws·catch | CpstExtrnlPopupController.java:L30~L109 | 예외 | 업무 예외 | 하 |
| EgovMessageSource | 상속 주입 | CpstExtrnlPopupController.java:L37,L57,L73,L95,L100 | 팝업 제목, 삭제 메시지 | MessageSource 또는 프론트 i18n | 하 |
| EgovUserDetailsHelper(간접) | CommonVO 초기화 | cocm/com/CommonVO.java:L126,L129,L135 | 작성자 ID·이력시작일·부서(suserId, suserBgnde, sdeptId) | 인증 주체 주입 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file.FileService / cosy.util.FileUtil | Y | 대외정보 첨부(UNITY_ID), 필수 아님 | 업로드 API | GenericServiceImpl.java:L111~L113,L124~L126,L143; CpstExtrnlPopupRegist.jsp:L26~L33 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | **사용 안 함** (요청에 `sanctnVriablNm`이 없어 getSanctnId·comSanctn 무동작. 결재선 include 없음) | 결재 호출 제거 | GenericServiceImpl.java:L110~L146; 팝업 JSP 2개에 incSanctn 없음 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 기준 |
| API 위치 | 독립 Controller 유지 / 기초서류 의뢰 하위 리소스로 통합 | 하위 리소스 권고 (`/api/cpst/requests/{bsisReqestId}/extrnl-infos`) | 부모 키 종속 데이터 |
| 목록 SQL 단일화 | CpstExtrnlMapper.extrnlList와 CpstExtrnlPopupMapper.list 중 하나로 통합 | 통합 권고 | 공유 현황(이중 경로) |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 기준선과 같습니다. 전용 DataSource 없음.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cpst/extrnl/CpstExtrnlPopupMapper.xml | MyBatis 3 | CpstExtrnlPopupMapper (GenericMapper 상속, 추가 메서드 없음) | 5 | NVL, SUBSTR, TO_NUMBER, `||`, SYSDATE, TO_CHAR | 채번 selectKey 개선 후 유지 | 하 | src/main/resources/sqlmap/mappers/oracle/cpst/extrnl/CpstExtrnlPopupMapper.xml |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 주요 조건·특징 | Oracle 종속 | 호출 위치 | 출처 |
|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPST_EXTRNL ⟕ TB_COSY_PSN_USER_HIST(작성자명) | `BSIS_REQEST_ID = #{bsisReqestId}`, `ORDER BY UPD_DT DESC`. UPD_DT를 YYYY-MM-DD로 변환. 부서·상태 조건 없음 | TO_CHAR | ajaxListAll.do, (상속) list/listAll/ajaxList/exceldownJxls/exceldownJsp | XML:L6~L25 |
| view | select (CpstExtrnlPopupVO) | 위와 동일 | bsisReqestId + extrnlInfoId | - | view.do, modify.do, (상속) ajaxView | XML:L28~L47 |
| insert | insert (+selectKey BEFORE) | TB_CPST_EXTRNL | selectKey `'EXI_'||(NVL(MAX(TO_NUMBER(SUBSTR(EXTRNL_INFO_ID,5))),0)+1)` **테이블 전체** MAX 채번(별칭이 BSIS_REQEST_ID로 잘못 붙어 있으나 keyProperty로 매핑되어 동작). WRTER_ID·RGS/UPD_USER_ID = `#{suserId}`, WRTER_BGNDE = `#{suserBgnde}`. EXTRNL_INSTT_NM(대외기관명)은 넣지 않음 | NVL, SUBSTR, TO_NUMBER, `||`, SYSDATE | insert.do, (상속) ajaxInsert | XML:L50~L79 |
| update | update | TB_CPST_EXTRNL | 제목·내용·UNITY_ID 변경 + **WRTER_ID·WRTER_BGNDE를 수정자로 덮어씀** | SYSDATE | update.do, (상속) ajaxUpdate | XML:L82~L93 |
| delete | delete | TB_CPST_EXTRNL | PK 2개 조건, 작성자·부서·상태 조건 없음 | - | ajaxDelete.do, (상속) delete.do | XML:L96~L100 |

**${} 사용 위치 (SQL Injection 위험)**: 없음 (전수 검색). ajaxListAll은 `service.list(vo)`이므로 요청에 `sortString`을 넣으면 paginator `Order.formString`으로 정렬이 적용되는 경로가 있습니다(GenericServiceImpl.java:L63~L77). paginator가 정렬 문자열을 SQL에 붙이는 방식(컬럼명 검증 여부)은 확인 필요.

GenericMapper에는 있으나 XML에 SQL id가 **없는** 메서드: `duplchk`, `save`, `updateSttus`. 해당 상속 URL은 호출 시 실패합니다(7.1 B).

VO·테이블 불일치: VO `extrnlInsttNm`(대외기관명)과 컬럼 EXTRNL_INSTT_NM이 있으나 어떤 SQL·JSP도 쓰지 않음(미사용 컬럼). 출처: CpstExtrnlPopupVO.java:L15; CREATE_TB_CPSOL.sql:L5176

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice rollback-for=Exception + @Transactional(GenericServiceImpl) | CpstExtrnlPopupServiceImpl(상속 메서드 전체) | @Transactional | GenericServiceImpl.java:L26 |
| insert/update 처리 단위 | 첨부 저장(fileService.comFile "S") → 결재 ID(무동작) → SQL → 결재 등록(무동작) | 한 트랜잭션. 단 디스크에 쓴 파일은 롤백되지 않음 | 첨부 저장 + SQL만, 실패 시 파일 정리 | GenericServiceImpl.java:L110~L133 |
| delete 처리 단위 | 첨부 삭제(comFile "D") → 결재 삭제(무동작) → SQL | 한 트랜잭션 | 첨부 삭제 명시 | GenericServiceImpl.java:L142~L146 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 대외정보ID EXTRNL_INFO_ID | selectKey `'EXI_' || MAX(숫자부)+1` (테이블 전체 기준). 동시 등록 시 같은 값 → PK 위반(같은 의뢰 건일 때) 또는 의뢰 건이 달라도 같은 ID 중복 생성. `EXI_` 외 형식 데이터가 있으면 TO_NUMBER 오류 | TB_CPST_EXTRNL (XML:L51~L53) | DB 시퀀스 또는 공통 채번 서비스(context-idgen 방식) |
| 등록 후 키 반환 | selectKey로 VO.extrnlInfoId 채워짐 → insert 후 redirect된 view.do는 @SessionAttributes 세션 VO 기준으로 조회되는 것으로 보임(확인 필요). 팝업은 resultCd S면 바로 닫힘 | - | 생성 키를 응답에 포함 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

뷰 경로 규칙: 4-인자 생성자 `super(VO, Service, "/cpst/extrnl/", "CpstExtrnlPopup")` → `pathBase=/cpst/extrnl/`, `filePath=tilessub/cpst/extrnl/`, `fileSuffix=CpstExtrnlPopup`, `urlBase=/cpst/extrnl/popup` (GenericController.java:L84~L91,L889~L893,L906~L915). 오버라이드한 regist/view/modify는 `tilespopup` + pathBase + fileSuffix로 팝업 레이아웃을 직접 지정합니다. 권한 등록 열은 TB_COSY_RSC 등록 여부(INSERT_CPSOL_MENU.sql:L1123~L1129, 메뉴 연결 L2500~L2506 — **CPS_020502에만** 연결).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| CpstExtrnlPopupController(오버라이드) | /cpst/extrnl/popup/regist.do | POST(goPopupPost) | String(뷰) | tilespopup/cpst/extrnl/CpstExtrnlPopupRegist (bsisReqestId만 유지, 나머지 초기화) | CPS_020502 "행 추가", 저장 실패 시 재진입 | CPS_020502_06 | 화면 전용 → API 불필요(프론트 폼) | 제거 | CpstExtrnlPopupController.java:L30~L39; CpstExtrnlView.jsp:L148~L152; CpstExtrnlPopupView.jsp:L48 |
| CpstExtrnlPopupController(상속) | /cpst/extrnl/popup/insert.do | POST(multipart) | ModelAndView(RedirectView) | 성공·실패 모두 `/cpst/extrnl/popup/view.do` redirect + Flash(resultCd). 검증 실패 시 `tilessub/cpst/extrnl//CpstExtrnlPopupRegist`(서브 레이아웃) | 등록 팝업 "저장"(CPS_020502) | CPS_020502_08 | POST /api/cpst/requests/{bsisReqestId}/extrnl-infos (생성 extrnlInfoId 반환) | 변경 | GenericController.java:L308~L332; CpstExtrnlPopupRegist.jsp:L44~L51 |
| CpstExtrnlPopupController(오버라이드) | /cpst/extrnl/popup/view.do | POST(goPopupPost)/redirect | String(뷰) | tilespopup/cpst/extrnl/CpstExtrnlPopupView. `modifyAt`을 요청값으로 유지. Flash resultCd S면 `opener.fn_PopupList()` 후 닫기, F면 regist.do 재진입 | CPS_020502(modifyAt=N)·CPW_020501(modifyAt=Y) 행 클릭, insert/update 후 redirect | CPS_020502_05 | GET /api/cpst/requests/{id}/extrnl-infos/{extrnlInfoId} | 변경 | CpstExtrnlPopupController.java:L41~L59; CpstExtrnlView.jsp:L155~L159; CpstExmntView.jsp:L149~L153; CpstExtrnlPopupView.jsp:L43~L56 |
| CpstExtrnlPopupController(오버라이드) | /cpst/extrnl/popup/modify.do | POST(goAction) | String(뷰) | 조회 후 tilespopup/.../CpstExtrnlPopupRegist (registFlag=update) | 상세 팝업 "수정"(modifyAt=Y, CPW_020501만) | CPS_020502_07 | 화면 전용 → 상세 API 재사용 | 제거 | CpstExtrnlPopupController.java:L61~L75; CpstExtrnlPopupView.jsp:L35~L37 |
| CpstExtrnlPopupController(상속) | /cpst/extrnl/popup/update.do | POST(multipart) | ModelAndView(RedirectView) | `/cpst/extrnl/popup/view.do` redirect + Flash | 수정 팝업 "저장"(CPW_020501) | CPS_020502_09 | PUT /api/cpst/requests/{id}/extrnl-infos/{extrnlInfoId} | 변경 | GenericController.java:L343~L367; CpstExtrnlPopupRegist.jsp:L49 |
| CpstExtrnlPopupController(재정의) | /cpst/extrnl/popup/ajaxListAll.do | POST(goAjax) | ModelAndView(jsonView) | `{list:[...]}` | 두 메뉴 `fn_PopupList()` | CPS_020502_04 | GET /api/cpst/requests/{id}/extrnl-infos | 변경 | CpstExtrnlPopupController.java:L78~L89 (상속 L494와 동작 동일, 중복 정의); CpstExtrnlView.jsp:L176; CpstExmntView.jsp:L169 |
| CpstExtrnlPopupController(재정의) | /cpst/extrnl/popup/ajaxDelete.do | POST(goAjax) | ModelAndView(jsonView) | `{resultCd, message}` | CPW_020501 행 삭제 (CPS_020502는 호출부 주석) | CPS_020502_10 | DELETE /api/cpst/requests/{id}/extrnl-infos/{extrnlInfoId} | 변경 | CpstExtrnlPopupController.java:L91~L109 (상속 L669와 동일); CpstExmntView.jsp:L156~L163; CpstExtrnlView.jsp:L164~L170 |

**(B) 상속으로 생기지만 화면에서 쓰지 않는 URL**

| URL | 결과 (소스 기준) | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|
| /cpst/extrnl/popup/list.do, search.do, listAll.do, searchAll.do | 실패: 조회는 되나 뷰 `tilessub/cpst/extrnl//CpstExtrnlPopupList` JSP 없음 | 미등록 | 제거 | GenericController.java:L143,L174,L840 |
| /cpst/extrnl/popup/delete.do | 삭제 후 `/cpst/extrnl/popup/list.do` redirect → 목록 JSP 없음 | 미등록 | 제거 | L407, L846 |
| /cpst/extrnl/popup/save.do, ajaxSave.do | 실패(`save` SQL 없음) | 미등록 | 제거 | L273, L537 |
| /cpst/extrnl/popup/updateSttus.do, ajaxUpdateSttus.do | 실패(`updateSttus` SQL 없음) | 미등록 | 제거 | L378, L642 |
| /cpst/extrnl/popup/ajaxDuplChk.do | 실패(`duplchk` SQL 없음) | 미등록 | 제거 | L436 |
| /cpst/extrnl/popup/ajaxList.do, ajaxView.do | 동작(JSON) | 미등록 | 제거 | L472, L515 |
| /cpst/extrnl/popup/ajaxInsert.do, ajaxUpdate.do | 동작(insert/update와 같은 저장, JSON) | 미등록 | 제거(정식 API로 통합) | L572, L607 |
| /cpst/extrnl/popup/exceldown.do | 빈 응답(오버라이드 없음) | 미등록 | 제거 | L697~L701 |
| /cpst/extrnl/popup/exceldownJxls.do, exceldownJsp.do | 실패(템플릿명 메서드·JSP 없음) | 미등록 | 제거 | L710, L739 |

미등록 URL이 인가 단계에서 어떻게 처리되는지(SECU_AT 리소스에 매칭되지 않는 요청의 기본 허용/거부)는 Rsc_pgm_request.md에 정리될 예정이나 작성 시점에 문서가 없어 **확인 필요**입니다(context-security.xml:L106~L134 sqlRolesAndUrl 참조).

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpst/extrnl/popup/{동작}.do | /api/cpst/requests/{bsisReqestId}/extrnl-infos[/{extrnlInfoId}] |
| 요청 파라미터 | @ModelAttribute VO + multipart | JSON DTO (extrnlSj, extrnlCn, unityId), 첨부는 업로드 API |
| 응답 형식 | 팝업 JSP + Flash, opener 콜백(`fn_PopupList`) | { code, message, data }, 프론트 상태 갱신 |
| 오류 응답 | view·modify·ajaxListAll 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | 없음(전체) | 유지(건수 적음) |
| 날짜 형식 | 목록 UPD_DT 'YYYY-MM-DD' 문자열 | ISO-8601 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS = {} | WebDataBinder | 차단 필드 없음 → `suserId`·`suserBgnde`·`sdeptId`가 요청으로 덮어써져 WRTER_ID·RGS/UPD_USER_ID 위조 가능 | 이 Controller 전체 | 요청 DTO에서 제외 | CpstExtrnlPopupController.java:L111~L116; CommonVO.java:L126,L129,L135 |
| @SessionAttributes(types=CpstExtrnlPopupVO) | 세션 | modify.do가 세션에 VO를 넣고 update.do가 그 세션 VO에 바인딩. 수정 폼에 `extrnlInfoId` hidden이 없는데(Regist.jsp:L10은 bsisReqestId만) update가 되는 것은 세션 VO의 extrnlInfoId 덕분으로 보임(확인 필요). 같은 세션에서 팝업 2개를 열면 값이 섞일 수 있음 | 이 Controller 전체 | 제거, 키는 URL 경로로 전달 | CpstExtrnlPopupController.java:L23; CpstExtrnlPopupRegist.jsp:L7~L10 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| view·modify·ajaxListAll: 예외 로그 후 삼킴 → 빈 화면·빈 목록 | CpstExtrnlPopupController.java:L52~L56,L68~L72,L83~L87 | 오류 응답 |
| view: 조회 결과가 없으면 `vo.setModifyAt` NPE → Exception으로 삼킴 → 빈 팝업 | CpstExtrnlPopupController.java:L48~L49 | 404 응답 |
| insert/update: 예외 메시지 Flash → View에서 F면 regist.do 재진입(수정 중 실패해도 **빈 등록 화면**으로 감) | GenericController.java:L320~L331,L355~L366; CpstExtrnlPopupView.jsp:L47~L49 | 422/500 + 메시지, 입력 유지 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 대외정보 첨부 업로드 | 등록·수정 팝업 `/file/fileUpload.do` include(`pfileUnityId`만 전달) → insert/update 시 GenericServiceImpl이 fileService.comFile("S") → FileUtil.getFileInfoList. 필수 아님 | **용량 무제한**(maxUploadSize 주석, context-common.xml:L73). 확장자는 FileCheckTy=B 블랙리스트(globals.properties:L135~L139)를 서버 FileUtil.fileLmttCheck가 검사하지만, 걸리면 **오류 없이 해당 파일만 건너뜀**(FileUtil.java:L199~L201) → 사용자는 저장 성공으로 인지. mimetypeAllowCheck는 마지막에 `returnType = true`로 항상 통과(FileUtil.java:L640~L670 부근) | 업로드 API, 허용 목록(화이트리스트) + 용량 제한, 거부 시 명시적 오류 (CpstExtrnlPopupRegist.jsp:L26~L33; cosy/util/FileUtil.java:L585~L700) |
| 첨부 조회·다운로드 | 상세 팝업 `/file/fileList.do` | - | 파일 목록 API (CpstExtrnlPopupView.jsp:L24~L31) |
| 첨부 삭제 | ajaxDelete가 comFile("D")를 부르지만 요청에 `fileVriablNm`이 없어 첨부가 지워지지 않는 것으로 보임 → 고아 첨부 발생(확인 필요) | - | 삭제 시 첨부 함께 삭제 (GenericServiceImpl.java:L143; cocm/file/FileServiceImpl.java:L56~L62; CpstExmntView.jsp:L158) |
| 엑셀 | 없음 | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 팝업 → 부모 갱신 | AS-IS는 `eval("opener.fn_PopupList()")`로 두 부모 화면의 함수 이름에 의존(일반 이름이라 다른 팝업과 충돌 가능). React에서는 공통 대외정보 컴포넌트 + 상태 갱신으로 대체 (CpstExtrnlPopupView.jsp:L52~L56) |
| 인증 | 작성자는 서버 인증 주체에서 결정 |
| CSRF | insert/update/ajaxDelete에 토큰 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 작성자 | CommonVO 초기값 `suserId`·`suserBgnde`(세션) → INSERT/UPDATE에 사용, 요청으로 덮어쓰기 가능 | 서버 주입 | CommonVO.java:L126,L129; XML:L69~L77,L84~L85,L90 |
| URL 권한 등록 | CPS_020502 메뉴에 ajaxListAll/view/regist/modify/insert/update/ajaxDelete 7개 등록(04~10). 화면 사용 URL은 모두 등록됨 | 화면 사용 API 기준 재작성 | INSERT_CPSOL_MENU.sql:L1123~L1129, L2500~L2506 |
| 관리부서 메뉴에서의 호출 | CPW_020501 화면이 view/modify/update/ajaxListAll/ajaxDelete를 호출하지만 CPW_020501 메뉴에는 `/cpst/exmnt/*` 6개만 등록(L1113~L1118, L2490~L2495). 팝업 권한은 **현업 메뉴 CPS_020502 자원으로만** 존재. CPS_*(COM_005_003) 자원은 ROLE_MANAGE(관리부서)에도 부여되어 관리부서 사용자도 통과 | 메뉴별 권한 분리 여부 결정 | INSERT_CPSOL_MENU.sql:L3114~L3117(권한-메뉴),L3136~L3140(권한-메뉴-자원); context-security.xml:L106~L134 |
| 기능 분리(현업=등록, 관리=수정·삭제) | **화면으로만 분리**. 현업 사용자(ROLE_STOPRT)도 같은 CPS_020502 자원이므로 update.do·ajaxDelete.do를 직접 호출하면 수정·삭제 가능. 현업 화면의 삭제 차단은 alert 한 줄 | 서버 권한으로 분리 | 공유 현황 분기 표; CpstExtrnlView.jsp:L162~L171 |
| 수정·삭제 대상 검증 | 작성자·부서·심의 상태 검증 없음. bsisReqestId·extrnlInfoId만 알면 타 부서 건 조회·수정·삭제 가능(진입 목록은 부서 제한이 있지만 팝업 API는 없음) | 의뢰 부서 또는 관리부서 소속 검증 | XML:L23,L45~L46,L91~L92,L98~L99; cpst/extrnl/CpstExtrnlMapper.xml:L60 |
| 심의 상태 검증 | 관리부서 화면은 완료(COM_023_007) 건에만 영역을 보이지만, 서버는 상태와 무관하게 등록·수정·삭제 허용. 현업은 의뢰 건 상태와 무관하게 등록 | 상태별 허용 정책 정의 | CpstExmntView.jsp:L107 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 없음. `sortString` 경로는 확인 필요(6.2)
- [ ] **XSS (저장형)**: HTMLTagFilter가 web.xml에서 주석 처리되어(L42~L58) 제목·내용이 원문 그대로 DB에 저장됨. 출력 측 현황:
  - 제목: 상세 팝업 `<c:out>`(CpstExtrnlPopupView.jsp:L18), 부모 JSP 서버 렌더링 `<c:out>`(CpstExtrnlView.jsp:L126, CpstExmntView.jsp:L130) → 이스케이프됨
  - 제목(ajax 갱신): `clearXSS(vo.extrnlSj)` 후 jQuery `.text()`와 `.attr("title")`에 넣음 → `.text()`가 다시 이스케이프하므로 이중 인코딩(`&lt;`가 문자 그대로 보임) 화면 결함은 있으나 스크립트 실행은 없음 (CpstExtrnlView.jsp:L180~L183; CpstExmntView.jsp:L173~L176)
  - 내용: `<form:textarea>`로 출력(CpstExtrnlPopupView.jsp:L22, CpstExtrnlPopupRegist.jsp:L24). web.xml·Common.jsp에 `defaultHtmlEscape` 설정이 없어 Spring 폼 태그의 기본 이스케이프 여부가 라이브러리 버전에 따라 달라짐 → `</textarea><script>` 주입 가능성 **확인 필요**
  - `onclick="fn_popupView('${r.extrnlInfoId}')"` EL 직접 출력(CpstExtrnlView.jsp:L126~L129, CpstExmntView.jsp:L130~L133): 값은 서버 채번(`EXI_n`)이라 현재 위험 낮음
  - 에디터(HTML) 입력 없음(textarea 평문)
- [ ] CSRF: insert/update/ajaxDelete 토큰 없음
- [ ] **바인딩 위조**: DISALLOWED_FIELDS 빈 배열 → `suserId`·`suserBgnde` 요청값으로 작성자 위조 (CpstExtrnlPopupController.java:L111~L116)
- [ ] **기능 권한 우회**: `modifyAt=N`(현업 화면)은 수정 버튼만 숨김, 현업 삭제는 alert만. `modifyAt=Y`를 직접 보내거나 update.do·ajaxDelete.do를 직접 호출하면 현업 사용자도 수정·삭제 가능
- [ ] 임의 조회(IDOR): ajaxListAll·view는 bsisReqestId만 알면 어느 의뢰 건이든 조회(부서 조건 없음)
- [ ] 첨부: 용량 무제한, 블랙리스트 방식, 거부 파일을 조용히 무시(7.5)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 이 프로그램 소스에 @Scheduled·Quartz 사용 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 | 사내 결재 모듈(com.tyli.cpms.cosy.sanctn) | - | - | **연동 없음**. GenericServiceImpl.insert/update/delete가 sanctnService를 부르지만 `sanctnVriablNm` 파라미터가 없어 무동작(부모 화면의 incSanctn은 진입 프로그램 소관) | - | 결재 호출 제거 | GenericServiceImpl.java:L110~L146 |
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
| NF-001 | 동시성 | 대외정보 동시 등록 시 ID 중복·PK 위반 없이 모두 저장 | 동시 10건 성공 | 동시성 테스트 |
| NF-002 | 성능 | 대외정보 목록 조회 | 평균 300ms 이내 | API 테스트 |
| NF-003 | 보안 | 첨부 용량·확장자 제한 위반 시 명시적 거부 | 거부율 100% | 보안 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 등록·수정·삭제, 첨부 저장·삭제, 채번 | 분기 100% |
| SQL 결과 비교 | list/view AS-IS 비교, extrnlList와의 일치 | 100% 일치 |
| 메뉴별 통합 | CPS_020502: 등록 → 목록 갱신, 상세(수정 버튼 없음) / CPW_020501: 완료 건 상세 → 수정 → 목록 갱신, 삭제 | 시나리오 통과 |
| 보안 | 작성자 위조, 현업 사용자의 수정·삭제 직접 호출, 타 부서 건 조회, 제목·내용 스크립트 입력 | 차단·이스케이프 확인 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet을 jakarta로 바꾸고 Java 21에서 빌드한다 | 2.1 | TC-ENV-001 | |
| REQ-EGV-001 | GenericController 상속을 없애고 대외정보 목록·상세·등록·수정·삭제 API 5개를 명시 작성한다 (regist/modify 화면 이동은 프론트로 이전) | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | EgovAbstractServiceImpl·EgovMap·BaseException 의존을 제거한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | insert/update/delete 경로의 불필요한 결재 호출(getSanctnId/comSanctn)을 제거한다 | 5.2, 10 | TC-EGV-003 | |
| REQ-DAT-001 | CpstExtrnlPopupMapper.xml SQL 5개를 이관하고 list·view 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | EXTRNL_INFO_ID 채번(테이블 전체 MAX+1)을 시퀀스 등 동시성에 안전한 방식으로 바꾸고 생성 키를 반환한다 | 6.4, NF-001 | TC-DAT-002 | |
| REQ-DAT-003 | 수정 시 WRTER_ID를 수정자로 덮어쓰는 현행 규칙 유지 여부를 결정한다(원작성자 보존 권고, 수정자는 UPD_USER_ID) | 6.2 update | TC-DAT-003 | |
| REQ-DAT-004 | 대외정보 삭제 시 첨부(UNITY_ID)도 함께 삭제한다 | 7.5 | TC-DAT-004 | |
| REQ-DAT-005 | 진입 화면 목록(CpstExtrnlMapper.extrnlList)과 팝업 목록(list)을 하나의 조회로 통합한다 | 공유 현황(이중 경로), 5.3 | TC-DAT-005 | |
| REQ-DAT-006 | 미사용 컬럼 EXTRNL_INSTT_NM(대외기관명)의 입력 제공 여부를 결정한다 | 6.2 | TC-DAT-006 | |
| REQ-WEB-001 | 대외정보 목록·상세 API를 메뉴 공통으로 설계해 CPS_020502·CPW_020501 화면이 같은 계약으로 호출하게 한다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 팝업 저장 후 부모 목록 갱신(`opener.fn_PopupList`)을 React 공통 컴포넌트 + 상태 갱신으로 대체한다 | 7.1 view.do, 7.6 | TC-WEB-002 | |
| REQ-WEB-003 | 그 밖의 상속 URL(실패·미사용 17개)은 TO-BE에서 만들지 않는다 | 7.1(B) | TC-WEB-003 | |
| REQ-WEB-004 | 저장 실패 시 등록 화면으로 강제 이동하지 않고 입력값을 유지한 채 오류를 표시한다 | 7.4 | TC-WEB-004 | |
| REQ-SEC-001 | 작성자(suserId·suserBgnde)는 요청에서 받지 않고 인증 주체로 설정한다 | 7.3, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 메뉴별 기능 분리(현업 CPS_020502=등록·조회, 관리부서 CPW_020501=수정·삭제)를 화면이 아닌 서버 권한으로 적용한다 | 메뉴별 동작 분기, 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 대외정보 API 권한을 관리부서 메뉴(CPW_020501)에도 명시 등록할지, 현업 메뉴 자원 공유를 유지할지 결정한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 조회·수정·삭제 시 의뢰 건의 부서 소속(현업) 또는 관리부서 권한을 서버에서 검증한다 | 8.1, 8.2 IDOR | TC-SEC-004 | |
| REQ-SEC-005 | @SessionAttributes 세션 바인딩을 없애고 수정·삭제 대상 키는 경로 변수로 받는다 | 7.3 | TC-SEC-005 | |
| REQ-SEC-006 | 제목·내용은 저장 원문 그대로 두고 출력 시 이스케이프한다(React 기본). AS-IS ajax 목록의 이중 인코딩은 재현하지 않는다 | 8.2 XSS | TC-SEC-006 | |
| REQ-SEC-007 | 심의 상태별 등록·수정·삭제 허용 정책(예: 관리부서는 완료 건만)을 서버에서 적용한다 | 8.1 심의 상태 | TC-SEC-007 | |
| REQ-LOG-001 | 조회 실패를 삼키지 말고 오류 응답으로 반환한다 | 7.4 | TC-LOG-001 | |
| REQ-NF-001 | 첨부 용량 상한과 허용 확장자를 서버에서 검증하고 거부 시 오류를 반환한다 | 7.5, NF-003 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 (팝업·목록 API)**: view/ajaxListAll/update/ajaxDelete를 현업(CPS_020502)과 관리부서(CPW_020501) 화면이 함께 씀. 예를 들어 현업 요구로 "등록자 본인만 수정"을 서버에 넣으면 관리부서의 수정·삭제가 막히고, 관리부서 요구로 "완료 건만 수정"을 넣으면 현업 등록이 영향받음. 응답 필드 변경은 두 목록을 동시에 깨뜨림 | 상 | 중 | API 계약 고정, 권한 정책을 메뉴별로 정의(REQ-SEC-002), 두 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 (목록 SQL 이중화)**: 진입 목록은 CpstExtrnlMapper.extrnlList, 갱신 목록은 CpstExtrnlPopupMapper.list. 한쪽만 고치면(정렬·컬럼) 진입 직후와 저장 후 목록이 달라짐. CpstExtrnlService는 CpstExmntController도 주입받아 두 메뉴에 동시 영향 | 중 | 중 | REQ-DAT-005로 단일화 | |
| RSK-003 | **공유로 인한 변경 영향 (opener 계약)**: 상세 팝업이 부모의 `fn_PopupList` 함수 이름에 의존. 한쪽 부모 JSP에서 함수명을 바꾸면 저장 후 목록 갱신이 안 됨. 이름이 일반적이라 다른 팝업과 충돌 여지 | 중 | 중 | React 공통 컴포넌트 1개로 통합 | |
| RSK-004 | **공유로 인한 변경 영향 (권한 자원)**: 팝업 URL 권한이 CPS_020502에만 등록. 현업 메뉴를 비활성화(USE_AT='N')하거나 자원을 정리하면 관리부서 CPW_020501의 수정·삭제가 함께 막힘 | 중 | 중 | REQ-SEC-003 | |
| RSK-005 | 화면 버튼(alert)으로만 기능을 나눠 현업 사용자가 수정·삭제 URL을 직접 호출 가능. 그대로 이관하면 취약점도 이관 | 상 | 중 | REQ-SEC-002 | |
| RSK-006 | EXTRNL_INFO_ID 테이블 전체 MAX+1 채번 → 동시 등록 시 중복 | 중 | 하 | REQ-DAT-002 | |
| RSK-007 | 첨부 용량 무제한·차단 파일 무응답 → 디스크 고갈, 사용자 혼란 | 중 | 중 | REQ-NF-001 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 대외정보 수정·삭제 주체 정책(관리부서만 / 작성자 / 둘 다)과 심의 상태 조건 | 8.1, REQ-SEC-002·007 | 업무 담당 | | 미결 | |
| 3 | 수정 시 WRTER_ID 덮어쓰기 유지 여부 | 6.2, REQ-DAT-003 | 업무 담당 | | 미결 | |
| 4 | ajaxDelete 시 첨부 미삭제 여부(FileService "D" 동작) 실측 | 7.5 | 개발팀 | | 미결 | |
| 5 | paginator `sortString` 정렬 문자열이 SQL에 그대로 붙는지(주입 가능성) | 6.2 | 개발팀 | | 미결 | |
| 6 | `<form:textarea>` 출력 시 HTML 이스케이프 여부(defaultHtmlEscape 미설정, Spring 버전 미확인) | 8.2 | 개발팀 | | 미결 | |
| 7 | 권한 미등록 URL(7.1 B)의 인가 처리 방식 — Rsc_pgm_request.md 작성 후 반영 | 7.1, 8.1 | 개발팀 | | 미결(확인 필요) | |
| 8 | update.do가 세션 VO의 extrnlInfoId로 동작하는지(폼에 hidden 없음) 실측 | 7.3 | 개발팀 | | 미결 | |
| 9 | EXTRNL_INSTT_NM(대외기관명) 입력 기능 필요 여부 | 6.2 | 업무 담당 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(URL 24개), 4-인자 생성자로 JSP 경로 지정 | @RestController 명시 API 5개 |
| tilespopup 팝업 JSP 2개 + opener 콜백 | React 모달 컴포넌트 |
| GenericServiceImpl 상속(첨부 + 무의미한 결재 호출) | @Service에서 첨부만 명시 호출 |
| @SessionAttributes 세션 VO 바인딩 | 경로 변수 + 요청 DTO |
| EgovMap(목록) | DTO |
| selectKey `'EXI_'||MAX+1` | DB 시퀀스 / 공통 채번 |
| commons-validator(CpstExtrnlPopup.xml: extrnlSj 필수·500byte, extrnlCn 4000byte) | Bean Validation (@NotBlank, @Size) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 점검 결과)

- [x] extends GenericController / GenericServiceImpl — 5.1
- [x] egovframework.rte.* import — CpstExtrnlPopupController.java:L18~L19, CpstExtrnlPopupMapper.java:L5
- [x] `${` — Mapper XML 없음
- [x] Oracle 종속 — NVL, SUBSTR, TO_NUMBER, `||`, SYSDATE, TO_CHAR
- [x] 뷰 반환 — tilespopup 2종(Regist, View)
- [x] 결함성 소스: ajaxListAll·ajaxDelete 재정의가 상속 메서드와 동작이 같은 중복 코드(CpstExtrnlPopupController.java:L78~L109)
- [x] 결함성 소스: selectKey 별칭 `AS BSIS_REQEST_ID`(의미 불일치, XML:L52)
- [x] 결함성 소스: CpstExtrnlView.jsp `fn_delete` 삭제 로직 주석 + alert, 삭제 버튼은 노출(L129,L162~L171)
- [x] 결함성 소스: ajax 목록 `clearXSS` + `.text()` 이중 인코딩(CpstExtrnlView.jsp:L180~L183, CpstExmntView.jsp:L173~L176)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 메뉴별 기능 권한 정책 확정(현업=등록, 관리부서=수정·삭제, 심의 상태 조건)
2. 대외정보 API 5개 계약 확정(CpadAsocPopup과 같은 형태)
3. Mapper SQL 5개 이관, EXTRNL_INFO_ID 채번 개선, 목록 SQL 단일화(CpstExtrnl 담당과 협의)
4. 첨부 업로드 제한(용량·허용 확장자) 서버 적용
5. 권한 매핑 재작성(관리부서 메뉴 포함 여부 결정)
6. CPS_020502·CPW_020501 화면 회귀 테스트
