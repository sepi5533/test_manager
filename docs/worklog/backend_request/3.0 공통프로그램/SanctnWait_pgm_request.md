# SanctnWait 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

> 결재 대기함 목록 Controller입니다. 결재 엔진(SanctnService·상태 전이·콜백·알림)은 기준 문서 [Sanctn_pgm_request.md](Sanctn_pgm_request.md) 10장을 따르며, 이 문서는 `/sanctn/wait/*` URL과 대기함 고유 동작만 다룹니다.

## 공유 현황

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_910101 | 나의 업무(관리부서) > 결재함 > 결재 대기문서 | 관리부서 (MENU_TY COM_005_002) | 진입 | /sanctn/wait/list.do, /sanctn/wait/search.do (상세는 /sanctn/view.do → SanctnController) | {J}/cosy/sanctn/SanctnWaitList.jsp:L33, L95 / 메뉴 blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L93, 자원 연결 L830-833 |
| COM_920101 | 나의 업무(현업부서) > 결재함 > 결재 대기문서 | 현업 (COM_005_003) | 진입 | COM_910101과 동일 | SanctnWaitList.jsp:L33, L95 / INSERT_COMSOL_MENU.sql:L135, L969-972 |
| (메인) | 메인 할 일 목록 > 결재 대기 바로가기 | 공통 | 호출 | /sanctn/wait/list.do (goMenu로 메뉴ID 지정) | {J}/cocm/layout/IncToDoList.jsp:L123-127 |
| (결재 엔진) | 결재 처리 후 복귀 | 공통 | 호출 | /sanctn/wait/list.do (sanctnPageTy=WT일 때) | {J}/cosy/sanctn/IncSanctn.jsp:L264, {J}/cosy/sanctn/IncSanctnBase.jsp:L239 |
| (알림) | 결재 알림 COM_002(다음 결재자) 링크 메뉴 | 현업 메뉴 고정 | 링크 | 메뉴 COM_920101 | blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L145 |

URL 자원: COM_000002_01 `/sanctn/wait/list.do`, COM_000002_02 `/sanctn/wait/search.do` — SECU_AT='N' (INSERT_COMSOL_MENU.sql:L413-414).

메뉴별 분기:

| 구분 | 같은 URL | 분기 파라미터 | 동작 차이 | 출처 |
|---|---|---|---|---|
| 관리부서 vs 현업 메뉴 | /sanctn/wait/list.do | 없음 | **분기 없음**. 세션 사용자가 현 결재자(진행 상태 COM_009_003)인 진행 문서. 위임 대리자·업무담당자로 받은 문서 포함 | {S}/SanctnWaitController.java:L55-56, {X}/SanctnMapper.xml:L8-64, L125-128 |
| 목록 진입 vs 검색 | list.do / search.do | URL | list.do는 새 VO(세션 기본값)로 초기화, search.do는 요청 VO 그대로 (srchYy, sanctnKndId, srchTy/srchWrd + **suserId 바인딩 가능**) | {S}/SanctnWaitController.java:L50-54 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...:L라인`. 줄임: {S}=blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn, {G}=blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic, {X}=blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/sanctn, {J}=blueit/cpms/WebContent/WEB-INF/jsp |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상 · 중 · 하 |
| 난이도 | 상 · 중 · 하 |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — SanctnWaitController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | SanctnWaitList.jsp → React 결재함 화면 (진행현황 SanctnList와 같은 컴포넌트, box 파라미터만 다름) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | SanctnWaitController(78줄), 사용 SQL: SanctnMapper.list(+comSubQuery), SanctnWaitList.jsp(98줄) |
| 제외 범위 | SanctnService/ServiceImpl/Mapper·VO 전체(기준 문서 Sanctn_pgm_request.md), 결재 처리(/sanctn/ajaxSanctnProcs.do), 상세 이동(/sanctn/view.do) |
| 전환 원칙 | 대기함 조건(진행 문서 + 세션 사용자가 현 결재자)을 유지하고, 진행현황 목록 API와 하나로 합침 |
| 전제 조건 | DB 스키마 변경 없음 |
| 제약 사항 | 결재 엔진 문서의 상태 코드·권한 판정 규칙과 일치해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 결재 대기문서 | 문서 상태 COM_011_003(진행)이고 세션 사용자의 결재자 상태가 COM_009_003(진행)인 결재 |
| sanctnPageTy=WT | 결재 대기 페이지 표시. 상세 include에서 결재 버튼 계산(calPage) 조건 |
| comSubQuery | 사용자별 결재 대상(결재자 ∪ 공람자 ∪ 위임 대리자 ∪ 업무담당자) SQL 조각 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 | 변경 | 공통 기준선 |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | {S}/SanctnWaitController.java:L6 |
| 퍼시스턴스 | MyBatis + PageBounds | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles | REST + React | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션, 세션 사용자 ID는 CommonVO.suserId 기본값(CommonUtil.getUserId()) (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126) |
| 이 프로그램의 세션 사용 | @SessionAttributes 없음 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cosy.sanctn.SanctnWaitController | 결재 대기함 목록 | 1 | SanctnService 공유 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 1 | 주입만 하고 쓰지 않는 서비스 4개(SanctnKnd/User/Dsplay/Opn) ({S}/SanctnWaitController.java:L30-40) |
| Controller 수 / URL 수 | 1 / 오버라이드 1(list.do·search.do) + 상속 20 | 화면 사용 2 |
| SQL | SanctnMapper.list 1개(+comSubQuery) | 기준 문서 6.2 |
| JSP 수 | 1 (SanctnWaitList.jsp) | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException | 자체 예외 | - | 대체 | {S}/SanctnWaitController.java:L19-20 |
| 2 | mybatis-paginator | 미확인 | PageBounds/PageList (getPageBounds, getPageTotalCnt) | 공통 페이징 | - | 대체 | L59-60 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| (공통 기준선 참조) | 미확인 | - | - | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | import 검색 결과 없음 |

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Servlet | action | DispatcherServlet | *.do | REST | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| dispatcher-servlet.xml | TilesViewResolver | tilessub/cosy/sanctn/SanctnWaitList | 제거 | 제거 | 공통 기준선 |
| context-security.xml | sqlRolesAndUrl (SECU_AT='Y'만) | 이 URL은 권한 매핑 제외 | 8장 | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-135 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | 이 Controller는 설정값을 읽지 않음 | - | 소스 검색 결과 propertyService 사용 없음 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 클래스 수 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController (EgovMessageSource·EgovPropertyService 주입 포함) | 상속 | 1 | 목록·상속 URL | 상속 제거, 결재 조회 API로 통합 | 하 |
| BaseException / EgovBizException | 사용 | 1 | 목록 조회 예외 삼킴 (L62-66) | @RestControllerAdvice | 하 |
| EgovMap | 간접 | - | SanctnMapper.list 결과 행 | DTO | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| 대기함 API | ① 별도 API ② 결재 목록 API의 box=wait | **②** 권장 | SQL·응답 구조가 진행현황과 같음 (SanctnMapper.list 공유) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 | 공통 | Hikari | |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cosy/sanctn/SanctnMapper.xml (공유) | MyBatis | SanctnMapper | 1 (list) + comSubQuery | TO_CHAR(SYSDATE,'YYYYMMDDHH24MISS'), `\|\|`, UNION, CASE+MAX | 기준 문서와 함께 이관 | 중 | {X}/SanctnMapper.xml:L8-130 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select EgovMap | TB_COSY_SANCTN, _KND, TB_COSY_RSC, TB_COSY_CODE, TB_COSY_PSN_USER + comSubQuery(TB_COSY_SANCTN_USER, _DSPLAY, TB_COSY_MNDT, _MNDT_KND, TB_COBZ_JOBCHRG, _USER) | list.do/search.do (service.list(vo, PageBounds)) | 위와 같음 | 없음 | 대기함 조건: SANCTN_STTUS_CD_ID='COM_011_003'(L122-124, Controller가 강제) + sanctnPageTy='WT' → T.SANCTN_USER_STTUS_CD_ID='COM_009_003'(L125-128). 정렬 UPD_DT DESC | {X}/SanctnMapper.xml:L70-130 |

- `${}` 사용 0건. 요청 바인딩된 suserId가 comSubQuery의 `#{suserId}` 4곳에 들어감 (8.2).
- 결재자 중복 허용 시(같은 사람이 결재선에 2번) 대기 상태 우선순위를 MAX로 정함 (L5-7 주석, L19-23).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | *Impl 전체 REQUIRED | SanctnServiceImpl.list(조회) | readOnly=true | context-transaction.xml:L24-39 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 조회 전용 | - | - |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@Controller @RequestMapping("/sanctn/wait/*")`, `GenericController<SanctnVO, SanctnService>` 상속, 뷰 경로 `/cosy/sanctn` + 접두어 `SanctnWait` ({S}/SanctnWaitController.java:L22-44). list()는 @RequestMapping 없이 오버라이드하지만 부모 메서드의 매핑(`/list.do`, `/search.do`)을 그대로 받음.

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| SanctnWaitController (오버라이드) | /sanctn/wait/list.do | GET/POST | String (Tiles) | tilessub/cosy/sanctn/SanctnWaitList (SanctnWaitList.jsp). model: list, sanctnVO | COM_910101, COM_920101, 메인, 결재 처리 후 복귀 | `GET /api/approvals?box=wait&page=&size=` (사용자는 세션) | 변경 | {S}/SanctnWaitController.java:L47-69 |
| SanctnWaitController (오버라이드) | /sanctn/wait/search.do | POST | String (Tiles) | 동일 | SanctnWaitList.jsp:L33 | 동일 + `year, kindId, q, qType(sj/doc/knd)` | 변경 | 동일 |

처리 상세 (list.do / search.do):
1. URL에 "list"가 있으면 addReference로 새 VO 생성(검색조건 초기화, 세션 사용자 기본값) ({S}/SanctnWaitController.java:L52-54).
2. sanctnSttusCdId="COM_011_003"(진행), sanctnPageTy="WT" 강제 (L55-56) → 요청값으로 상태를 바꿀 수는 없음.
3. service.list(vo, getPageBounds(vo)) → 총건수 계산 → model "list" (L58-61). 예외는 로그 후 빈 목록 (L62-66).
4. 목록 행 클릭 시 JSP가 CNNC_PARAM + sanctnId + sanctnPageTy=WT + cnncRscPttrn을 form에 넣고 `/sanctn/view.do`(SanctnController)로 이동, 팝업 종류면 업무 화면을 팝업으로 직접 호출 (SanctnWaitList.jsp:L80-95).

상속 URL (화면 미사용, 같은 SanctnService라 동작은 기준 문서 Sanctn_pgm_request.md 7.1(나)와 동일):

| URL | 동작 요약 | TO-BE | 출처 |
|---|---|---|---|
| listAll.do, searchAll.do | 오버라이드 안 됨 → 대기 조건 없이 사용자 결재 대상 전체(작성·회수 제외) | 미생성 | {G}/GenericController.java:L174 |
| view.do | GenericController.view → service.view → SanctnWaitView 뷰(JSP 없음) | 미생성 | L203 |
| regist.do, modify.do | SanctnWaitRegist 뷰 없음 | 미생성 | L228, L246 |
| **save.do / update.do / delete.do (+ajaxSave/ajaxUpdate/ajaxDelete)** | TB_COSY_SANCTN MERGE·상태 UPDATE·삭제 — **결재 상태 위조·삭제 가능** | 미생성 | L273, L343, L407 |
| insert.do, updateSttus.do, ajaxDuplChk.do (+ajax) | SQL id 없음 → 실패 | 미생성 | L308, L378, L436 |
| ajaxList.do, ajaxListAll.do, ajaxView.do | 대기 조건 없음, 요청 VO 그대로 → 타인 결재 목록·임의 결재 정보 JSON | 미생성 | L472, L494, L515 |
| exceldown*.do | 목록 엑셀(화면 미사용) | 미생성 | L697-739 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /sanctn/wait/list.do | GET /api/approvals?box=wait (진행현황 box=all과 같은 API) |
| 요청 파라미터 | SanctnVO 전체 바인딩 | 허용 필드 DTO (year, kindId, q, qType, page, size) |
| 응답 형식 | JSP model | {items:[{sanctnId, kindId, kindNm, title, docNo, status, updDt, updUser, route(연결 화면 키), popup:{at,width,height}, bizKey}], total} |
| 페이징 | PageBounds | page/size/total |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS | Binder | 빈 배열 → suserId·sdeptId 등 전 필드 바인딩 허용 | /sanctn/wait/* | DTO 허용 필드 | {S}/SanctnWaitController.java:L71-76 |
| CustomInterceptor | Interceptor | 로그인 확인·selectedMenuId | 전체 | Spring Security | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L169-216 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| 목록 조회 예외 삼킴 → 빈 목록 | {S}/SanctnWaitController.java:L62-66 | 오류 응답 반환 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 화면 미사용 (상속 exceldown*만 존재) | - | 미생성 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 인증 전달 방식 | 공통 (세션). 목록 사용자는 서버 세션에서만 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 | COM_000002_01/02 SECU_AT='N' → 로그인만 필요. 메뉴 권한(TB_COSY_AUTH_MENU)은 메뉴 노출에만 작용 | 인증 필수, 대기함은 본인 데이터만이므로 메뉴 권한 분리 불필요(결정 필요) | INSERT_COMSOL_MENU.sql:L413-414 |
| 데이터 권한 | 세션 사용자 기준 SQL (comSubQuery) | 유지, 사용자 ID는 세션에서만 | {X}/SanctnMapper.xml:L26-59 |

### 8.2 보안 취약점 점검

- [ ] **타인 결재 대기함 조회**: /sanctn/wait/search.do는 요청 VO를 그대로 쓰고 DISALLOWED_FIELDS가 비어 있어 `suserId=다른사번`을 보내면 그 사용자의 대기 문서 목록이 조회됨 ({S}/SanctnWaitController.java:L50-59, L71-76, {X}/SanctnMapper.xml:L26, L29, L41, L55). → REQ-SEC-001
- [ ] **상속 URL로 결재 상태 위조·삭제**: /sanctn/wait/save.do·update.do·delete.do가 SanctnService로 동작 (기준 문서 8.2). → REQ-WEB-002
- [ ] SQL Injection: `${}` 없음
- [ ] XSS: 제목 등 JSP `<c:out>` 출력 (확인 필요: fn_sanctnMove 인자에 CNNC_PARAM 문자열 삽입 방식)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 검색 결과 없음 |

## 10. 외부 연계 (결재 모듈 사용 방식)

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 모듈 | com.tyli.cpms.cosy.sanctn.SanctnService | 호출 | Java | service.list(vo, PageBounds) — 결재 엔진 조회만 사용, 결재 처리·콜백·알림은 상세 화면(/sanctn/incSanctn.do, ajaxSanctnProcs.do)에서 수행 | 화면 조회 | 결재 조회 API(box=wait) | 기준 문서 10장 |
| 알림 링크 | TB_COSY_TRSM_FORM | 수신 | 링크 | 결재 요청 알림(COM_002)이 현업 메뉴 COM_920101로 연결 | 이벤트 | 수신자 부서별 링크 결정 (기준 문서 REQ-INT-007) | INSERT_COMSOL_BASIS.sql:L145 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg 후 빈 목록 | 구조화 로그 + 오류 응답 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 공통 | 공통 기준선 | 공통 결정 | |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 대기함 목록 응답 (comSubQuery 4개 UNION, 메인 진입마다 호출) | AS-IS 이하 | 부하 테스트·실행계획 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| SQL 결과 비교 | 결재자 본인·위임 대리자·업무담당자·중복 결재자 케이스별 대기 건수 | AS-IS와 일치 |
| 통합 테스트 | 관리부서·현업 메뉴, 메인 바로가기, 결재 처리 후 복귀 | 같은 결과 |
| 보안 | suserId 위조 차단 | 세션 사용자 결과만 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet 의존 제거 (jakarta 전환) | 2.1 | TC-ENV-001 | |
| REQ-EGV-001 | GenericController 상속을 제거하고 결재 조회 API로 통합한다 | 5.1 | TC-EGV-001 | |
| REQ-DAT-001 | SanctnMapper.list(+comSubQuery) 대기함 조건(COM_011_003 + COM_009_003) 결과를 AS-IS와 비교한다 | 6.2 | TC-DAT-001 | |
| REQ-WEB-001 | 관리부서(COM_910101)·현업(COM_920101) 대기함과 진행현황을 메뉴 공통 API `GET /api/approvals?box=wait\|all`로 설계한다 | 7.1, 공유 현황 | TC-WEB-001 | |
| REQ-WEB-002 | /sanctn/wait/* 상속 URL(save/update/delete/insert/updateSttus/ajax*/exceldown*/listAll/view/regist/modify)을 만들지 않는다 | 7.1, 8.2 | TC-WEB-002 | |
| REQ-WEB-003 | 목록 응답에 상세 이동 정보(연결 화면 라우트 키, 팝업 여부·크기, 업무 키)를 포함해 /sanctn/view.do 경유를 없앤다 | 7.1 처리 상세 4 | TC-WEB-003 | |
| REQ-SEC-001 | 대기함 사용자 ID는 서버 세션에서만 결정하고 suserId 요청 바인딩을 차단한다 | 8.2 | TC-SEC-001 | |
| REQ-SEC-002 | 메뉴별 권한 분리 필요 여부를 결정한다 (AS-IS는 SECU_AT='N'으로 로그인 사용자 전체 허용) | 8.1 | TC-SEC-002 | |
| REQ-LOG-001 | 목록 조회 예외를 삼키지 않고 오류 응답으로 반환한다 | 7.4 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향**: 대기함은 SanctnMapper.list와 comSubQuery를 진행현황(/sanctn/list.do), 메뉴 결재 건수 배지(sanctnCntView)와 공유. 대기함 요구로 comSubQuery를 고치면 진행현황·배지 건수가 바뀌고, 관리부서·현업 두 메뉴에 동시에 반영됨 | 중 | 중 | box별 조건을 명시 파라미터로 분리, 건수 API와 목록 API 결과 일치 테스트 | |
| RSK-002 | **공유로 인한 변경 영향**: 결재 엔진의 현 결재자 판정(위임·업무담당자) 규칙 변경 시 대기함 목록과 상세 버튼 권한이 어긋날 수 있음 | 중 | 하 | 대기함 조건과 ApprovalPolicy를 같은 규칙 클래스로 | |
| RSK-003 | suserId 위조로 타인 결재 대기 목록 노출 (AS-IS 운영 중) | 중 | 중 | REQ-SEC-001 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 대기함·진행현황 API 통합 여부 | 5.3 | 개발팀 | | 미결 | |
| 2 | 메뉴별 권한 분리 필요 여부 | 8.1 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| /sanctn/wait/list.do, search.do | GET /api/approvals?box=wait |
| list() 오버라이드에서 상태·페이지 강제 | 서비스 쿼리 조건 box=wait 고정 |
| PageBounds | page/size |
| SanctnWaitList.jsp | React 결재함 (진행현황과 공용) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] egovframework.rte: BaseException, EgovBizException
- [x] javax.servlet: HttpServletRequest
- [x] `${}`: 0건
- [x] 뷰 반환: Tiles SanctnWaitList
- [x] DISALLOWED_FIELDS 빈 배열

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 결재 엔진 조회 서비스(기준 문서)에 box=wait 조건 구현
2. 대기함 SQL 결과 비교 (케이스별)
3. React 결재함 화면 연결, /sanctn/wait/* 폐기
