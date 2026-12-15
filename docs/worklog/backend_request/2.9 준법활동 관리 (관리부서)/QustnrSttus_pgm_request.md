# QustnrSttus 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 90 | CPW_070603 | 준법활동 관리(관리부서) > 설문 관리 > 설문 현황 | /cobz/qustnrsttus/list.do | 첨부파일 | 진입: QustnrSttusController / QustnrSttusService └ QustnrSttusServiceImpl / QustnrSttusMapper + QustnrPlanAllUserService, QustnrPlanDeptService, QustnrPlanUserService (각 └ Impl / Mapper). 호출: OathSttusController(`{JAVA}/cobz/oath/`) + OathPlanFormService, OathPlanUserService |

> 소스상 확인 결과
> - QustnrSttusController가 주입한 QustnrPlanAllUserService·QustnrPlanDeptService·QustnrPlanUserService는 **어디에서도 호출되지 않는다**(`{Q}/QustnrSttusController.java:L33-40`, 클래스 내 참조 없음). 대상자 현황은 QustnrSttusMapper의 SQL로 직접 조회한다.
> - OathSttusController 호출 이유: 설문 현황 상세 화면의 "알림 전송" 버튼이 자기 Controller의 `/cobz/qustnrsttus/ajaxTrsmSend.do`가 아니라 서약 현황의 `/cobz/oathsttus/ajaxTrsmSend.do`를 호출한다(`{JSP}/cobz/qustnr/QustnrSttusView.jsp:L406`). OathPlanFormService·OathPlanUserService는 OathSttusController의 주입 의존성일 뿐 알림 전송 경로에서는 쓰이지 않는다(`{JAVA}/cobz/oath/OathSttusController.java:L34-38,L133-156`). Oath* 상세는 별도 문서.

---

## 0. 템플릿 사용 안내

### 표기 규칙

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV, LIB, CFG, EGV, DAT, WEB, SEC, BAT, INT, LOG, BLD, NF) |
| 출처 약어 | `{JAVA}` = blueit/cpms/src/main/java/com/tyli/cpms, `{Q}` = {JAVA}/cobz/qustnr, `{GEN}` = {JAVA}/cosy/generic, `{XML}` = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/qustnr, `{RES}` = blueit/cpms/src/main/resources, `{JSP}` = blueit/cpms/WebContent/WEB-INF/jsp |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상·중·하 (템플릿 정의 동일) |
| 확인 필요 | 소스만으로 확정할 수 없는 사항 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 준법활동 관리(관리부서) > 설문 관리 > 설문 현황 (CPW_070603) / 프로그램: QustnrSttus |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*), Spring 3.2 XML, Java 1.8 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 LTS (작성 시점 버전 확인 필요) |
| 프론트엔드 연계 | JSP 4개(QustnrSttusList/View/PopupList/PopupImage)는 React로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | QustnrSttusController, QustnrSttusService/Impl, QustnrSttusMapper(.java/.xml), QustnrSttusVO(← QustnrPrstnVO ← QustnrPlanVO 상속 체인), 이 화면이 호출하는 `/cobz/oathsttus/ajaxTrsmSend.do` 의 호출 관계 |
| 제외 범위 | OathSttusController 및 Oath* 상세(별도 문서), 설문 응답(QustnrPrstn — TB_COBZ_QUSTNR_PRSTN_* 소유), 공통 첨부파일·알림(TrsmUtil) |
| 전환 원칙 | 업무 로직 유지, 조회 위주 화면은 REST 조회 API로 전환 |
| 전제 조건 | DB 스키마 변경 없음 |
| 제약 사항 | 설문 계획(QustnrPlan)에서 상태가 COM_024_005/006인 계획만 대상 (`{XML}/QustnrSttusMapper.xml:L36`) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 설문 현황 | 결재 완료되어 제출 진행 중(COM_024_005)·완료(COM_024_006)인 설문 계획의 제출률·보기별 응답률·대상자 제출 여부 |
| 제출 여부(SUBMIT_AT) | TB_COBZ_QUSTNR_PRSTN_USER.SUBMIT_AT (Y 제출, S 임시저장으로 추정 — 확인 필요, NULL 미제출) |
| 대상구분(TARGET_SE) | COM_908_001 전사 ~ 005 업무담당자 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 LTS | 변경 | |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet (`{Q}/QustnrSttusController.java:L6`) | jakarta.servlet | 변경 | |
| 퍼시스턴스 | MyBatis + paginator(PageBounds) | MyBatis 3.5+ | 변경 | Mapper 메서드가 PageBounds 인자 직접 사용 |
| 비동기 | TrsmUtil extends Thread | @Async | 대체 | `{Q}/QustnrSttusController.java:L111-113` |
| 뷰 | JSP + Tiles3 + jsonView | REST + React | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성
공통 기준선과 동일.

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cobz.qustnr (QustnrSttus*) | 설문 현황 | 5 (Controller, Service, Impl, Mapper, VO) | VO는 QustnrPrstnVO→QustnrPlanVO→QustnrQestnVO→QustnrExtyVO→CommonVO 상속 |
| com.tyli.cpms.cobz.oath (OathSttusController) | 서약 현황 | 호출만 | 알림 전송 URL 공유 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller 156줄, Impl 58줄, VO 88줄 |
| Controller 수 / URL 수 | 1 / 실사용 9 (+ 다른 프로그램 URL 1) | 7.1 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 11 (+resultMap 1) | 517줄 |
| JSP 수 | 4 | {JSP}/cobz/qustnr/QustnrSttus*.jsp |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (직접 사용)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException | 자체 예외 | - | 대체 | `{Q}/QustnrSttusController.java:L25-26` |
| 2 | egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | - | 대체 | `{Q}/QustnrSttusMapper.java:L9-11` |
| 3 | com.github.miemiedev mybatis-paginator / com.paginator | 미확인(jar 미보유) | PageBounds를 Service·Mapper 시그니처에 직접 사용 | Pageable/PageRequest DTO | - | 대체 | `{Q}/QustnrSttusService.java:L5,L14-20`, `{Q}/QustnrSttusMapper.java:L5,L16-22` |

### 3.2 지원 종료·보안 취약 라이브러리
공통 기준선 참조.

### 3.3 사내·외부 비공개 라이브러리
해당 없음 (QustnrSttus*.java import 검색 결과).

## 4. 설정 분석

### 4.1 web.xml 분석
공통 기준선 참조.

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `*Impl.*` | QustnrSttusServiceImpl 전체(조회 메서드 포함 쓰기 트랜잭션) | @Transactional(readOnly=true) 기본 + update만 쓰기 | 변경 | `{RES}/spring/context-transaction.xml:L26,L37` |
| sql-mapper-config.xml | com.paginator.OffsetLimitInterceptor + OracleDialect | PageBounds 페이징 SQL 생성 | PageHelper 또는 OFFSET/FETCH 직접 작성 | 대체 | `{RES}/sqlmap/config/sql-mapper-config.xml:L23-28` |
| globals.properties | Globals.FileImgExtsn | 보기 이미지 판정(allowFile) | application.yml | 변경 | `{RES}/egovProps/globals.properties:L141` |

### 4.3 Properties·환경별 설정
공통 기준선 참조. 이 프로그램 고유 키는 Globals.FileImgExtsn(VO 초기값, `{Q}/QustnrExtyVO.java:L29`)뿐.

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<QustnrSttusVO, QustnrSttusService> | 상속 | `{Q}/QustnrSttusController.java:L31` | list/view 등 자동 URL, update·ajaxList·addViewReference 오버라이드 | 상속 제거, 명시적 REST | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | `{Q}/QustnrSttusServiceImpl.java:L13` | 공통 CRUD. update는 GenericServiceImpl.update(comFile→getSanctnId→mapper.update→comSanctn)를 그대로 사용 | 일반 @Service, update는 상태변경 전용 메서드 2개로 분리 | 중 |
| GenericMapper + egov @Mapper | 상속·애노테이션 | `{Q}/QustnrSttusMapper.java:L9-12` | Mapper | MyBatis @Mapper | 하 |
| PageBounds | Service·Mapper 인자 | `{Q}/QustnrSttusService.java:L14-20`, `{Q}/QustnrSttusController.java:L80-88,L130` | 대상자/답변 목록 페이징 | Pageable | 중 |
| EgovMap | resultType | `{XML}/QustnrSttusMapper.xml:L16,L181,L257,L275,L328,L378,L418,L466` | 조회 결과 | DTO | 중 |
| BaseException / EgovBizException | catch | `{Q}/QustnrSttusController.java:L65-69,L92-96,L117-121,L134-138` | 예외 로그 후 삼킴 | 공통 예외 처리 | 하 |
| EgovMessageSource | 부모 주입 | `{Q}/QustnrSttusController.java:L56,L64,L106,L115,L139,L146` (common.msg.save.*, common.msg.trsm.*, qustnr.answerView, qustnr.imageView) | 메시지·팝업 제목 | MessageSource | 하 |
| @SessionAttributes(types=QustnrSttusVO.class) | 애노테이션 | `{Q}/QustnrSttusController.java:L30` | 세션 VO | 제거 | 중 |
| 미사용 주입 | @Resource | `{Q}/QustnrSttusController.java:L33-40` (QustnrPlanAllUser/Dept/UserService) | 없음 | 제거 | 하 |

### 5.2 eGov 공통컴포넌트(사내 공통) 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 조회 | /file/fileList.do include, /file/imageView.do | Y | 계획 첨부·보기 이미지 표시 | 공통 파일 API | `{JSP}/cobz/qustnr/QustnrSttusView.jsp:L126,L274`, `QustnrSttusPopupImage.jsp:L6` |
| 첨부파일 저장(부수효과) | GenericServiceImpl.update → fileService.comFile(request, entity, "S") | Y | 상세 화면이 fileList include로 hidden `fileVriablNm`을 보내므로 update.do 시 comFile이 실행됨(신규 파일 없으면 실질 변경 없음으로 추정 — 확인 필요) | 상태변경 API에서 파일 처리 제거 | `{GEN}/GenericServiceImpl.java:L123-133`, `{JSP}/cocm/file/FileList.jsp:L7-8` |
| 결재 | GenericServiceImpl.update → sanctnService.getSanctnId/comSanctn | - | 상세 화면에 결재 include 없음 → sanctnVriablNm 미전송 → 실질 결재 처리 없음 | 호출 제거 | `{SAN}`=`{JAVA}/cosy/sanctn/SanctnServiceImpl.java:L74-76,L108-110` |
| 알림 | TrsmUtil (Thread) | Y | 미제출자 알림 | 알림 서비스 + @Async | 7.1, 10장 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (공통) | 공통 기준선 |
| 알림 전송 URL | Oath 공유 유지 / 설문 전용 | 설문 전용 API 권고 (알림 종류 코드 확정 필요) | 15.2 No.1 |

## 6. 데이터 접근 계층

### 6.1 DataSource
공통 기준선 참조.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cobz/qustnr/QustnrSttusMapper.xml | MyBatis | QustnrSttusMapper | 11 (+resultMap 1) | TO_CHAR(TO_DATE), LISTAGG … WITHIN GROUP ×4, FROM DUAL, ROUND, TO_NUMBER, `\|\|`, CDATA 대량 사용, 상관 서브쿼리 다수 | 유지(Oracle) + 성능 점검 | 상 | `{XML}/QustnrSttusMapper.xml` |

#### SQL id별 상세

| SQL id | 유형 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 / 특이사항 | 출처 |
|---|---|---|---|---|---|
| list | select(EgovMap) | QUSTNR_PLAN, COSY_CODE×3 | Generic list/search | STTUS_CD_ID IN ('COM_024_005','COM_024_006') 고정, TO_CHAR(TO_DATE), REPLACE, `UPPER LIKE '%'\|\|..\|\|'%'`. **결함**: srchQustnrKndCdId가 STTUS_CD_ID와 비교(L41) | `{XML}/QustnrSttusMapper.xml:L16-57` |
| view | select(qustnrSttusVO) | QUSTNR_PLAN, PLAN_JOB_CHRG, JOBCHRG_CODE, PLAN_CLSF, PSN_CLSF, PRSTN_USER, PSN_USER_HIST, PLAN_DEPT, PLAN_USER, JOBCHRG, JOBCHRG_USER, COSY_CODE | Generic view, update(결과 미사용) | LISTAGG ×4, 대상구분별 CASE 상관 서브쿼리로 USER_CNT(대상자 수), SUBMIT_CNT(제출 수) 계산 | `{XML}/QustnrSttusMapper.xml:L59-161` |
| qestnList | select(resultMap qustnrQestnMap + 중첩) | PLAN_QESTN, COSY_CODE | addViewReference(qlist) | TO_NUMBER(QESTN_SN) | `{XML}/QustnrSttusMapper.xml:L6-14,L163-178` |
| selectQestnExtyList | select(EgovMap, 중첩) | PLAN_EXTY, COCM_FILE, PRSTN_ANSWER, PRSTN_USER | qestnList collection | ROUND(CHECK_CNT/SUBMIT_CNT*100,1), `SELECT (..)/(..) FROM DUAL` 서브쿼리(CHECK_RATE — 제출 0건이면 0으로 나누기 오류 가능, 바깥 CASE에서 덮어쓰지만 안쪽 서브쿼리는 계산됨 → 확인 필요), N+1 구조 | `{XML}/QustnrSttusMapper.xml:L181-243` |
| update | update | QUSTNR_PLAN | Controller.update 오버라이드 → GenericServiceImpl.update | 동적 SET: srchPage=end → STTUS_CD_ID='COM_024_006', srchPage=delay → SUBMIT_ENDDE 변경. 둘 다 아니면 `SET WHERE` 문법 오류 | `{XML}/QustnrSttusMapper.xml:L246-255` |
| answerList | select(EgovMap, PageBounds) | PRSTN_ANSWER, PRSTN_USER | popupList | 보기별 응답자 USER_ID·주관식 답변 | `{XML}/QustnrSttusMapper.xml:L257-271` |
| allUserList | select(PageBounds) | QUSTNR_PLAN, PSN_USER_HIST, PRSTN_USER | ajaxList(COM_908_001) | TO_CHAR(..,'YYYY-MM-DD HH24:MI:SS'), CDATA, MAX/GROUP BY | `{XML}/QustnrSttusMapper.xml:L275-325` |
| deptUserList | select(PageBounds) | PLAN_DEPT, QUSTNR_PLAN, PSN_USER_HIST, PRSTN_USER | ajaxList(COM_908_002) | TO_CHAR, CDATA, GROUP BY | `{XML}/QustnrSttusMapper.xml:L328-375` |
| userList | select(PageBounds) | PLAN_USER, PRSTN_USER, PSN_USER_HIST | ajaxList(COM_908_003) | TO_CHAR | `{XML}/QustnrSttusMapper.xml:L378-415` |
| clsfUserList | select(PageBounds) | QUSTNR_PLAN, PLAN_CLSF, PSN_USER_HIST, PRSTN_USER | ajaxList(COM_908_004) | TO_CHAR, CDATA, GROUP BY | `{XML}/QustnrSttusMapper.xml:L418-463` |
| jobChrgUserList | select(PageBounds) | PLAN_JOB_CHRG, QUSTNR_PLAN, JOBCHRG, JOBCHRG_USER, PSN_USER_HIST, PRSTN_USER | ajaxList(COM_908_005) | TO_CHAR, BETWEEN, CDATA, GROUP BY | `{XML}/QustnrSttusMapper.xml:L466-516` |

> 대상자 산출 규칙이 view(USER_CNT)와 *UserList, 그리고 QustnrPlan*Mapper.trsmTargetList(설문 계획 문서)에 각각 따로 구현되어 있어 조건이 미묘하게 다르다(예: jobChrg는 view에서 USER_TY_CD_ID 조건 없음 L147 vs 목록 L488). TO-BE에서 공통 대상자 조회로 통합 검토.

#### `${}` 사용 위치 (SQL Injection 위험)

| 파일 | 위치 | 내용 | 조치 |
|---|---|---|---|
| QustnrSttusMapper.xml | 없음 | `${` 0건 (`{XML}/*.xml` 전수 grep) | - |
| (간접) paginator 정렬 | `{GEN}/GenericController.java:L798,L805` | sortString → ORDER BY (라이브러리 처리 확인 필요) | 정렬 화이트리스트 |

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut `*Impl.*` + GenericServiceImpl @Transactional | QustnrSttusServiceImpl 전 메서드(조회도 읽기전용 아님) | 조회 readOnly=true, 상태변경만 쓰기 트랜잭션 | `{RES}/spring/context-transaction.xml:L26,L37`, `{GEN}/GenericServiceImpl.java:L26` |
| 상태 변경(update.do) | Controller.update에서 service.view(결과 미사용) 후 service.update → [comFile → getSanctnId → QustnrSttusMapper.update → comSanctn] 한 트랜잭션. view와 update는 **서로 다른 트랜잭션**(Controller에서 각각 호출) | 단일 Mapper + 공통 파일/결재 서비스 | 상태변경 전용 서비스 메서드 1개(트랜잭션 1개)로 통합, 불필요한 view 호출 제거 | `{Q}/QustnrSttusController.java:L53-73` |
| 여러 Mapper 묶음 | 해당 없음 (쓰기 Mapper는 QustnrSttusMapper.update 1개) | - | - | |
| 트랜잭션 밖 처리 | TrsmUtil Thread 알림 | 알림 | @Async | `{Q}/QustnrSttusController.java:L111-113`, `{JAVA}/cobz/oath/OathSttusController.java:L142-144` |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 신규 ID 생성 없음 (상태·종료일 변경만) | - | - |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

Controller 매핑: `@RequestMapping("/cobz/qustnrsttus/*")` (`{Q}/QustnrSttusController.java:L29`). 뷰 이름 tilessub/cobz/qustnr//QustnrSttus{List|View}, 팝업은 tilespopup.

#### (1) 화면에서 실제 호출하는 URL

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| QustnrSttusController(상속) | /cobz/qustnrsttus/list.do | GET/POST | String(뷰) | QustnrSttusList.jsp | 메뉴 진입 | GET /api/qustnr/status?page&size&srchSttusCdId&srchQustnrKndCdId&srchBgnde&srchEndde&srchTy&srchWrd | 변경 | `{GEN}/GenericController.java:L143` |
| (상속) | /cobz/qustnrsttus/search.do | GET/POST | String(뷰) | QustnrSttusList.jsp | 목록 검색, 상세 목록 버튼 | (위와 동일) | 변경 | `QustnrSttusList.jsp:L25`, `QustnrSttusView.jsp:L135` |
| (상속+addViewReference) | /cobz/qustnrsttus/view.do | GET/POST | String(뷰) | QustnrSttusView.jsp (qustnrSttusVO: USER_CNT·SUBMIT_CNT, qlist: 질문별 보기 응답 수·응답률) | 목록 행 클릭 | GET /api/qustnr/status/{planId} | 변경 | `{Q}/QustnrSttusController.java:L47-51`, `QustnrSttusList.jsp:L72` |
| (오버라이드) | /cobz/qustnrsttus/update.do | POST | ModelAndView(Redirect→view.do)+Flash | redirect | 상세 "제출 연장"(srchPage=delay), "제출 종료"(srchPage=end) | PATCH /api/qustnr/status/{planId}/submit-end-date {submitEndde} / POST /api/qustnr/status/{planId}/close | 변경 | `{Q}/QustnrSttusController.java:L53-73`, `QustnrSttusView.jsp:L374-387` |
| (오버라이드) | /cobz/qustnrsttus/ajaxList.do | POST | ModelAndView(jsonView) | JSON {list, qustnrSttusVO.pageTotalCnt} — 대상구분별 5개 SQL 분기 | 상세 대상자 목록(검색·페이징) | GET /api/qustnr/status/{planId}/targets?submitAt&srchTy&srchWrd&page&size | 변경 | `{Q}/QustnrSttusController.java:L75-98`, `QustnrSttusView.jsp:L414` |
| QustnrSttusController(추가) | /cobz/qustnrsttus/popup/list.do, /popup/search.do | POST | String(뷰) | tilespopup/cobz/qustnr/QustnrSttusPopupList (answerList, 10건 페이징) | 상세 보기별 응답자 보기 | GET /api/qustnr/status/{planId}/questions/{qestnId}/extys/{extySn}/answers?page | 변경 | `{Q}/QustnrSttusController.java:L127-141`, `QustnrSttusView.jsp:L463` |
| QustnrSttusController(추가) | /cobz/qustnrsttus/popup/imageView.do | POST | String(뷰) | tilespopup/cobz/qustnr/QustnrSttusPopupImage (VO만 전달, 이미지는 /file/imageView.do) | 상세 보기 이미지 클릭 | 제거 (React 모달 + GET /api/files/…) | 제거 | `{Q}/QustnrSttusController.java:L143-148`, `QustnrSttusView.jsp:L473`, `QustnrSttusPopupImage.jsp:L6` |
| (상속) | /cobz/qustnrsttus/regist.do | GET/POST | String(뷰) | tilessub/…/QustnrSttusRegist — **JSP 없음**(오류 화면 예상) | 목록 "등록" 버튼 | 제거 (버튼 삭제) | 제거 | `QustnrSttusList.jsp:L30`, `{GEN}/GenericController.java:L228,L842` |
| **OathSttusController** | /cobz/oathsttus/ajaxTrsmSend.do | POST(ajax) | ModelAndView(jsonView) | JSON {resultCd, message}. TrsmUtil.setTrsm(**"CPW_312"**, "", userIdArr) | 상세 "알림 전송"(체크한 대상자) | POST /api/qustnr/status/{planId}/notifications {userIds[]} (알림 종류 코드 확정 필요) | 변경 | `QustnrSttusView.jsp:L389-409`, `{JAVA}/cobz/oath/OathSttusController.java:L133-156` |

#### (2) 정의되어 있지만 화면에서 호출하지 않는 URL

| URL | 출처 | 비고 |
|---|---|---|
| /cobz/qustnrsttus/ajaxTrsmSend.do (추가 메서드) | `{Q}/QustnrSttusController.java:L100-125` | 알림 종류 **"CPW_314"**. 화면은 Oath URL(CPW_312)을 호출 → 어느 쪽이 맞는지 확인 필요 |
| listAll.do, searchAll.do, modify.do, save.do, insert.do, updateSttus.do, delete.do, ajaxDuplChk.do, ajaxListAll.do, ajaxView.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxDelete.do, exceldown.do, exceldownJxls.do, exceldownJsp.do | `{GEN}/GenericController.java:L174-754` | {JSP} grep 결과 호출 없음. QustnrSttusMapper.xml에 insert/delete/updateSttus/duplchk SQL이 없어 호출 시 MyBatis 오류. TO-BE 미구현 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cobz/qustnrsttus/{동작}.do | /api/qustnr/status REST |
| 요청 파라미터 | form + srchPage(delay/end)로 동작 구분, targetSe로 SQL 분기 | 동작별 별도 엔드포인트, targetSe는 서버가 계획에서 조회 |
| 응답 형식 | JSP/jsonView | { code, message, data } |
| 페이징 | PageBounds(대상자 기본 pageUnit, 팝업 10) | page, size, total |

### 7.3 Interceptor·Filter·ArgumentResolver
공통 기준선 참조. `@InitBinder` 빈 DISALLOWED_FIELDS (`{Q}/QustnrSttusController.java:L150-155`).

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| try-catch 후 로그, 실패 메시지 Flash/JSON | `{Q}/QustnrSttusController.java:L58-72,L77-97` | @RestControllerAdvice |
| update SQL에서 srchPage 누락 시 SQL 문법 오류 → 실패 메시지만 표시 | `{XML}/QustnrSttusMapper.xml:L246-255` | 엔드포인트 분리로 원천 차단 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 목록(계획 첨부) | /file/fileList.do include (pfileUnityId) | - | GET /api/files/{unityId} (`QustnrSttusView.jsp:L126,L274`) |
| 보기 이미지 보기 | popup/imageView.do → /file/imageView.do | 이미지 판정 Globals.FileImgExtsn | React 모달 (`QustnrSttusPopupImage.jsp:L6`, `{XML}/QustnrSttusMapper.xml:L191-192`) |
| 업로드 | 해당 없음 (단, update.do 시 GenericServiceImpl.update가 comFile 호출 — 5.2) | - | 제거 |
| 엑셀 | 해당 없음 (exceldown*.do 상속 매핑만, 화면 호출 없음. 참고로 OathSttusController는 exceldown 오버라이드 보유 `{JAVA}/cobz/oath/OathSttusController.java:L79-80`) | - | 필요 시 신규 요구 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 공통 결정 따름. 제출 종료·연장·알림 API는 CSRF 보호 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 | egov-security 세션, CustomInterceptor | Spring Security | `{JAVA}/cosy/util/CustomInterceptor.java:L196-198` |
| URL 권한 | DB 기반(TB_COSY_RSC 등). `/cobz/qustnrsttus/*` 등록 여부 DB 확인 필요. 이 화면이 `/cobz/oathsttus/ajaxTrsmSend.do`를 호출하므로 설문 현황 권한 사용자에게 서약 현황 URL 권한도 필요 — 권한 데이터 확인 필요 | 설문 전용 알림 API로 분리해 권한 일치 | `{RES}/spring/context-security.xml:L102-130` |
| 세션 사용자 | CommonVO.suserId(EgovUserDetailsHelper). 이 프로그램 SQL은 사용자 ID를 기록하지 않음(update에 UPD_USER_ID 없음) | 상태 변경 이력(변경자·일시) 기록 여부 결정 | `{XML}/QustnrSttusMapper.xml:L246-255` |
| 세션 VO | @SessionAttributes(QustnrSttusVO). Oath URL 호출 시 OathSttusVO도 세션에 보관됨 | 제거 | `{Q}/QustnrSttusController.java:L30`, `{JAVA}/cobz/oath/OathSttusController.java:L31` |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 확인 필요
- [ ] 응답자 식별 노출: answerList가 보기별 응답자 USER_ID와 답변을 반환 — 설문 익명성 정책 확인 필요 (`{XML}/QustnrSttusMapper.xml:L257-271`)
- [ ] 서버 검증 부재: 제출 연장 종료일(submitEndde) 형식·기간 검증 없음, 이미 완료(COM_024_006)된 계획 재연장 차단 없음
- [ ] Mass Assignment: DISALLOWED_FIELDS 비어 있음
- [ ] 알림 대상(userIdArr)이 해당 계획 대상자인지 서버 검증 없음 (`{JAVA}/cobz/oath/OathSttusController.java:L141-144`)
- [ ] CustomInterceptor 파라미터 전체 로그

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | QustnrSttus*.java에서 @Scheduled/Quartz 검색 결과 없음. 제출 기간 만료 시 자동 종료 로직도 없음(수동 "제출 종료"만 존재) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 미제출자 알림 | 사내 알림(TrsmUtil 내부 — 별도 문서) | 송신 | TrsmUtil.setTrsm + Thread.start | 실제 호출: OathSttusController.ajaxTrsmSend("CPW_312") / 미사용: QustnrSttusController.ajaxTrsmSend("CPW_314") | 수동(버튼) | 알림 서비스 + @Async | 알림 종류 코드 확정 필요 (`{JAVA}/cobz/oath/OathSttusController.java:L143`, `{Q}/QustnrSttusController.java:L112`) |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | log4j2 | Logback/Log4j2 최신 |
| 예외 | StringUtil.exceptionMsg 후 삼킴 | 공통 예외 처리 |
| 상태 변경 감사 | 없음 | 제출 연장·종료 이력 로그 검토 |

## 12. 빌드·배포·운영 환경
공통 기준선 참조.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 현황 상세(view의 대상구분별 상관 서브쿼리, 보기별 응답 집계 N+1) 응답 | 전사 대상 계획 기준 AS-IS 이하 | 실행계획·부하 테스트 |
| NF-002 | 성능 | 대상자 목록(ajaxList) 페이징 응답 | AS-IS 이하 | 부하 테스트 |
| NF-003 | 정합성 | 제출 0건 계획에서 응답률 조회 오류 없음 | 오류 0건 | 경계값 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 대상구분 5종 대상자 목록, 제출 연장/종료, 알림 전송 | 분기 커버 |
| API 비교 테스트 | 목록·상세(USER_CNT, SUBMIT_CNT, 보기별 CHECK_CNT·CHECK_RATE)·대상자·답변 응답 비교 | 데이터 일치 |
| SQL 결과 비교 | 11개 SQL 결과 비교 | 100% 일치 |
| 통합 테스트 | 설문 계획(결재 완료→COM_024_005) → 응답(QustnrPrstn) → 현황 반영 | 시나리오 통과 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | QustnrSttusController의 GenericController 상속을 제거하고 실사용 URL을 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | QustnrSttusServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | Service·Mapper 시그니처의 PageBounds를 TO-BE 페이징 객체로 바꾼다 | 5.1, 3.1 | TC-EGV-003 | |
| REQ-EGV-004 | egov @Mapper, EgovMap 결과를 MyBatis @Mapper, DTO로 바꾼다 | 5.1 | TC-EGV-004 | |
| REQ-EGV-005 | 미사용 주입(QustnrPlanAllUser/Dept/UserService)을 제거한다 | 5.1 | TC-EGV-005 | |
| REQ-DAT-001 | QustnrSttusMapper.xml 11개 SQL을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 제출 연장(SUBMIT_ENDDE 변경)과 제출 종료(STTUS_CD_ID=COM_024_006)를 별도 SQL·서비스 메서드로 분리한다 | 6.2, 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | 상태 변경 시 공통 첨부(comFile)·결재(getSanctnId/comSanctn) 호출과 불필요한 view 조회를 제거하고 단일 트랜잭션으로 처리한다 | 5.2, 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 조회 메서드는 읽기 전용 트랜잭션으로 지정한다 | 6.3 | TC-DAT-004 | |
| REQ-DAT-005 | 보기별 응답률 SQL의 0 나누기 가능 서브쿼리(FROM DUAL)를 안전하게 바꾼다 | 6.2, 13 | TC-DAT-005 | |
| REQ-DAT-006 | 목록 검색조건 srchQustnrKndCdId가 STTUS_CD_ID와 비교되는 결함을 업무 확인 후 바로잡는다 | 6.2 | TC-DAT-006 | |
| REQ-DAT-007 | 대상자 산출 규칙(view USER_CNT, *UserList, 계획의 trsmTargetList)을 일치시키거나 차이를 업무 확인한다 | 6.2 | TC-DAT-007 | |
| REQ-WEB-001 | 설문 현황 목록·상세 API를 제공한다(상세는 대상자 수·제출 수·질문별 보기 응답 수·응답률 포함) | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 대상자 제출 현황 API를 제공하며 대상구분은 서버가 계획에서 판별한다 | 7.1, 7.2 | TC-WEB-002 | |
| REQ-WEB-003 | 보기별 응답자·답변 목록 API(10건 페이징)를 제공한다 | 7.1 | TC-WEB-003 | |
| REQ-WEB-004 | 제출 연장·제출 종료 API를 제공한다 | 7.1 | TC-WEB-004 | |
| REQ-WEB-005 | 미제출자 알림을 설문 전용 API로 제공하고 알림 종류 코드(CPW_312/CPW_314)를 확정한다 | 7.1, 10 | TC-WEB-005 | |
| REQ-WEB-006 | 목록의 등록 버튼(regist.do, JSP 없음)과 화면 미사용 상속 URL을 TO-BE에 두지 않는다 | 7.1 | TC-WEB-006 | |
| REQ-SEC-001 | 응답자 식별 정보(USER_ID) 노출 범위를 설문 익명성 정책에 맞춘다 | 8.2 | TC-SEC-001 | |
| REQ-SEC-002 | 알림 대상이 해당 계획 대상자인지, 제출 연장 일자가 유효한지 서버에서 검증한다 | 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | 설문 현황 권한과 알림 API 권한을 일치시킨다(Oath URL 의존 제거) | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | @SessionAttributes 세션 VO 보관을 제거한다 | 8.1 | TC-SEC-004 | |
| REQ-INT-001 | 알림 발송을 TrsmUtil Thread 대신 비동기 알림 서비스로 바꾼다 | 10 | TC-INT-001 | |
| REQ-LOG-001 | 제출 연장·종료 시 변경자·변경일시를 기록한다(업무 결정 시) | 8.1, 11 | TC-LOG-001 | |
| REQ-NF-001 | 현황 상세 응답 시간이 AS-IS 이하이다 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 알림 전송이 서약 현황 URL에 의존 → Oath 전환 일정·API 변경 시 설문 알림 장애 | 중 | 중 | 설문 전용 API 분리 | |
| RSK-002 | 상관 서브쿼리 다수로 전사 대상 계획 상세 조회 지연 | 중 | 중 | 실행계획 점검, 집계 쿼리 재작성 | |
| RSK-003 | 대상자 산출 규칙 불일치로 현황 숫자와 알림 대상이 다름 | 중 | 중 | 규칙 통합·업무 확인 | |
| RSK-004 | EgovMap→DTO 전환 시 키 이름 변화로 React 화면 불일치 | 중 | 중 | 응답 스키마 고정 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 설문 알림 종류 코드: 화면이 쓰는 CPW_312(Oath) vs 설문 Controller의 CPW_314 중 올바른 값 | 7.1, 10 | 업무 담당 | | 미결 | |
| 2 | TB_COBZ_QUSTNR_PRSTN_USER.SUBMIT_AT 값 정의(Y/S 의미) | 1.4 | 업무 담당 | | 미결 | |
| 3 | 설문 응답자 식별 노출 허용 여부 | 8.2 | 준법감시 담당 | | 미결 | |
| 4 | 목록 등록 버튼(regist.do) 제거 확인 | 7.1 | 업무 담당 | | 미결 | |
| 5 | update.do 시 comFile 실행이 첨부 데이터에 영향을 주는지 | 5.2 | 개발팀 | | 미결 | |
| 6 | `/cobz/qustnrsttus/*`, `/cobz/oathsttus/ajaxTrsmSend.do` DB 권한 등록 내용 | 8.1 | 운영팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표
템플릿 부록 A와 동일. 이 프로그램 해당: GenericController/GenericServiceImpl → @RestController/@Service, PageBounds → Pageable, EgovMap → DTO, TrsmUtil Thread → @Async, srchPage 분기 update → 동작별 API.

## 부록 B. 소스 분석 체크리스트 (이 프로그램 수행 결과)

- [x] extends GenericController 1, GenericServiceImpl 1, GenericMapper 1
- [x] EgovMessageSource(부모), EgovUserDetailsHelper(CommonVO 경유), EgovIdGnrService 직접 사용 없음
- [x] `${` 0건
- [x] Oracle 문법: LISTAGG 4, TO_CHAR 다수, FROM DUAL 1, ROUND 1, TO_NUMBER 2, ROWNUM 직접 사용 0(paginator가 생성)
- [x] 결재 연동: 직접 없음(공통 update 경유 호출만, 실질 처리 없음)
- [x] javax.servlet/javax.annotation → jakarta

## 부록 C. 전환 작업 단계 (참고)
템플릿 부록 C와 동일.
