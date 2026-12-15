# QustnrPlan 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 89 | CPW_070602 | 준법활동 관리(관리부서) > 설문 관리 > 설문 계획 | /cobz/qustnrplan/list.do | 첨부파일, 결재 | 진입: QustnrPlanController / QustnrPlanService └ QustnrPlanServiceImpl / QustnrPlanMapper, QustnrPlanQestnMapper, QustnrPlanAllUserMapper, QustnrPlanDeptMapper, QustnrPlanUserMapper, QustnrPlanClsfMapper, QustnrPlanJobChrgMapper, QustnrExtyMapper + QustnrPlanQestnService, QustnrPlanAllUserService, QustnrPlanDeptService, QustnrPlanUserService (각 └ Impl / Mapper). 호출: QustnrQestnController(질문 선택 팝업·미리보기), QustnrExtyMapper |

> 소스상 추가 사실: QustnrPlanServiceImpl은 QustnrPlanClsfService·QustnrPlanJobChrgService(각 Impl/Mapper)도 주입해 사용한다(`{Q}/QustnrPlanServiceImpl.java:L40-48`). 매핑서에는 없으나 이 문서 범위에 포함한다.

---

## 0. 템플릿 사용 안내

### 표기 규칙

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV, LIB, CFG, EGV, DAT, WEB, SEC, BAT, INT, LOG, BLD, NF) |
| 출처 약어 | `{JAVA}` = blueit/cpms/src/main/java/com/tyli/cpms, `{Q}` = {JAVA}/cobz/qustnr, `{GEN}` = {JAVA}/cosy/generic, `{SAN}` = {JAVA}/cosy/sanctn, `{XML}` = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/qustnr, `{RES}` = blueit/cpms/src/main/resources, `{JSP}` = blueit/cpms/WebContent/WEB-INF/jsp |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상·중·하 (템플릿 정의 동일) |
| 확인 필요 | 소스만으로 확정할 수 없는 사항 (DB 설정값 등) |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 준법활동 관리(관리부서) > 설문 관리 > 설문 계획 (CPW_070602) / 프로그램: QustnrPlan (QustnrPlan* 및 하위 Service/Mapper) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*), Spring 3.2 XML, Java 1.8 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 LTS (작성 시점 버전 확인 필요) |
| 프론트엔드 연계 | JSP 3개(QustnrPlanList/Regist/View) + 공통 include(결재선, 첨부파일)는 React로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | QustnrPlanController, QustnrPlanService/Impl, QustnrPlanMapper, QustnrPlanQestn/AllUser/Dept/User/Clsf/JobChrg 의 Service·Impl·Mapper(.java/.xml), QustnrPlanVO, QustnrExtyMapper.unityList 호출부 |
| 제외 범위 | 공통 결재(SanctnService·SanctnController), 공통 첨부파일, 알림(TrsmUtil), 질문 관리(QustnrQestn — 별도 문서) |
| 전환 원칙 | 업무 로직 유지, 결재 콜백·첨부 연동 방식은 공통 결재/파일 모듈 전환 방침을 따름 |
| 전제 조건 | DB 스키마 변경 없음. 결재 종류 CPW_00316의 TB_COSY_SANCTN_KND 설정 유지 |
| 제약 사항 | 결재 완료 콜백이 Bean 이름·메서드 이름 문자열(DB 저장값)로 리플렉션 호출됨 → TO-BE 클래스/메서드 이름 변경 시 DB 데이터 동시 변경 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 설문 계획(PLAN) | 설문 제목·기간·대상구분·질문을 정의한 계획 (TB_COBZ_QUSTNR_PLAN, ID 접두사 `PLI_`) |
| 대상구분(TARGET_SE) | COM_908_001 전사, 002 대상부서, 003 대상자, 004 직급, 005 업무담당자 |
| 업무상태(STTUS_CD_ID) | COM_024_00x (001~006). VO 주석상 003=진행, 005=제출중, 006=완료 (`{Q}/QustnrPlanVO.java:L119-128`) |
| 결재상태 | COM_011_001 임시, 003 진행(상신), 005 완료 등 (`{SAN}/SanctnServiceImpl.java:L117-121,L166`) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 LTS | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet (`{Q}/QustnrPlanServiceImpl.java:L6`) | jakarta.servlet | 변경 | 서비스 계층이 HttpServletRequest에 의존 |
| 퍼시스턴스 | MyBatis + eGov MapperConfigurer | MyBatis 3.5+ starter | 변경 | |
| 뷰 | JSP + Tiles3 + c:import include | REST + React | 제거 | |
| 비동기 | TrsmUtil extends Thread (직접 스레드 생성) | @Async/이벤트 + TaskExecutor | 대체 | `{JAVA}/cosy/util/TrsmUtil.java:L43` |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성
공통 기준선과 동일.

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cobz.qustnr (QustnrPlan*) | 설문 계획 | 21 (Controller 1, Service 7, Impl 7, Mapper 7) + VO 1 | Clsf/JobChrg 포함 |
| com.tyli.cpms.cosy.sanctn | 공통 결재 | - | GenericServiceImpl이 sanctnService 주입 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 22 | QustnrPlanServiceImpl 288줄, QustnrPlanVO 527줄 |
| Controller 수 / URL 수 | 1 / 실사용 8 (상속 매핑 22) | 7.1 |
| SQL Mapper XML 파일 / SQL 문 수 | 7 / 31 (Plan 7, PlanQestn 6, AllUser 4, Dept 4, User 4, Clsf 3, JobChrg 3) + 호출 QustnrExtyMapper.unityList 1 | |
| JSP 수 | 3 | {JSP}/cobz/qustnr/QustnrPlan*.jsp |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (직접 사용)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException, EgovAbstractServiceImpl | 자체 예외 | - | 대체 | `{Q}/QustnrPlanServiceImpl.java:L14-15` |
| 2 | egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | - | 대체 | `{Q}/QustnrPlanServiceImpl.java:L16`, 각 Mapper.java |
| 3 | egovframework.rte.fdl.idgnr | 미확인 | 결재ID(sanctnIdGnrService)·첨부ID(unityIdGnrService) 채번(공통 경유) | 자체 채번 | - | 대체 | `{RES}/spring/context-idgen.xml:L8,L22` |
| 4 | com.paginator / miemiedev paginator | 미확인(jar 미보유) | PageBounds | 페이징 DTO | - | 대체 | 공통 기준선 |

### 3.2 지원 종료·보안 취약 라이브러리
공통 기준선 참조.

### 3.3 사내·외부 비공개 라이브러리
해당 없음 (QustnrPlan* import 검색 결과 비공개 jar 직접 사용 없음).

## 4. 설정 분석

### 4.1 web.xml 분석
공통 기준선 참조.

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `*Impl.*` | QustnrPlanServiceImpl 및 하위 Impl 전체 | @Transactional(rollbackFor=Exception.class) | 변경 | `{RES}/spring/context-transaction.xml:L26,L37` |
| context-idgen.xml | sanctnIdGnrService(TB_COCM_IDGEN, SANCTN_ID, prefix SI_), unityIdGnrService(UNITY_ID, UI_) | 결재ID·첨부ID | 자체 채번 서비스 | 대체 | `{RES}/spring/context-idgen.xml:L8-30` |
| context-properties.xml | sanctnLogicAt = ${Globals.SanctnLogicAt} | 결재 진행/완료 문서의 저장·삭제 차단 여부 | application.yml | 변경 | `{RES}/spring/context-properties.xml:L25`, `{SAN}/SanctnServiceImpl.java:L114` |
| dispatcher-servlet.xml | jsonView, Tiles, Interceptor | 뷰·인증 | WebMvcConfigurer/@RestController | 변경 | 공통 기준선 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| globals.properties | Globals.SanctnLogicAt | 확인 필요 | 결재 상태 검사 on/off | app.sanctn.logic-enabled | |
| globals.properties | Globals.FileImgExtsn | jpg, jpeg, gif, png, bmp | 미리보기 이미지 판정(VO 초기값) | app.file.img-extsn | `{RES}/egovProps/globals.properties:L141` |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<QustnrPlanVO, QustnrPlanService> | 상속 | `{Q}/QustnrPlanController.java:L19` | list/view/regist/modify/insert/update/delete 등 URL 자동 생성, addViewReference 오버라이드(L35-50) | 상속 제거, 명시적 REST | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | QustnrPlanServiceImpl(L20) 외 하위 6개 Impl (`{Q}/QustnrPlanQestnServiceImpl.java:L8`, `QustnrPlanAllUserServiceImpl.java:L14`, `QustnrPlanDeptServiceImpl.java:L14`, `QustnrPlanUserServiceImpl.java:L14`, `QustnrPlanClsfServiceImpl.java:L14`, `QustnrPlanJobChrgServiceImpl.java:L14`) | 공통 CRUD + 상속된 fileService·sanctnService 필드 사용 | 일반 @Service, 파일·결재 서비스 명시 주입 | 중 |
| GenericServiceImpl.update/delete (super 호출) | 상속 로직 재사용 | `{Q}/QustnrPlanServiceImpl.java:L166,L172` | 첨부(comFile)·결재ID(getSanctnId)·결재저장(comSanctn) 공통 처리 | 공통 처리 순서를 서비스에 명시적으로 풀어씀 | 중 |
| sanctnAfterCall(EgovMap) 오버라이드 | 상속(리플렉션 콜백) | `{Q}/QustnrPlanServiceImpl.java:L57-117`, `{GEN}/GenericServiceImpl.java:L154`, `{GEN}/GenericService.java:L44` | 결재 처리 후 업무 상태 변경·알림 | 결재 완료 이벤트(ApplicationEvent) 또는 전략 인터페이스(SanctnCallback) 빈 등록 | 상 |
| egov @Mapper | 애노테이션 | 7개 Mapper.java (예: `{Q}/QustnrPlanMapper.java:L8`, `QustnrPlanQestnMapper.java:L11`) | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | resultType·필드·콜백 인자 | `{XML}` 각 list/trsmTargetList, `{Q}/QustnrPlanServiceImpl.java:L58,L203` | 조회 결과, 결재 콜백 파라미터 | DTO / 타입 있는 이벤트 객체 | 중 |
| BaseException / EgovBizException | throws·catch | `{Q}/QustnrPlanServiceImpl.java:L110-116` 등 | 업무 예외 | 자체 예외 | 하 |
| EgovMessageSource | 부모 주입 | `{GEN}/GenericController.java:L44` (저장/삭제 결과 메시지) | 메시지 | MessageSource | 하 |
| EgovIdGnrService | 공통 경유 | `{SAN}/SanctnServiceImpl.java:L33-34,L89`, `{JAVA}/cocm/file/FileServiceImpl.java:L81` | 결재ID·첨부ID 채번 | 자체 채번 | 중 |
| EgovUserDetailsHelper | 공통 경유 | `{JAVA}/cosy/util/CommonUtil.java:L37-44` (CommonVO.suserId 초기화) | 세션 사용자 | SecurityContextHolder | 중 |
| ComDefaultBeanValidator | 부모 | `{GEN}/GenericController.java:L313,L348` | insert/update 검증 | Bean Validation | 중 |
| @SessionAttributes(types=QustnrPlanVO.class) | 애노테이션 | `{Q}/QustnrPlanController.java:L18` | 세션 VO | 제거 | 중 |

### 5.2 eGov 공통컴포넌트(사내 공통) 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 전자결재 | com.tyli.cpms.cosy.sanctn.SanctnService (getSanctnId, comSanctn, sanctnSave, sanctnProcsAfter, deleteSanctnAll) | Y(사내) | 설문 계획 결재상신(결재종류 CPW_00316) | 공통 결재 모듈 전환 방침 따름 (상세 5.4) | `{SAN}/SanctnServiceImpl.java:L73-206,L292-302,L667-708` |
| 결재선 UI include | /sanctn/incSanctnLine.do (등록), /sanctn/incSanctn.do (상세) | Y | Regist/View 화면 | React 공통 결재선 컴포넌트 + 결재 API | `{JSP}/cobz/qustnr/QustnrPlanRegist.jsp:L14-18`, `QustnrPlanView.jsp:L8-10`, `{SAN}/SanctnController.java:L65,L92` |
| 첨부파일 | FileService.comFile / fileInfoCopy / deleteFileList, /file/fileUpload.do, /file/fileList.do | Y | 계획 첨부(UNITY_ID), 질문 보기 이미지 복사 | 공통 파일 API | `{Q}/QustnrPlanServiceImpl.java:L124,L207,L277`, `QustnrPlanRegist.jsp:L77`, `QustnrPlanView.jsp:L64` |
| 알림 | com.tyli.cpms.cosy.util.TrsmUtil (Thread) | Y | 결재 완료 시 대상자에게 알림 CPW_313 | 알림 서비스 + 비동기 실행기 | `{Q}/QustnrPlanServiceImpl.java:L104-108` |
| 부서/사용자 찾기 팝업 | goFindDeptPopup / goFindUserPopup (Common.jsp 공통 함수) | Y | 대상부서·대상자 선택 | 공통 조직 조회 API | `QustnrPlanRegist.jsp:L138,L169` |
| 공통코드·직급·업무담당코드 | ct:comm 태그(CommonMapper.clsfList, JobChrgMapper.chrgCodeList) | - | 직급·업무담당자 선택 | 공통 코드 API | `QustnrPlanRegist.jsp:L58,L66` |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (공통) | 공통 기준선 |
| 결재 콜백 방식 | 리플렉션 유지 / 이벤트 / 인터페이스 | 미결 (공통 결재 문서와 함께 결정) | TB_COSY_SANCTN_KND.STTUS_CLASS_NM·STTUS_METHOD_NM 문자열 의존 |

### 5.4 결재(전자결재) 연동 상세

| 단계 | AS-IS 동작 | 사용 클래스/테이블 | 출처 |
|---|---|---|---|
| 1. 화면 include | 등록 화면이 `/sanctn/incSanctnLine.do`를 psanctnKndId=CPW_00316, psanctnId=sanctnId, psanctnSjNm=planSj로 include → hidden(sanctnKndId, sanctnSjNm, sanctnSttusNm=기본 sanctnSttusCdId, sanctnCnncNm=기본 cnncParam, sanctnVriablNm=기본 sanctnId) 생성 | IncSanctnLine.jsp, ParamSanctnVO | `QustnrPlanRegist.jsp:L14-18`, `{JSP}/cosy/sanctn/IncSanctnLine.jsp:L7-12`, `{SAN}/ParamSanctnVO.java:L17,L29,L32` |
| 2. 저장/상신 구분 | 저장 버튼 fn_save('COM_024_001'), 결재상신 버튼 fn_save('COM_024_003') → hidden sttusCdId 세팅 | QustnrPlanVO.getSanctnSttusCdId(): sttusCdId=COM_024_003이면 true(상신) | `QustnrPlanRegist.jsp:L193-194,L258-292`, `{Q}/QustnrPlanVO.java:L135-137` |
| 3. 결재ID 채번 | sanctnService.getSanctnId: VO.sanctnId가 비어 있으면 sanctnIdGnrService(TB_COCM_IDGEN SANCTN_ID, SI_) 채번 후 리플렉션 set | SanctnServiceImpl, TB_COCM_IDGEN | `{Q}/QustnrPlanServiceImpl.java:L125`, `{SAN}/SanctnServiceImpl.java:L73-101` |
| 4. 업무 저장 | TB_COBZ_QUSTNR_PLAN.SANCTN_ID에 결재ID 저장 | QustnrPlanMapper.insert | `{XML}/QustnrPlanMapper.xml:L108,L113` |
| 5. 결재 저장 | comSanctn(S): sanctnLogicAt≠N이면 기존 결재 상태가 진행(COM_011_003)/완료(COM_011_005)일 때 저장 차단. 제목=getPlanSj, 연결파라미터=getCnncParam()="planId=…", 상신여부=getSanctnSttusCdId → sanctnSave: TB_COSY_SANCTN 저장, 결재자/공람자/의견(TB_COSY_SANCTN_USER, _DSPLAY, _OPN) 삭제 후 재입력. 결재자 1명이면 즉시 완료(COM_011_005)·문서번호 부여 후 sanctnProcsAfter 호출 | SanctnServiceImpl.comSanctn/sanctnSave | `{Q}/QustnrPlanServiceImpl.java:L143`, `{SAN}/SanctnServiceImpl.java:L104-206,L298-302`, `{Q}/QustnrPlanVO.java:L129-133` |
| 6. 결재 처리 후 콜백 | sanctnProcsAfter: TB_COSY_SANCTN_KND의 STTUS_CLASS_NM(빈 이름)·STTUS_METHOD_NM을 읽어 `context.getBean(..)` + `getDeclaredMethod(.., EgovMap.class)` 리플렉션 호출. EgovMap에 sanctnId, sanctnDocNo, sanctnSttusCdId, sanctnOpnCn, planId(연결파라미터) 전달. CPW_00316의 설정값이 qustnrPlanServiceImpl.sanctnAfterCall 인지는 DB 확인 필요 | SanctnServiceImpl.sanctnProcsAfter, TB_COSY_SANCTN_KND | `{SAN}/SanctnServiceImpl.java:L667-708`, `{RES}/sqlmap/mappers/oracle/cosy/sanctn/SanctnKndMapper.xml:L29-30` |
| 7. 업무 상태 반영 | sanctnAfterCall: 결재상태 COM_011_001~005 → 업무상태 COM_024_001~005로 매핑해 TB_COBZ_QUSTNR_PLAN.STTUS_CD_ID 갱신. 완료(COM_011_005)면 대상구분별 trsmTargetArr로 수신자 산출 후 TrsmUtil 알림(CPW_313) 비동기 발송. 전사(COM_908_001)는 주석 처리되어 알림 없음 | QustnrPlanMapper.updateSttus/selectTargetSe, 하위 *Service.trsmTargetArr | `{Q}/QustnrPlanServiceImpl.java:L57-117`, `{XML}/QustnrPlanMapper.xml:L139-150` |
| 8. 삭제 | GenericServiceImpl.delete → comFile(D) → comSanctn(D)=deleteSanctnAll(결재자·공람·의견·결재 삭제) → mapper.delete → deletePlanCom | SanctnServiceImpl.deleteSanctnAll | `{Q}/QustnrPlanServiceImpl.java:L171-175`, `{GEN}/GenericServiceImpl.java:L142-146`, `{SAN}/SanctnServiceImpl.java:L292-295` |
| 9. 상세 화면 | `/sanctn/incSanctn.do`(psanctnId) include로 결재 진행 표시. 수정/삭제 버튼은 calBtn(상태 003/005/006이면 숨김) | QustnrPlanVO.getCalBtn | `QustnrPlanView.jsp:L8-10,L162-165`, `{Q}/QustnrPlanVO.java:L120-128` |

## 6. 데이터 접근 계층

### 6.1 DataSource
공통 기준선 참조.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| QustnrPlanMapper.xml | MyBatis | QustnrPlanMapper | 7 | NVL, SYSDATE, TO_CHAR(TO_DATE), LISTAGG … WITHIN GROUP, MAX+1 채번, `\|\|` | 유지(Oracle) | 중 | `{XML}/QustnrPlanMapper.xml` |
| QustnrPlanQestnMapper.xml | MyBatis | QustnrPlanQestnMapper | 6 | PL/SQL 익명 블록(BEGIN…END), INSERT…SELECT, TO_NUMBER, `\|\|`, `DELETE 테이블`(FROM 생략) | deleteAll을 SQL 2건으로 분리 | 중 | `{XML}/QustnrPlanQestnMapper.xml` |
| QustnrPlanAllUserMapper.xml | MyBatis | QustnrPlanAllUserMapper | 4 | `DELETE 테이블`, CDATA 비교 | 유지(미사용 정리) | 하 | `{XML}/QustnrPlanAllUserMapper.xml` |
| QustnrPlanDeptMapper.xml | MyBatis | QustnrPlanDeptMapper | 4 | `DELETE 테이블` | 유지 | 하 | `{XML}/QustnrPlanDeptMapper.xml` |
| QustnrPlanUserMapper.xml | MyBatis | QustnrPlanUserMapper | 4 | `DELETE 테이블` | 유지 | 하 | `{XML}/QustnrPlanUserMapper.xml` |
| QustnrPlanClsfMapper.xml | MyBatis | QustnrPlanClsfMapper | 3 | - | 유지 | 하 | `{XML}/QustnrPlanClsfMapper.xml` |
| QustnrPlanJobChrgMapper.xml | MyBatis | QustnrPlanJobChrgMapper | 3 | - | 유지 | 하 | `{XML}/QustnrPlanJobChrgMapper.xml` |
| QustnrExtyMapper.xml (호출) | MyBatis | QustnrExtyMapper | 1 (unityList) | TO_NUMBER | QustnrQestn 문서와 공유 | 하 | `{XML}/QustnrExtyMapper.xml:L35-44` |

#### SQL id별 상세

| Mapper | SQL id | 유형 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 / 특이사항 | 출처 |
|---|---|---|---|---|---|---|
| QustnrPlan | list | select | TB_COBZ_QUSTNR_PLAN, TB_COSY_CODE×3 | Generic list | TO_CHAR(TO_DATE(..,'YYYYMMDD')), REPLACE, `UPPER LIKE '%'\|\|..\|\|'%'`. **결함**: srchQustnrKndCdId 조건이 STTUS_CD_ID와 비교(L29) | `{XML}/QustnrPlanMapper.xml:L5-45` |
| QustnrPlan | view | select(VO) | PLAN, PLAN_JOB_CHRG, JOBCHRG_CODE, PLAN_CLSF, PSN_CLSF, CODE | Generic view/modify | LISTAGG … WITHIN GROUP ×4, `\|\|` | `{XML}/QustnrPlanMapper.xml:L47-98` |
| QustnrPlan | insert | insert+selectKey | TB_COBZ_QUSTNR_PLAN | ServiceImpl.insert | `'PLI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(PLAN_ID,5))),0)+1)`, SYSDATE — 동시성 위험 | `{XML}/QustnrPlanMapper.xml:L100-116` |
| QustnrPlan | update | update | TB_COBZ_QUSTNR_PLAN | super.update | SYSDATE, REPLACE. SANCTN_ID는 갱신 안 함 | `{XML}/QustnrPlanMapper.xml:L118-131` |
| QustnrPlan | delete | delete | TB_COBZ_QUSTNR_PLAN | super.delete | - | `{XML}/QustnrPlanMapper.xml:L133-136` |
| QustnrPlan | updateSttus | update | TB_COBZ_QUSTNR_PLAN | sanctnAfterCall | - | `{XML}/QustnrPlanMapper.xml:L139-143` |
| QustnrPlan | selectTargetSe | select(String) | TB_COBZ_QUSTNR_PLAN | sanctnAfterCall | - | `{XML}/QustnrPlanMapper.xml:L146-150` |
| QustnrPlanQestn | list | select | PLAN_QESTN, CODE×2 | addViewReference(qlist) | TO_NUMBER | `{XML}/QustnrPlanQestnMapper.xml:L5-22` |
| QustnrPlanQestn | listQestn | select | PLAN_EXTY, CODE | deletePlanCom(첨부 삭제 대상) | TO_NUMBER, unityNullAt 분기 | `{XML}/QustnrPlanQestnMapper.xml:L25-49` |
| QustnrPlanQestn | insert | INSERT…SELECT | PLAN_QESTN ← QUSTNR_QESTN | insertPlanQestn 루프 | 질문 마스터 스냅샷 복사 | `{XML}/QustnrPlanQestnMapper.xml:L51-57` |
| QustnrPlanQestn | insertExty | INSERT…SELECT | PLAN_EXTY ← QUSTNR_EXTY | insertPlanQestn | UNITY_ID에 `'_'\|\|planId` 접미 / foreach IN / `WHERE 1=2` | `{XML}/QustnrPlanQestnMapper.xml:L60-76` |
| QustnrPlanQestn | updateUnityId | update | PLAN_EXTY | **호출 없음** (Mapper.java에 메서드 없음) | 미사용 SQL | `{XML}/QustnrPlanQestnMapper.xml:L78-84` |
| QustnrPlanQestn | deleteAll | delete(PL/SQL 블록) | PLAN_QESTN, PLAN_EXTY | deletePlanCom | `BEGIN DELETE …; DELETE …; END;` Oracle 전용 | `{XML}/QustnrPlanQestnMapper.xml:L86-94` |
| QustnrPlanAllUser | list | select | PLAN_USER, PSN_USER_HIST, PSN_DEPT_HIST | **호출 없음** | GROUP BY … HAVING PLAN_ID | `{XML}/QustnrPlanAllUserMapper.xml:L5-23` |
| QustnrPlanAllUser | insert | INSERT…SELECT | PLAN_USER ← PSN_USER_HIST(재직 전원) | **호출 없음**(insertPlanAllUser 주석) | `{Q}/QustnrPlanServiceImpl.java:L216-220` | `{XML}/QustnrPlanAllUserMapper.xml:L25-33` |
| QustnrPlanAllUser | deleteAll | delete | PLAN_USER | **호출 없음**(주석, L282) | `DELETE 테이블` | `{XML}/QustnrPlanAllUserMapper.xml:L35-38` |
| QustnrPlanAllUser | trsmTargetList | select | PLAN, PSN_USER_HIST, PRSTN_USER | **호출 없음**(L88 주석) | CDATA 기간 비교 | `{XML}/QustnrPlanAllUserMapper.xml:L41-58` |
| QustnrPlanDept | list | select | PLAN_DEPT, PSN_DEPT_HIST | addViewReference(dlist) | GROUP BY | `{XML}/QustnrPlanDeptMapper.xml:L5-18` |
| QustnrPlanDept | insert | insert | PLAN_DEPT | insertPlanDept 루프 | - | `{XML}/QustnrPlanDeptMapper.xml:L20-26` |
| QustnrPlanDept | deleteAll | delete | PLAN_DEPT | deletePlanCom | `DELETE 테이블` | `{XML}/QustnrPlanDeptMapper.xml:L28-31` |
| QustnrPlanDept | trsmTargetList | select | PLAN_DEPT, PSN_USER_HIST, PLAN, PRSTN_USER | sanctnAfterCall | CDATA 기간 비교 | `{XML}/QustnrPlanDeptMapper.xml:L34-50` |
| QustnrPlanUser | list | select | PLAN_USER, PSN_USER_HIST, PSN_DEPT_HIST | addViewReference(ulist) | GROUP BY … HAVING | `{XML}/QustnrPlanUserMapper.xml:L5-23` |
| QustnrPlanUser | insert | insert | PLAN_USER | insertPlanUser 루프 | - | `{XML}/QustnrPlanUserMapper.xml:L25-31` |
| QustnrPlanUser | deleteAll | delete | PLAN_USER | deletePlanCom | `DELETE 테이블` | `{XML}/QustnrPlanUserMapper.xml:L33-36` |
| QustnrPlanUser | trsmTargetList | select | PLAN_USER, PRSTN_USER | sanctnAfterCall | - | `{XML}/QustnrPlanUserMapper.xml:L39-47` |
| QustnrPlanClsf | insert / deleteAll / trsmTargetList | insert/delete/select | PLAN_CLSF, PSN_USER | insertPlanClsf / deletePlanCom / sanctnAfterCall | - (list SQL 없음: Generic list 호출 시 오류) | `{XML}/QustnrPlanClsfMapper.xml:L5-27` |
| QustnrPlanJobChrg | insert / deleteAll / trsmTargetList | insert/delete/select | PLAN_JOB_CHRG, JOBCHRG, JOBCHRG_USER, PSN_USER | insertPlanJobChrg / deletePlanCom / sanctnAfterCall | - (list SQL 없음) | `{XML}/QustnrPlanJobChrgMapper.xml:L4-32` |
| QustnrExty | unityList | select | QUSTNR_EXTY | insertPlanQestn(보기 첨부 복사 대상) | TO_NUMBER | `{XML}/QustnrExtyMapper.xml:L35-44`, `{Q}/QustnrPlanServiceImpl.java:L200` |

#### `${}` 사용 위치 (SQL Injection 위험)

| 파일 | 위치 | 내용 | 조치 |
|---|---|---|---|
| QustnrPlan*.xml 7개 | 없음 | `${` 0건 (`{XML}/*.xml` 전수 grep) | - |
| (간접) paginator 정렬 | `{GEN}/GenericController.java:L798,L805` | sortString → ORDER BY 생성 (라이브러리 처리 확인 필요) | 정렬 컬럼 화이트리스트 |

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut `com.tyli.cpms..*Impl.*(..)` + GenericServiceImpl @Transactional | QustnrPlanServiceImpl 및 하위 Impl | @Transactional(rollbackFor=Exception.class) | `{RES}/spring/context-transaction.xml:L26,L37`, `{GEN}/GenericServiceImpl.java:L26` |
| 등록(insert) 묶음 | comFile(첨부 저장) → getSanctnId(채번) → QustnrPlanMapper.insert → insertPlanQestn(PlanQestnMapper.insert×N, insertExty, QustnrExtyMapper.unityList, fileService.fileInfoCopy×M) → 대상구분별 Dept/User/Clsf/JobChrg Mapper.insert×N → sanctnService.comSanctn(TB_COSY_SANCTN·_USER·_DSPLAY·_OPN, 1인 결재 시 sanctnProcsAfter→sanctnAfterCall까지) | 한 트랜잭션(최대 8개 Mapper + 결재·파일 서비스) | 동일 경계 유지. 결재 저장 실패 시 계획 전체 롤백 확인 | `{Q}/QustnrPlanServiceImpl.java:L120-145` |
| 수정(update) 묶음 | deletePlanCom(첨부 삭제, PlanQestn.deleteAll, Dept/User/Clsf/JobChrg.deleteAll) → insertPlanQestn → 대상 재입력 → super.update(comFile, getSanctnId, mapper.update, comSanctn) | 한 트랜잭션 | 결재 상태 검사(comSanctn)가 **마지막**에 실행되어 진행/완료 문서도 자식 테이블 삭제·재입력 후 예외로 롤백됨 → TO-BE에서는 상태 검사를 맨 앞으로 이동 | `{Q}/QustnrPlanServiceImpl.java:L148-168`, `{SAN}/SanctnServiceImpl.java:L114-122` |
| 삭제(delete) 묶음 | super.delete(comFile D, deleteSanctnAll, mapper.delete) → deletePlanCom | 한 트랜잭션 | 동일 | `{Q}/QustnrPlanServiceImpl.java:L171-175` |
| 결재 콜백 | sanctnAfterCall은 결재 처리 트랜잭션(SanctnServiceImpl) 안에서 리플렉션 호출. 실패 시 BaseException → 결재 처리 전체 롤백 | 결재 트랜잭션 | 이벤트 방식 전환 시 동일 트랜잭션(@TransactionalEventListener BEFORE_COMMIT) 여부 결정 | `{Q}/QustnrPlanServiceImpl.java:L110-116` |
| 트랜잭션 밖 처리 | TrsmUtil.start(): 새 Thread에서 알림 발송 → 커밋 전 실행·롤백과 무관 | 알림 | AFTER_COMMIT 이벤트 + @Async | `{Q}/QustnrPlanServiceImpl.java:L105-107`, `{JAVA}/cosy/util/TrsmUtil.java:L43,L68` |
| 파일 처리 | fileInfoCopy(물리 파일 복사 여부 확인 필요), deleteFileList(enfrcDelAt=true) 는 DB 롤백과 무관 | 첨부 | 보상 처리 또는 커밋 후 처리 | `{Q}/QustnrPlanServiceImpl.java:L207,L277`, `{JAVA}/cocm/file/FileServiceImpl.java:L206-216` |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 계획ID (PLI_n) | selectKey MAX+1 | TB_COBZ_QUSTNR_PLAN | 시퀀스/채번 테이블, 형식 유지 (`{XML}/QustnrPlanMapper.xml:L101-104`) |
| 결재ID (SI_…) | sanctnIdGnrService (EgovTableIdGnrServiceImpl) | TB_COCM_IDGEN (SANCTN_ID) | 공통 결재 채번 대체 (`{RES}/spring/context-idgen.xml:L22-30`) |
| 계획 첨부ID (UI_…, 암호화) | unityIdGnrService + EgovFileScrty.getEncryptFile | TB_COCM_IDGEN (UNITY_ID) | 공통 파일 채번 대체 |
| 계획 보기 첨부ID | 원본 UNITY_ID + `_` + PLAN_ID (SQL·서비스 양쪽에서 동일 규칙) | TB_COBZ_QUSTNR_PLAN_EXTY, TB_COCM_FILE | 규칙 유지 (`{XML}/QustnrPlanQestnMapper.xml:L63`, `{Q}/QustnrPlanServiceImpl.java:L206-207`) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

Controller 매핑: `@RequestMapping("/cobz/qustnrplan/*")` (`{Q}/QustnrPlanController.java:L17`). 추가 @RequestMapping 메서드 없음. 오버라이드: addViewReference(L35-50, qlist + dlist/ulist).

#### (1) 화면에서 실제 호출하는 URL

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| QustnrPlanController(상속) | /cobz/qustnrplan/list.do | GET/POST | String(뷰) | QustnrPlanList.jsp (list, 페이징) | 메뉴 진입, Regist 목록 버튼 | GET /api/qustnr/plans?page&size&srchSttusCdId&srchQustnrKndCdId&srchBgnde&srchEndde&srchTy&srchWrd | 변경 | `{GEN}/GenericController.java:L143`, `QustnrPlanRegist.jsp:L192` |
| (상속) | /cobz/qustnrplan/search.do | GET/POST | String(뷰) | QustnrPlanList.jsp | 목록 검색, 상세 목록 버튼 | (위와 동일) | 변경 | `QustnrPlanList.jsp:L30`, `QustnrPlanView.jsp:L160` |
| (상속+addViewReference) | /cobz/qustnrplan/view.do | GET/POST | String(뷰) | QustnrPlanView.jsp (qustnrPlanVO, qlist, dlist/ulist) + include incSanctn, fileList | 목록 행 클릭 | GET /api/qustnr/plans/{planId} (계획+질문+대상+결재ID+첨부ID) | 변경 | `{GEN}/GenericController.java:L203`, `{Q}/QustnrPlanController.java:L35-50`, `QustnrPlanList.jsp:L94` |
| (상속) | /cobz/qustnrplan/regist.do | GET/POST | String(뷰) | QustnrPlanRegist.jsp + include incSanctnLine, fileUpload | 목록·상세 등록 버튼 | 제거(React 라우트) | 제거 | `QustnrPlanList.jsp:L37`, `QustnrPlanView.jsp:L161` |
| (상속+addViewReference) | /cobz/qustnrplan/modify.do | GET/POST | String(뷰) | QustnrPlanRegist.jsp | 상세 수정 버튼(calBtn=true일 때) | 제거(상세 API 재사용) | 제거 | `QustnrPlanView.jsp:L163` |
| (상속, Service 오버라이드) | /cobz/qustnrplan/insert.do | POST | ModelAndView(Redirect→view.do)+Flash | redirect | Regist 저장/결재상신(registFlag=insert) | POST /api/qustnr/plans (body: 계획, questions[{qestnId,qestnSn}], targets, attachUnityId, sanctn{kndId=CPW_00316, lines, submit:boolean}) | 변경 | `{GEN}/GenericController.java:L308`, `{Q}/QustnrPlanServiceImpl.java:L120`, `QustnrPlanRegist.jsp:L320` |
| (상속, Service 오버라이드) | /cobz/qustnrplan/update.do | POST | ModelAndView(Redirect) | redirect | Regist 저장/결재상신(registFlag=update) | PUT /api/qustnr/plans/{planId} | 변경 | `{GEN}/GenericController.java:L343`, `{Q}/QustnrPlanServiceImpl.java:L148`, `QustnrPlanRegist.jsp:L320` |
| (상속, Service 오버라이드) | /cobz/qustnrplan/delete.do | POST | ModelAndView(Redirect→list.do) | redirect | Regist·View 삭제 버튼 | DELETE /api/qustnr/plans/{planId} | 변경 | `{GEN}/GenericController.java:L407`, `{Q}/QustnrPlanServiceImpl.java:L171`, `QustnrPlanRegist.jsp:L195`, `QustnrPlanView.jsp:L164` |

#### (2) 이 화면이 호출하는 다른 프로그램 URL

| URL | 소유 프로그램 | 용도 | 출처 |
|---|---|---|---|
| /cobz/qustnrqestn/popup/list.do | QustnrQestnController | 질문 다중 선택 팝업 | `QustnrPlanRegist.jsp:L325-329` |
| /cobz/qustnrqestn/preview.do | QustnrQestnController | 질문 미리보기 (상세에서는 srchTy=view → PLAN_QESTN 기준) | `QustnrPlanRegist.jsp:L496`, `QustnrPlanView.jsp:L238` |
| /sanctn/incSanctnLine.do, /sanctn/incSanctn.do | SanctnController | 결재선 지정/결재 현황 include | `QustnrPlanRegist.jsp:L14`, `QustnrPlanView.jsp:L8` |
| /file/fileUpload.do, /file/fileList.do | FileController | 첨부 업로드/목록 include | `QustnrPlanRegist.jsp:L77`, `QustnrPlanView.jsp:L64` |
| /goPagination.do | 공통 | 페이징 include | `QustnrPlanList.jsp:L86` |

#### (3) 상속으로 매핑만 되고 화면에서 호출하지 않는 URL

| URL | 출처 | 비고 |
|---|---|---|
| listAll.do, searchAll.do, save.do, updateSttus.do, ajaxDuplChk.do, ajaxList.do, ajaxListAll.do, ajaxView.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxDelete.do, exceldown.do, exceldownJxls.do, exceldownJsp.do | `{GEN}/GenericController.java:L174-754` | {JSP} grep 결과 `/cobz/qustnrplan/` 호출 없음. 특히 **updateSttus.do / ajaxUpdateSttus.do** 는 결재 없이 STTUS_CD_ID를 임의 변경 가능(`{XML}/QustnrPlanMapper.xml:L139-143`), **save.do / ajaxSave.do** 는 질문·대상 저장이 빠진 GenericServiceImpl.save로 동작 → TO-BE 노출 금지 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cobz/qustnrplan/{동작}.do | /api/qustnr/plans REST |
| 요청 파라미터 | form + 배열(qestnIdArr, qestnSnArr, deptIdArr, deptBgndeArr, userIdArr, userBgndeArr, clsfIdArr, targetSeJobChrgCdIdArr) + 결재 hidden 필드(sanctnVriablNm 등 변수명을 요청으로 받음) | JSON DTO. 결재 메타(변수명·getter 이름)를 요청으로 받는 방식 폐지 |
| 응답 형식 | Tiles JSP, Redirect + Flash | { code, message, data } |
| 저장/상신 구분 | sttusCdId hidden(COM_024_001/003) | 명시 필드(submit: true/false) 또는 별도 상신 API |
| 페이징 | PageBounds(기본 20) | page, size, total |

### 7.3 Interceptor·Filter·ArgumentResolver
공통 기준선 참조. `@InitBinder` 빈 DISALLOWED_FIELDS (`{Q}/QustnrPlanController.java:L52-57`).

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| Controller에서 예외 catch 후 Flash 메시지(결재 상태 오류 메시지 sanctn.msg.sttus.progrs/compt 포함) | `{GEN}/GenericController.java:L324-331`, `{SAN}/SanctnServiceImpl.java:L117-121` | 업무 예외 코드(결재 진행중/완료) → 409 등 HTTP 상태 |
| sanctnAfterCall 예외 → BaseException 재던짐 | `{Q}/QustnrPlanServiceImpl.java:L110-116` | 결재 처리 롤백 정책 유지 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 계획 첨부 업로드 | /file/fileUpload.do include(pfileUnityId=unityId) → 저장 시 fileService.comFile(request, entity, "S")가 fileVriablNm(기본 unityId)로 UNITY_ID 채번·저장 | 공통 설정(확인 필요) | 공통 파일 API 선업로드 후 unityId 전달 (`QustnrPlanRegist.jsp:L77`, `{Q}/QustnrPlanServiceImpl.java:L124`, `{JAVA}/cocm/file/FileServiceImpl.java:L56-128`) |
| 질문 보기 이미지 복사 | 질문 마스터 보기의 UNITY_ID마다 fileInfoCopy(org, org_planId) | - | 공통 파일 복사 API (`{Q}/QustnrPlanServiceImpl.java:L196-212`) |
| 복사 첨부 삭제 | 수정/삭제 시 listQestn(unityNullAt=N) 결과로 deleteFileList(.., true) | - | 동일 (`{Q}/QustnrPlanServiceImpl.java:L276-277`) |
| 첨부 목록 | /file/fileList.do include | - | GET /api/files/{unityId} |
| 엑셀 | 해당 없음 (exceldown*.do 상속 매핑만, 화면 호출 없음) | - | 미구현 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 전달 / CSRF | 프로젝트 공통 결정 따름. 결재상신 API는 CSRF 보호 필수 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 | egov-security 세션, CustomInterceptor 미인증 시 /login.do | Spring Security | `{JAVA}/cosy/util/CustomInterceptor.java:L196-198` |
| URL 권한 | DB(TB_COSY_RSC·TB_COSY_MENU_RSC·TB_COSY_AUTH_MENU_RSC) 기반. `/cobz/qustnrplan/*` 등록 여부 DB 확인 필요 | DB 권한 로딩 AuthorizationManager | `{RES}/spring/context-security.xml:L102-130` |
| 세션 사용자 | CommonVO.suserId = CommonUtil.getUserId()(EgovUserDetailsHelper → LoginVO) → RGS_USER_ID/UPD_USER_ID | 인증 컨텍스트에서 서버가 주입 | `{JAVA}/cocm/com/CommonVO.java:L126`, `{XML}/QustnrPlanMapper.xml:L114,L129` |
| 결재자/공람자 | 요청 파라미터 sanctnUserIdArr 등으로 결재선 전달 | 결재선 DTO 검증(존재·권한) | `{SAN}/SanctnServiceImpl.java:L170` |
| 수정·삭제 버튼 제어 | 화면에서만 calBtn으로 숨김 (서버는 sanctnLogicAt≠N일 때 결재 진행/완료만 차단) | 서버에서 업무상태(COM_024_003/005/006) 기준 수정·삭제 차단 | `{Q}/QustnrPlanVO.java:L120-128`, `QustnrPlanView.jsp:L162` |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 확인 필요
- [ ] 리플렉션 호출 입력값: comSanctn/comFile이 요청 파라미터(sanctnSjNm, sanctnCnncNm, sanctnSttusNm, sanctnVriablNm, fileVriablNm)로 받은 이름의 getter/setter를 리플렉션 호출 → 임의 getter 호출 가능 (`{SAN}/SanctnServiceImpl.java:L108-142`, `{JAVA}/cocm/file/FileServiceImpl.java:L61-73`). TO-BE에서 폐지
- [ ] 미노출 상속 URL(updateSttus.do 등)로 결재 우회 상태 변경 가능 여부 점검
- [ ] Mass Assignment: DISALLOWED_FIELDS 비어 있음 (sttusCdId, sanctnId 등 요청으로 조작 가능)
- [ ] XSS: 계획 제목·내용 출력 이스케이프
- [ ] CustomInterceptor 요청 파라미터 전체 INFO 로그 (`{JAVA}/cosy/util/CustomInterceptor.java:L180-185`)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | QustnrPlan*.java에서 @Scheduled/Quartz 검색 결과 없음. 단 TrsmUtil 스레드 기반 비동기 알림은 10장 참고 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 설문 알림(CPW_313) | 사내 알림(메일 등, TrsmUtil 내부 구현 — 별도 문서) | 송신 | TrsmUtil.setTrsm("CPW_313", "", rcverIdArr) + Thread.start() | `{Q}/QustnrPlanServiceImpl.java:L104-108` | 결재 완료 시 1회 | 알림 서비스 + @Async(커밋 후) | 전사(COM_908_001) 대상은 알림 없음(L87-88 주석) — 의도 확인 필요 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | log4j2 (`{RES}/log4j2.xml`) | Logback/Log4j2 최신 |
| 예외 | StringUtil.exceptionMsg 로그 후 처리 | 공통 예외 처리 |
| 알림 이력 | TrsmUtil이 trsmLogService 사용(별도 문서) | 공통 |

## 12. 빌드·배포·운영 환경
공통 기준선 참조.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 계획 등록(질문 N건·대상 M건 단건 반복 insert) 응답 | AS-IS 이하 (대상 수백 명 기준) | 부하 테스트, batch insert 검토 |
| NF-002 | 정합성 | 등록·수정·삭제 실패 시 계획·질문·대상·결재 데이터 부분 저장 0건 | 0건 | 장애 주입 테스트 |
| NF-003 | 정합성 | 동시 등록 시 계획ID 중복 0건 | 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | QustnrPlanService insert/update/delete × 대상구분 5종 × 저장/상신, sanctnAfterCall 상태 매핑 5종 | 분기 커버 |
| API 비교 테스트 | 목록·상세 응답 비교 | 데이터 일치 |
| SQL 결과 비교 | 31건(+unityList) 결과 비교 | 100% 일치 |
| 결재 연동 테스트 | 1인 결재(즉시 완료), 다인 결재 상신·승인·반려, 진행 중 수정 차단 | 시나리오 통과 |
| 통합 테스트 | 질문 선택 팝업·미리보기(QustnrQestn), 설문 현황(QustnrSttus) 연계 | 시나리오 통과 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | QustnrPlanController의 GenericController 상속을 제거하고 실사용 URL 8개를 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | QustnrPlanServiceImpl 및 하위 6개 ServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | super.update/super.delete로 숨어 있던 공통 첨부·결재 처리 순서를 서비스에 명시적으로 구현한다 | 5.1, 6.3 | TC-EGV-003 | |
| REQ-EGV-004 | egov @Mapper 7개를 MyBatis @Mapper로, EgovMap 결과·콜백 인자를 DTO로 바꾼다 | 5.1 | TC-EGV-004 | |
| REQ-EGV-005 | 결재 완료 콜백(sanctnAfterCall)을 리플렉션(TB_COSY_SANCTN_KND 클래스명·메서드명) 대신 타입 있는 콜백/이벤트로 바꾸고 CPW_00316 매핑을 유지한다 | 5.1, 5.4 | TC-EGV-005 | |
| REQ-DAT-001 | QustnrPlan 관련 SQL 31건과 QustnrExtyMapper.unityList를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | QustnrPlanQestnMapper.deleteAll의 PL/SQL 블록을 SQL 2건으로 분리한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 계획ID(PLI_n) 채번을 동시성이 보장되는 방식으로 바꾸고 형식을 유지한다 | 6.2, 6.4 | TC-DAT-003 | |
| REQ-DAT-004 | 등록·수정·삭제 시 계획·질문·보기·대상(부서/사용자/직급/업무담당)·첨부·결재를 한 트랜잭션으로 처리한다 | 6.3 | TC-DAT-004 | |
| REQ-DAT-005 | 수정 시 결재 상태(진행/완료) 검사를 자식 테이블 삭제 전에 수행한다 | 6.3 | TC-DAT-005 | |
| REQ-DAT-006 | 목록 검색조건 srchQustnrKndCdId가 STTUS_CD_ID와 비교되는 결함을 QUSTNR_KND_CD_ID 비교로 바로잡는다(업무 확인 후) | 6.2 | TC-DAT-006 | |
| REQ-DAT-007 | 미사용 SQL·코드(updateUnityId, AllUser list/insert/deleteAll/trsmTargetList, 미사용 AllUser 주입)를 정리하거나 사용 여부를 확정한다 | 6.2 | TC-DAT-007 | |
| REQ-DAT-008 | 질문·보기 스냅샷 복사(INSERT…SELECT)와 보기 첨부 복사(UNITY_ID_계획ID) 규칙을 유지한다 | 6.2, 6.4, 7.5 | TC-DAT-008 | |
| REQ-WEB-001 | 설문 계획 목록·상세 API를 제공한다(상세는 질문, 대상구분별 대상, 직급·업무담당 문자열, 결재ID, 첨부ID 포함) | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 설문 계획 등록·수정·삭제 API를 제공하고 저장/결재상신을 명시 필드로 구분한다 | 7.1, 7.2 | TC-WEB-002 | |
| REQ-WEB-003 | 화면 미사용 상속 URL 16개(updateSttus.do, save.do 등)를 TO-BE에 노출하지 않는다 | 7.1(3) | TC-WEB-003 | |
| REQ-WEB-004 | 계획 첨부는 공통 파일 API로 선업로드하고 unityId를 저장 요청에 포함한다 | 7.5 | TC-WEB-004 | |
| REQ-WEB-005 | 결재선 지정·결재 현황 UI(incSanctnLine/incSanctn)를 공통 결재 API로 대체한다 | 5.2, 5.4 | TC-WEB-005 | |
| REQ-SEC-001 | 결재·첨부의 리플렉션용 변수명을 요청 파라미터로 받지 않는다 | 8.2 | TC-SEC-001 | |
| REQ-SEC-002 | 업무상태 COM_024_003/005/006인 계획의 수정·삭제를 서버에서 차단한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 등록자·수정자 ID는 인증 컨텍스트에서 주입하고 sttusCdId·sanctnId 등 서버 관리 필드는 요청으로 바꿀 수 없게 한다 | 8.1, 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | @SessionAttributes 세션 VO 보관을 제거한다 | 5.1 | TC-SEC-004 | |
| REQ-INT-001 | 결재 완료 알림(CPW_313)을 커밋 후 비동기로 발송하고 대상구분별 수신자 산출 로직을 유지한다 | 5.4, 10 | TC-INT-001 | |
| REQ-INT-002 | 전사(COM_908_001) 대상 알림 미발송이 의도인지 확정하고 반영한다 | 10, 15.2 | TC-INT-002 | |
| REQ-CFG-001 | 트랜잭션 AOP와 sanctnLogicAt 설정을 Java Config/application.yml로 전환한다 | 4.2, 4.3 | TC-CFG-001 | |
| REQ-NF-001 | 등록·수정 실패 시 부분 저장 0건 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 결재 콜백이 DB 문자열(빈 이름·메서드명) 리플렉션에 의존 → TO-BE 빈 이름/프록시 구조 변경 시 콜백 실패(결재 완료 후 상태 미반영) | 상 | 중 | 공통 결재 문서와 함께 콜백 방식 확정, CPW_00316 데이터 마이그레이션 | |
| RSK-002 | 수정 시 결재 상태 검사가 마지막에 실행되어 불필요한 삭제/재입력 후 롤백 | 중 | 중 | 검사 순서 변경 | |
| RSK-003 | TrsmUtil 스레드가 트랜잭션과 무관하게 실행되어 롤백된 결재에도 알림 발송 가능 | 중 | 하 | AFTER_COMMIT 이벤트 | |
| RSK-004 | 대상자 수만큼 단건 insert 반복으로 성능 저하 | 하 | 중 | MyBatis batch / foreach insert | |
| RSK-005 | 화면에서 쓰지 않는 상속 URL(updateSttus.do)로 결재 우회 상태 변경 | 중 | 하 | TO-BE 미노출 + AS-IS 운영 중 권한 점검 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | TB_COSY_SANCTN_KND에서 CPW_00316의 STTUS_CLASS_NM/STTUS_METHOD_NM 값 (qustnrPlanServiceImpl / sanctnAfterCall 여부) | 5.4 | 운영 DB | | 미결 | |
| 2 | Globals.SanctnLogicAt 운영값 | 4.3 | 운영팀 | | 미결 | |
| 3 | 전사 대상 알림 미발송(주석 처리) 의도 | 10 | 업무 담당 | | 미결 | |
| 4 | srchQustnrKndCdId 검색 결함 수정 여부 | 6.2 | 업무 담당 | | 미결 | |
| 5 | fileInfoCopy가 물리 파일까지 복사하는지(fileCopyAt 기본값) | 7.5 | 개발팀 | | 미결 | `{JAVA}/cocm/file/FileServiceImpl.java:L211-216` |
| 6 | `/cobz/qustnrplan/*` URL의 DB 권한 등록 내용 | 8.1 | 운영팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표
템플릿 부록 A와 동일. 이 프로그램 해당: GenericController/GenericServiceImpl → @RestController/@Service, sanctnAfterCall 리플렉션 콜백 → 결재 이벤트/콜백 인터페이스, TrsmUtil Thread → @Async, egov @Mapper → MyBatis @Mapper, EgovMap → DTO, PL/SQL 블록 → 개별 SQL.

## 부록 B. 소스 분석 체크리스트 (이 프로그램 수행 결과)

- [x] extends GenericServiceImpl 7건, GenericMapper 7건, GenericController 1건
- [x] EgovIdGnrService(공통 경유: sanctnIdGnrService, unityIdGnrService), EgovMessageSource(부모), EgovUserDetailsHelper(CommonVO 경유)
- [x] `${` 0건
- [x] Oracle 문법: NVL 1, SYSDATE 3, LISTAGG 4, TO_CHAR(TO_DATE) 4, PL/SQL 블록 1, `DELETE 테이블`(FROM 생략) 5, TO_NUMBER 다수, ROWNUM 직접 사용 0
- [x] 결재 연동: SanctnService(getSanctnId/comSanctn/deleteSanctnAll/sanctnProcsAfter), 테이블 TB_COSY_SANCTN, _USER, _DSPLAY, _OPN, _KND, TB_COCM_IDGEN
- [x] javax.servlet/javax.annotation → jakarta

## 부록 C. 전환 작업 단계 (참고)
템플릿 부록 C와 동일.
