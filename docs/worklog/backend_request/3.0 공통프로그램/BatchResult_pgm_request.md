# BatchResult 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.28. 배치 실행 결과(TB_COSY_BATCH_RESULT: 배치ID·결과순번·배치명·시작/종료일시·결과상태·결과메시지·스케줄순번·수행구분)를 조회하는 **읽기 전용** Controller(`/cosy/batch/result/*`)입니다. 결과 행을 쓰는 쪽은 이 프로그램이 아니라 배치 실행 엔진(자동: cocm/quartz, 수동: cosy/batch/BatchServiceImpl.batchExecut)이므로, 엔진 구조와 파라미터 전달·실행자 기록 방식을 9장에 함께 정리합니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_030202 | 시스템 관리 > 배치관리 > 배치결과 로그 | 기타(시스템관리 COM_005_001) | 진입(목록·상세) | `/cosy/batch/result/list.do`, search.do, view.do | BatchResultList.jsp:L37, L88 / BatchResultView.jsp:L10 |
| COM_030203 | 시스템 관리 > 배치관리 > 배치결과 현황 | 기타(시스템관리) | 팝업(현황 상세의 결과 행 클릭) | `/cosy/batch/result/popup/view.do` | BatchSttusView.jsp:L107, L125-130 (BatchSttusController 화면) |

출처(메뉴·자원): blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L77-78(메뉴), L362-365(COM_030202_01~04), L368-370(COM_030203_01~03, `/cosy/batch/sttus/*`), L796-798(COM_030202 매핑 _01~_03), L801-804(COM_030203 매핑 _01~_03 + **COM_030202_04 popup/view.do**).

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 항목 | COM_030202 (결과 로그) | COM_030203 (결과 현황) | 근거 |
|---|---|---|---|
| 진입 | list.do — addReference로 기간 기본값 어제~오늘 | BatchSttusController(`/cosy/batch/sttus/*`)가 진입, 상세 화면에서 BatchResultService.list를 **직접 주입 호출**(같은 Mapper SQL, 기간=srchDe 하루, batchId·jobSn 조건) | BatchResultController.java:L36-42, BatchSttusController.java:L26-27, L51-77 |
| 상세 | view.do → tilessub BatchResultView (+IncBatchResultView include) | popup/view.do → tilespopup BatchResultPopupView (+같은 include) | BatchResultController.java:L44-59, BatchResultPopupView.jsp:L7, BatchResultView.jsp:L7 |
| 상세 파라미터 | 세션 VO 또는 hidden batchId·resultSn | goPopupPost params batchId, resultSn | BatchSttusView.jsp:L125-130 |
| 검색 조건 | srchBgnde~srchEndde(RGS_DT), resultSttusCdId(COM_057, 'COM_057_003' 제거), srchTy(id/nm)+srchWrd | batchId, jobSn, srchBgnde=srchEndde=srchDe | BatchResultList.jsp:L11-34, BatchResultMapper.xml:L24-47 |
| URL 권한 | _01 list, _02 search, _03 view | sttus 자원 _01~_03 + COM_030202_04(popup/view.do) | INSERT_COMSOL_MENU.sql:L796-804 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

표기 규칙은 템플릿 0장을 따릅니다. 출처 약어:

| 약어(파일명) | 전체 경로 |
|---|---|
| BatchResultController.java 외 batch 패키지 Java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/batch/ |
| BatchResultMapper.xml / BatchSttusMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/batch/ |
| Quartz.java / QuartzStart.java / QuartzServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cocm/quartz/ |
| QuartzMapper.xml / CommonMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cocm/quartz/, cocm/ |
| BatchResult{List,View,PopupView}.jsp, IncBatchResultView.jsp, BatchSttusView.jsp, BatchView.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cosy/batch/ |
| CustomInterceptor.java / StringUtil.java / CommonUtil.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ |
| context-security.xml / context-transaction.xml | blueit/cpms/src/main/resources/spring/ |
| INSERT_COMSOL_MENU.sql / CREATE_TB_COSOL.sql | blueit/cpms/DATABASE/COMSOL/20.INSERT/, 10.CREATE_ORACLE/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — BatchResultController (사용 메뉴 2개) / 배치 실행 결과 조회 |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 3.x 계열 / Spring 3.2 / MyBatis / Quartz 2.x API(JobBuilder·TriggerBuilder 사용, 버전 확인 필요) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 / Spring Batch 또는 Quartz Starter (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 4개(목록, 상세, 팝업 상세, 공통 include)를 React 목록·상세 모달로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | BatchResultController(60줄), BatchResultService(6), BatchResultServiceImpl(14), BatchResultMapper(10), BatchResultVO(58, BatchVO 상속), BatchResultMapper.xml(74줄, SQL 2개), JSP 4개. 결과 기록 경로(QuartzStart, BatchServiceImpl.batchExecut, QuartzMapper.quartzResult)는 의존 관계로 9장에 분석 |
| 제외 범위 | 배치 작업 관리(BatchController `/cosy/batch/*`), 배치 현황(BatchSttusController `/cosy/batch/sttus/*`), 배치 Job 정의(BatchJob*) — 별도 프로그램, 의존 관계만 |
| 전환 원칙 | 결과 조회 API는 두 메뉴 공통으로 설계. 결과 기록 스키마에 실행자·파라미터 컬럼 추가 여부는 결정 필요(15.2) |
| 전제 조건 | TB_COSY_BATCH_RESULT 기존 데이터 유지 |
| 제약 사항 | 다중 WAS에서 스케줄 중복 실행 방지 필요(9장) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 배치 결과 | TB_COSY_BATCH_RESULT. PK (BATCH_ID, RESULT_SN). 실행자 컬럼 없음 (CREATE_TB_COSOL.sql:L984-1010) |
| 결과상태(COM_057) | 001 성공, 002 실패, 003(현황 화면에서 미실행 표시용, 목록 필터에서 제거) |
| 수행구분(COM_056) | 001 자동, 002 수동 |
| sdate / jobDate | 배치 Bean·SQL에 전달되는 기준일자(yyyyMMdd) |

## 2. AS-IS 시스템 현황

공통 기준선을 따릅니다. 고유 사항:

| 항목 | 내용 | 출처 |
|---|---|---|
| 세션 사용 | `@SessionAttributes(types=BatchResultVO.class)` (BatchSttusController도 같은 VO 타입을 세션에 둠 → 같은 세션 키 `batchResultVO` 공유) | BatchResultController.java:L22, BatchSttusController.java:L23 |
| 소스 규모 | Java 5개 148줄 / 오버라이드 1(addReference) + 추가 매핑 1(popup/view.do) / SQL 2개(select) / JSP 4개 | |
| 공유 Service | BatchResultService를 BatchSttusController가 직접 주입 | BatchSttusController.java:L26-27, L62 |

## 3. 의존성·라이브러리 분석

공통 기준선. 결과 기록 경로가 org.quartz(JobBuilder, TriggerBuilder, StdSchedulerFactory, QuartzJobBean)에 의존(QuartzStart.java:L17-22, Quartz.java:L7-15). Quartz·spring-context-support 버전은 lib 미보유로 확인 필요.

## 4. 설정 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | `noRollback*` → REQUIRES_NEW, rollback-for=Exception | 배치 결과 기록을 본 작업 롤백과 분리 | `@Transactional(propagation=REQUIRES_NEW)` 명시 | 변경 | L21, L27 |
| (XML 없음) Quartz | `@Controller public class Quartz extends StdSchedulerFactory` — afterPropertiesSet에서 DB 스케줄 등록 | 스케줄러 기동 | Quartz Starter 또는 @Scheduled + ShedLock | 대체 | Quartz.java:L31-48, L74-165 |
| validator | Batch.xml(form batchVO) — 결과 조회는 검증 미사용 | - | - | - | validator/cosy/batch/Batch.xml:L8-24 |

## 5. eGov 프레임워크 의존 코드 분석

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController | 상속 | BatchResultController.java:L23 | list/view 상속 URL | REST Controller | 하 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | BatchResultServiceImpl.java:L74 | list/view | 일반 @Service | 하 |
| EgovAbstractServiceImpl | 상속 | QuartzServiceImpl.java:L16 | 결과 기록 | 일반 @Service | 하 |
| EgovIdGnrService | 주입 | BatchServiceImpl.java:L32-33 (batchIdGnrService) | 배치ID 채번(결과 조회와 무관) | DB 시퀀스 | 중 |
| egovframework @Mapper / EgovMap | 어노테이션·반환 | BatchResultMapper.java, BatchResultMapper.xml:L5 | MyBatis | @Mapper, DTO | 하 |

공통컴포넌트(첨부·결재): 해당 없음.

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 dataSource 1개.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cosy/batch/BatchResultMapper.xml | MyBatis | BatchResultMapper | 2 | TO_CHAR(DATE), REPLACE, `\|\|` | 이관 | 하 | L1-74 |
| (의존) cocm/quartz/QuartzMapper.xml quartzResult | MyBatis | QuartzMapper | 1 | 서브쿼리 MAX+1, NVL, SYSDATE | 채번 개선 | 중 | L44-52 |
| (의존) cocm/CommonMapper.xml executeSqlQuery / callProc | MyBatis | CommonMapper | 2 | **`${...sqlFilter(sqlQuery)}`** | 9장 | 상 | L6-8, L17-19 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_COSY_BATCH_RESULT, TB_COSY_CODE×2 | list/search.do(COM_030202), BatchSttusController.view(COM_030203) | srchTy(id/nm), srchWrd, resultSttusCdId, srchBgnde, srchEndde, batchId, jobSn | `TO_CHAR(A.RGS_DT,'YYYYMMDD') >= REPLACE(...)` (인덱스 미사용) | 없음 | ORDER BY RGS_DT DESC | L5-49 |
| view | select (VO) | 동일 | view.do(COM_030202), popup/view.do(COM_030203) | batchId, resultSn | - | 없음 | | L51-72 |
| (의존) quartzResult | insert | TB_COSY_BATCH_RESULT | QuartzStart(자동), BatchServiceImpl.batchExecut(수동) — `noRollbackInsert` | batchId, batchNm, batchBgndt, batchEnddt, resultSttusCdId, resultMsg, jobSn, batchExcCdId | `(SELECT NVL(MAX(RESULT_SN),0)+1 ...)`, NVL, SYSDATE | 없음 | **실행자 컬럼 없음**, 동시 실행 시 PK 충돌 가능 | QuartzMapper.xml:L44-52 |

- `${}`: BatchResultMapper.xml 0건. 의존 CommonMapper.xml의 `${...sqlFilter(sqlQuery)}` 3곳(executeSqlQuery L7, callProc L18, selectSqlQuery L23)은 배치 SQL·프로시저 실행용 동적 SQL — SQL Injection 위험 위치로 별도 표시(9장, 8.1).
- XML에 없는 GenericMapper id: duplchk, save, insert, update, updateSttus, delete → 상속 ajaxDuplChk/save/insert/update/delete 계열은 모두 BindingException(예외 삼킴). 결과 데이터 변경 경로는 이 Controller에 없음.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 조회 | GenericServiceImpl @Transactional + `*Impl.*` AOP | list/view | readOnly 트랜잭션 | |
| 결과 기록 | QuartzServiceImpl.noRollbackInsert → `noRollback*` REQUIRES_NEW | 자동·수동 실행 결과 | REQUIRES_NEW 명시 | 본 작업 실패·롤백에도 결과 행은 커밋 (context-transaction.xml:L27, QuartzServiceImpl.java:L45-47) |
| 수동 실행 본 작업 | BatchServiceImpl.batchExecut 전체가 `*` advice(rollback-for Exception) 트랜잭션 | SQL·프로시저·Bean 실행 | 작업 단위 트랜잭션 재설계 | 자동 실행(QuartzStart)은 QuartzJobBean이라 AOP 대상 아님 → quartzSql 등 호출 단위 트랜잭션 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| RESULT_SN | INSERT 안 서브쿼리 `NVL(MAX(RESULT_SN),0)+1 WHERE BATCH_ID` | TB_COSY_BATCH_RESULT | 시퀀스 또는 잠금 하 채번 (같은 배치의 Job 여러 개·수동/자동 동시 실행 시 PK 충돌 → 결과 기록 실패를 예외 삼킴으로 잃음) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cosy/batch/result/*")` (BatchResultController.java:L21). 생성자 `super(BatchResultVO.class, BatchResultService.class, "/cosy/batch", "BatchResult")` → 뷰 `tilessub/cosy/batch/BatchResult{List,View}`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list (+오버라이드 addReference) | /cosy/batch/result/list.do, search.do | POST(goAction) | String(뷰) | BatchResultList (20건 페이징, list.do일 때 기간 어제~오늘 초기화) | 메뉴 진입, BatchResultList.jsp:L37, BatchResultView.jsp:L10 (COM_030202) | GET /api/batch/results?from&to&status&keyword&batchId&jobSn&page | 변경 | GenericController.java:L143-164, BatchResultController.java:L36-42 |
| 상속 view | /cosy/batch/result/view.do | POST | String(뷰) | BatchResultView | BatchResultList.jsp:L88 (COM_030202) | GET /api/batch/results/{batchId}/{resultSn} | 변경 | GenericController.java:L203-218 |
| 추가 popubView | /cosy/batch/result/popup/view.do | POST(goPopupPost) | String(뷰) | `tilespopup/cosy/batch/BatchResultPopupView`, POPUP_TITLE | BatchSttusView.jsp:L125-130 (COM_030203) | 위와 동일 | 변경 | BatchResultController.java:L44-59 |
| (간접) BatchResultService.list | - (BatchSttusController.view 내부 호출) | - | - | BatchSttusView의 slist | /cosy/batch/sttus/view.do (COM_030203) | GET /api/batch/results?batchId&jobSn&from=to=srchDe | 유지 | BatchSttusController.java:L56-62 |

**(B) 추가 매핑**: popup/view.do(위 표).

**(C) 상속만 된 URL**: listAll/searchAll, ajaxList/ajaxListAll/ajaxView(동작, 미등록), regist/modify(뷰 JSP 없음), save/insert/update/updateSttus/delete/ajax 쓰기 계열·ajaxDuplChk(SQL 없음 → 실패), exceldown 계열. 모두 TB_COSY_RSC 미등록 → 로그인 사용자 누구나 호출 가능(Rsc_pgm_request.md 8.1 ③).

### 7.2 API 설계 원칙

공통 원칙. 고유: 기간 검색은 `RGS_DT` 범위 조건(`>= :from AND < :to+1`)으로 바꿔 인덱스 사용, 결과 메시지(최대 4000byte, 스택트레이스 포함)는 상세 API에서만 반환.

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | 차단 없음(조회 전용이라 영향 작음) | 전체 | DTO | BatchResultController.java:L25-30 |
| CustomInterceptor | Interceptor | 로그인 확인·시스템 로그. **noneSecureUrl에 `ajaxExecut` 포함** | *.do | Security 일원화 | CustomInterceptor.java:L40, L188-212 |

### 7.4 예외 처리

공통(예외 삼킴). popup/view.do는 조회 실패 시 빈 VO로 팝업 표시(BatchResultController.java:L48-55).

### 7.5 파일 업로드·다운로드·엑셀

해당 없음(엑셀·파일 호출 없음).

### 7.6 CORS·세션 (React 연계)

BatchResultController와 BatchSttusController가 같은 세션 속성(batchResultVO)을 공유 → 두 메뉴를 오가면 검색 조건이 섞일 수 있음. TO-BE는 무상태 API.

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 자원 | COM_030202_01 list, _02 search, _03 view, _04 popup/view | 사용 API만 | INSERT_COMSOL_MENU.sql:L362-365 |
| 메뉴별 | COM_030202: _01~_03 / COM_030203: _04 (+ sttus 자원) | REQ-SEC-001 | L796-804 |
| 미등록 URL | ajaxList/ajaxListAll/ajaxView 등 → 로그인 사용자 누구나 결과 메시지(스택트레이스·SQL 오류 포함 가능) 조회 | 상속 URL 제거 | Rsc_pgm_request.md 8.1 ③ |
| **배치 수동 실행 익명 호출 (의존 프로그램, 소스 확인)** | `/cosy/batch/ajaxExecut.do`(BatchController.java:L78-99)는 ① TB_COSY_RSC에 등록되어 있지 않고(INSERT_COMSOL_MENU.sql의 `/cosy/batch/*` 자원은 L352-359 list~delete 8개뿐, ajaxExecut는 intrfc용 주석 행 L382만 존재) → egov-security 인가 대상 아님, ② CustomInterceptor `noneSecureUrl` enum에 `ajaxExecut`가 있어 URL 끝 이름이 `ajaxExecut`이면 로그인 확인도 생략(CustomInterceptor.java:L40, L188-189). → **비로그인 상태로 POST `batchId`·`jobDate`·`jobParam`을 보내 임의 배치를 수동 실행 가능**. jobParam은 화면이 보내지 않는 값이지만 서버가 그대로 받아(BatchController.java:L86) SQL/프로시저 문자열의 `#키#` 치환에 쓰고(BatchServiceImpl.java:L125-140) BeanName 배치에는 Map으로 전달(L142-146). 실행 결과는 BATCH_EXC_CD_ID=COM_056_002(수동)로만 남고 실행자는 기록되지 않음 | 수동 실행 API는 배치관리(COM_030201) 권한 + 인증 필수, jobParam 화이트리스트, 실행자 기록 | 좌동 |
| 같은 구조 | `/cosy/intrfc/ajaxExecut.do`(IntrfcView.jsp:L118)도 동일 조건(자원 주석 처리 L382) → 익명 실행 가능 추정(별도 문서 확인 필요) | 동일 | |

### 8.2 보안 취약점 점검

- [x] SQL Injection: BatchResultMapper.xml `${}` 0건
- [ ] 의존: CommonMapper `${sqlFilter(...)}` 동적 SQL — sqlFilter가 따옴표·괄호·SELECT/UPDATE/DELETE 등을 제거하는 블랙리스트 방식(StringUtil.java:L597-620). 우회 가능성과 함께, 정상 SQL도 망가져 SQL형 배치가 사실상 동작하지 않을 가능성(확인 필요)
- [ ] **익명 배치 실행**(8.1)
- [ ] 결과 메시지에 스택트레이스 저장·노출(BatchServiceImpl.java:L157, L166, L174)
- [ ] XSS: BatchSttusView.jsp:L107 `onclick="fn_view('${r.batchId}', '${r.resultSn}')"` 미이스케이프(값은 시스템 생성이라 위험 낮음)

## 9. 배치·스케줄러

결과를 생성하는 실행 엔진 구조(의존 관계)를 정리합니다.

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 스케줄 등록 | `Quartz`(@Controller, StdSchedulerFactory 상속) afterPropertiesSet → selectQuartzList(USE_AT='Y' 배치×Job) → Cron 식 생성 → JobDetail(QuartzStart) 등록. jobDataMap에 batchId, jobDate(=빈 값), cronId, batchExcCdId=COM_056_001 등 | 기동 시, 배치 등록·수정·삭제 시 quartzRestart() | DB 스케줄 → Quartz 트리거 | TB_COSY_BATCH, TB_COSY_BATCH_JOB | 없음 | Quartz Starter(JDBC JobStore) 또는 @Scheduled + ShedLock | Quartz.java:L74-165, QuartzMapper.xml:L5-30, BatchController.java:L60, L67, L74 |
| 자동 실행 | QuartzStart.executeInternal: JOB_PARAM(`k=v&k=v`)을 Map으로 → `jobDate`·`sdate` 추가 → 방법별 실행(SQL/프로시저/BeanName `execute(Map)`/인터페이스 `execute(String,HashMap)`) → finally noRollbackInsert | Cron | 결과 1행 기록 | TB_COSY_BATCH_RESULT | 선행 조건(PRECDNG_AT) 미충족 시 `_TEMP` 트리거로 1시간 간격 최대 10회 재시도 | Spring Batch Job / Quartz Job, 재시도 정책 | QuartzStart.java:L41-43, L75-165, L176-215 |
| 수동 실행 | BatchController.ajaxExecut → BatchServiceImpl.batchExecut (QuartzStart와 같은 로직, jobSn=1 고정, BATCH_EXC_CD_ID=COM_056_002) | 화면 버튼 | 결과 1행 기록 | 동일 | 실패 시 결과 기록 후 BaseException | 인증·권한 필수 API | BatchController.java:L78-99, BatchServiceImpl.java:L103-186, BatchView.jsp:L275-280 |

**확인 요청 사항에 대한 답 (소스 근거)**

| 질문 | 답 | 출처 |
|---|---|---|
| 배치 실행기가 sdate 등 파라미터를 넘기는가 | **넘긴다.** 자동·수동 모두 `tMap = stringToMap(JOB_PARAM)` 후 `tMap.put("jobDate", jobDate)`, `tMap.put("sdate", jobDate)`. 값 형식은 **yyyyMMdd**(`jobDate.replaceAll("-","")`). JOB_PARAM에 sdate가 있어도 실행일로 덮어씀. SQL·프로시저형은 실행문 안의 `#sdate#`, `#jobDate#`(대소문자 무시)를 치환, BeanName형은 Map 그대로 `execute(Map)`에 전달, 인터페이스형은 `execute(batchId, HashMap)` | QuartzStart.java:L121-149, BatchServiceImpl.java:L111-152, StringUtil.java:L546-554 |
| 자동 실행 시 jobDate 값 | Quartz가 jobDataMap에 넣는 jobDate는 selectQuartzList에 JOB_DATE 컬럼이 없어 빈 값 → QuartzStart가 **실행 시점의 오늘**(DateUtil.getNowDate(), yyyy-MM-dd)로 대체 | Quartz.java:L97, L153, QuartzStart.java:L84-85 |
| 수동 실행 시 jobDate / jobParam | 화면이 보낸 jobDate(없으면 오늘). 화면은 jobDate·batchId만 보내는데 Controller가 `dbEntity.setJobParam(entity.getJobParam())`로 **DB의 JOB_PARAM을 빈 값으로 덮어씀** → 수동 실행에서는 배치에 설정된 JOB_PARAM이 전달되지 않음(결함 의심) | BatchView.jsp:L276-279, BatchController.java:L84-86 |
| sdate를 받는 Bean 예 | CpcaPlanBatchController, CpiaPlanBatchController, IntrfcBatchController, PsnSyncController, CplwLrgIfBatchController, CocmGwdocListImport, CocmGwmtgListImport (`imap.get("sdate")`) | 각 클래스(예: blueit/cpms/src/main/java/com/tyli/cpms/cpca/plan/CpcaPlanBatchController.java:L40) |
| 실행 사용자 ID 기록 방식 | **기록하지 않는다.** TB_COSY_BATCH_RESULT에 사용자 컬럼이 없고 quartzResult INSERT에도 없음. 구분은 BATCH_EXC_CD_ID(자동/수동)뿐. CommonMapper.executeSqlQuery/callProc가 Map에 `userId=CommonUtil.getUserId()`를 넣지만 SQL에서 쓰이지 않으며, 자동 실행(Quartz 스레드)에서는 인증 정보가 없어 빈 문자열. 또 `ajaxExecut.do`는 CustomInterceptor의 시스템 로그 대상 URL 목록(getUrls)에 없어 TB_COSY_LOG에도 남지 않음. Bean형 배치가 VO를 새로 만들면 CommonVO.suserId 초기값도 빈 문자열 | CREATE_TB_COSOL.sql:L984-995, QuartzMapper.xml:L44-52, CommonMapper.java(executeSqlQuery·callProc), CommonUtil.java:L37-44, CustomInterceptor.java:L42-80 |

- 다중 서버: Quartz는 RAMJobStore(StdSchedulerFactory 기본, 별도 quartz.properties 없음 — 확인 필요)로 WAS마다 같은 스케줄이 등록되어 **중복 실행** 가능. TO-BE ShedLock 또는 JDBC JobStore 클러스터 모드.

## 10. 외부 연계

해당 없음(결과 조회 자체는 연계 없음). 인터페이스형 배치(COM_052_004)는 별도 인터페이스 프로그램 문서 범위.

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 배치 결과 | DB 결과 테이블 + e.printStackTrace()(BatchServiceImpl.java:L160, L170) | 구조화 로그 + 결과 테이블, 실패 알림 |
| 감사 | 수동 실행자 미기록(9장) | 실행자·파라미터 기록 (REQ-LOG-001) |
| 화면 조회 로그 | list/search/view.do는 COM_004_001/002로 TB_COSY_LOG 기록 | 유지 |

## 12. 빌드·배포·운영 환경

공통 기준선. 고유: 스케줄러 활성 노드 지정(프로파일/설정 플래그) 필요.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 기간(최대 1개월) 결과 목록 조회 | 1초 이내 | RGS_DT 인덱스 사용 확인 |
| NF-002 | 가용성 | 다중 노드에서 같은 스케줄 1회만 실행 | 중복 0건 | 2노드 테스트 |
| NF-003 | 보안 | 배치 실행 API 익명 호출 | 401/403 | 침투 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | list(조건 조합)/view | AS-IS 결과 일치 |
| 메뉴별 | COM_030202 목록·상세 / COM_030203 현황 상세의 결과 목록·팝업 | 같은 API로 동작 |
| 엔진 | 자동·수동 실행 시 sdate 형식(yyyyMMdd)·JOB_PARAM 전달·결과 행 기록·실패 시 결과 행 유지 | 9장 표대로 (수동 JOB_PARAM 누락은 수정 후 기준) |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 배치 결과 목록·상세를 `/api/batch/results` 하나로 제공하고 결과 로그(COM_030202)·결과 현황(COM_030203) 두 메뉴가 같은 API를 쓴다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 목록 API는 기간·상태·키워드·batchId·jobSn 조건을 모두 지원한다 (현황 화면 내부 호출 조건 포함) | 7.1, 6.2 | TC-WEB-002 | |
| REQ-WEB-003 | 상속으로만 생긴 쓰기·ajax URL을 만들지 않는다 (결과는 읽기 전용) | 7.1 (C) | TC-WEB-003 | |
| REQ-DAT-001 | BatchResultMapper.xml SQL 2개를 이관하고 결과가 같아야 한다. 기간 조건은 인덱스를 쓰는 범위 조건으로 바꾼다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | RESULT_SN 채번 동시성을 보장한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 결과 기록은 본 작업과 별도 트랜잭션(REQUIRES_NEW)으로 유지한다 | 6.3 | TC-DAT-003 | |
| REQ-SEC-001 | 결과 조회 API는 COM_030202 또는 COM_030203 권한 보유자에게 허용한다 (메뉴 공통 API의 권한 OR) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 배치 수동 실행 API는 인증과 배치관리 권한을 필수로 하고, noneSecureUrl 같은 이름 기반 예외를 두지 않는다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 수동 실행 파라미터(jobParam)는 클라이언트 입력을 그대로 SQL 치환에 쓰지 않는다 | 8.1, 9 | TC-SEC-003 | |
| REQ-BAT-001 | 배치 기준일 파라미터(sdate·jobDate, yyyyMMdd)와 JOB_PARAM 전달 규약을 TO-BE에서 동일하게 유지한다 | 9 | TC-BAT-001 | |
| REQ-BAT-002 | 수동 실행 시 DB의 JOB_PARAM이 빈 값으로 덮이지 않게 한다 | 9 | TC-BAT-002 | |
| REQ-BAT-003 | 다중 노드에서 스케줄 중복 실행을 막는다 | 9 | TC-BAT-003 | |
| REQ-LOG-001 | 배치 결과에 실행자(수동 실행 사용자, 자동은 SYSTEM)와 실행 파라미터를 기록한다 | 9, 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 내부 호출**: BatchSttusController가 BatchResultService.list를 직접 호출해 batchId·jobSn·하루 기간 조건으로 씀. 결과 로그 화면에 맞춰 list SQL 조건(예: 기간 필수화, 페이징 강제)을 바꾸면 현황 상세의 결과 목록이 비거나 잘림 | 중 | 중 | 공통 조회 서비스에 조건 계약 명시, 두 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 세션 VO 공유**: 두 Controller가 같은 세션 키 batchResultVO를 써서 한 화면 수정이 다른 화면 검색 조건에 영향 | 하 | 중 | 무상태 API | |
| RSK-003 | **공유로 인한 변경 영향 — 팝업 권한**: popup/view.do 자원(COM_030202_04)은 현황 메뉴에만 매핑. 결과 로그 메뉴 권한으로 통합하면 현황 전용 사용자가 팝업을 못 엶 | 중 | 중 | REQ-SEC-001 OR 정책 | |
| RSK-004 | 익명 배치 실행 경로가 TO-BE 전환 전까지 운영에 존재 | 상 | 중 | 즉시 조치(자원 등록 + noneSecureUrl 제거) 검토 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | TB_COSY_BATCH_RESULT에 실행자·파라미터 컬럼 추가 여부 | 9, 11 | DBA·업무 | | 미결 | |
| 2 | 수동 실행 JOB_PARAM 덮어쓰기가 의도인지(화면에서 파라미터 입력 기능 계획 여부) | 9 | 개발팀 | | 미결 | |
| 3 | 운영 WAS 대수와 Quartz JobStore 설정(quartz.properties 존재 여부) | 9 | 운영팀 | | 미결 | |
| 4 | sqlFilter 적용으로 SQL형 배치가 실제 동작하는지(운영 배치 중 SQL형 존재 여부) | 8.2 | 운영팀 | | 미결 | |

## 부록 A. 전환 매핑

| AS-IS | TO-BE |
|---|---|
| list/search.do | GET /api/batch/results |
| view.do / popup/view.do | GET /api/batch/results/{batchId}/{resultSn} |
| QuartzStart / BatchServiceImpl.batchExecut | Quartz Job / Spring Batch Job + 공통 실행기 |
| noRollbackInsert(REQUIRES_NEW) | @Transactional(REQUIRES_NEW) |

## 부록 B. 소스 분석 체크리스트

- [x] eGov 상속: GenericController/GenericServiceImpl, EgovAbstractServiceImpl(QuartzServiceImpl), @Mapper, EgovMap, EgovIdGnrService(BatchServiceImpl)
- [x] javax: javax.servlet.http.HttpServletRequest (BatchResultController.java:L3)
- [x] `${}` 0건(BatchResultMapper) / 의존 CommonMapper 3건 / Oracle: TO_CHAR, REPLACE, NVL, SYSDATE
- [x] SQL 없는 상속 Mapper id: duplchk, save, insert, update, updateSttus, delete
- [x] DISALLOWED_FIELDS 빈 배열
- [x] org.quartz 사용(Quartz, QuartzStart) / 결재·파일: 없음

## 부록 C. 전환 작업 단계

1. 결과 조회 API(공통) 구현, 현황 화면 내부 호출을 같은 서비스로 연결
2. 실행 엔진 이관(Quartz Starter 또는 Spring Batch), sdate·JOB_PARAM 규약 유지, 실행자 기록 추가
3. 수동 실행 API 보안 적용(인증·권한·파라미터 검증)
4. 다중 노드 중복 실행 방지 후 전환
