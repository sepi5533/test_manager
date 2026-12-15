# [OathPlan] 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 86 | CPW_070502 | 준법활동 관리(관리부서) > 서약서 관리 > 서약서 계획 관리 | /cobz/oathplan/list.do | 첨부파일, 결재 | 진입: OathPlanController / OathPlanService └ OathPlanServiceImpl / OathPlanMapper, OathPlanFormMapper, OathPlanAllUserMapper, OathPlanDeptMapper, OathPlanUserMapper, OathPlanClsfMapper, OathPlanJobChrgMapper + OathPlanFormService, OathPlanAllUserService, OathPlanDeptService, OathPlanUserService, (OathPlanClsfService, OathPlanJobChrgService) (각 └ Impl / Mapper) |
| 86-호출 | CPW_070502 | 계획 등록/상세 화면 내 팝업 | /cobz/oathform/popup/list.do, /cobz/oathform/preview.do, /cobz/oathform/ajaxList.do | - | 호출: OathFormController → OathForm*, OathFormItem* (OathForm_pgm_request.md 참조) |
| 86-공통 | - | 결재선/첨부 include | /sanctn/incSanctnLine.do, /sanctn/incSanctn.do, /file/fileUpload.do, /file/fileList.do | 결재, 첨부파일 | SanctnController/SanctnService, FileController/FileService (공통 문서) |

출처: 메뉴 blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L144, 팝업 호출 blueit/cpms/WebContent/WEB-INF/jsp/cobz/oath/OathPlanRegist.jsp:L13-17, L117-118, L257, L311, blueit/cpms/WebContent/WEB-INF/jsp/cobz/oath/OathPlanView.jsp:L7-9, L93-94, L176

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV, LIB, CFG, EGV, DAT, WEB, SEC, BAT, INT, LOG, BLD, NF) |
| 출처 | `blueit/cpms/상대경로:L라인`. 추측은 "확인 필요" |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상 · 중 · 하 |

---

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 서약서 관리 > 서약서 계획 관리 (CPW_070502) / 프로그램: OathPlanController, OathPlanServiceImpl 및 하위 OathPlan{Form,AllUser,Dept,User,Clsf,JobChrg} Service/Mapper |
| AS-IS 프레임워크 | eGovFrame 2.x~3.x 계열(egovframework.rte.*), Spring 3.2 XML, Java 1.8 |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring 7.x / Java 21 (작성 시점 버전 확인 필요) |
| 프론트엔드 연계 | OathPlanList/Regist/View.jsp → React |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | OathPlanController, OathPlanServiceImpl(등록·수정·삭제·결재후처리·알림), 하위 Service 6종/Mapper 7종(Java+XML), OathPlanVO, validator/cobz/oath/OathPlan.xml |
| 제외 범위 | 공통 결재(SanctnService/SanctnController), 공통 첨부(FileService), 공통 알림(TrsmUtil), 부서/사용자 찾기·엑셀업로드 팝업(공통), OathForm(별도 문서) |
| 전환 원칙 | 계획 + 양식 + 대상구분별 대상(부서/대상자/직급/업무담당자) 저장과 결재 연동 로직 유지 |
| 전제 조건 | DB 스키마 변경 없음. 결재종류 CPW_00315 마스터(TB_COSY_SANCTN_KND)의 STTUS_CLASS_NM/STTUS_METHOD_NM 값 변경 여부는 결재 공통 전환 방식에 따름 |
| 제약 사항 | 결재 완료 → 계획 상태 COM_024_005(제출중) 전환 → 서약서 제출현황(OathSttus)·제출(OathPrstn) 화면과 연계 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 계획(Plan) | 서약서 징구 계획 (TB_COBZ_OATH_PLAN). 제출기간, 대상구분, 결재ID, 첨부(UNITY_ID) 보유 |
| 대상구분(TARGET_SE, COM_908) | 001 전사 / 002 대상부서 / 003 대상자 / 004 직급 / 005 업무담당자 (INSERT_COMSOL_CODE.sql:L324-328) |
| 업무상태(STTUS_CD_ID, COM_024) | 001 작성 / 002 회수 / 003 진행 / 004 반려 / 005 제출중 / 006 완료 (INSERT_COMSOL_CODE.sql:L209-214) |
| 결재상태(COM_011) | 001 작성 / 002 회수 / 003 진행 / 004 반려 / 005 완료 (INSERT_COMSOL_CODE.sql:L132-136) |
| sanctnAfterCall | 결재 상태 변경 후 결재 공통이 리플렉션으로 호출하는 업무 콜백 |

---

## 2. AS-IS 시스템 현황 (공통 기준선 요약)

### 2.1 기술 스택 비교

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 LTS | 변경 | .settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | OathPlanServiceImpl.java:L4-5 (javax.annotation.Resource, HttpServletRequest) |
| 퍼시스턴스 | MyBatis + eGov MapperConfigurer + mybatis-paginator | mybatis-spring-boot-starter | 변경 | context-mapper.xml:L6-16 |
| 보안 | Spring Security 3.2 + egov-security | Spring Security 7 | 변경 | context-security.xml |
| 알림 | TrsmUtil(Thread 상속, 메일/SMS/쪽지) | 비동기 이벤트(@TransactionalEventListener + @Async) | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L43, L68-78 |
| 뷰 | JSP + Tiles + jsonView | REST + React | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 |
| 세션 방식 | WAS 세션, @SessionAttributes(types=OathPlanVO.class) (OathPlanController.java:L18) |
| 기타 | 공통 기준선 참조 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cobz.oath (OathPlan*) | 서약서 계획 관리 | 22 (Controller 1, Service 7, ServiceImpl 7, Mapper 7) + VO 1 | 본 문서 |
| com.tyli.cpms.cosy.sanctn | 결재 공통 | - | 결재 연동 대상 |
| com.tyli.cpms.cocm.file | 첨부 공통 | - | 첨부 연동 대상 |

### 2.4 소스 규모 (본 프로그램)

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 23 | OathPlanController(60줄), OathPlanServiceImpl(266), OathPlanVO(521), 하위 Service/Impl/Mapper 각 7~34줄 |
| Controller 수 / URL 수 | 1 / 실사용 8 (상속 노출 24) | 7.1 |
| SQL Mapper XML / SQL 문 수 | 7 / 32 (+selectKey 1) | 6.2 |
| JSP 수 | 3 | OathPlanList, OathPlanRegist, OathPlanView |
| 검증 규칙 | 1 | validator/cobz/oath/OathPlan.xml (planSj, targetSe, submitBgnde, submitEndde) |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (본 프로그램 직접 사용분)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess, fdl.idgnr) | 확인 필요 | BaseException, EgovBizException, EgovMap, @Mapper, EgovTableIdGnrServiceImpl(결재ID/첨부ID) | 자체 예외, DTO/Map, MyBatis @Mapper, 채번 서비스 | - | 대체 | OathPlanServiceImpl.java:L13-15, context-idgen.xml:L8-32 |
| 2 | com.github.miemiedev:mybatis-paginator | 확인 필요 | 목록 페이징 | 대체 페이징 | - | 대체 | GenericController.java:L154 |
| 3 | org.springmodules validation | 확인 필요 | OathPlan.xml 검증 | Bean Validation | - | 대체 | validator/cobz/oath/OathPlan.xml:L8-27 |
| 4 | commons-fileupload | 확인 필요 | 계획 첨부 업로드 | Servlet Multipart | - | 대체 | context-common.xml:L70-75 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| springmodules-validation | 확인 필요 | 종료 | Bean Validation | context-validator.xml:L18 |
| CommonsMultipartResolver | 확인 필요 | Spring 6+ 제거, maxUploadSize 주석(무제한) | StandardServletMultipartResolver + 용량 제한 | context-common.xml:L71-74 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| com.tyli.cpms.cosy.util.paginator.OffsetLimitInterceptor/OracleDialect | 사내 추정 | 페이징 | N | 확인 필요 | sql-mapper-config.xml:L16-17 |

---

## 4. 설정 분석 (공통 기준선, 본 프로그램 관련분)

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | CharacterEncodingFilter / com.tyli.com.cmm.filter.HTMLTagFilter | *.do | Boot 기본 / XSS 정책 | web.xml:L31, L51 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |
| Servlet | DispatcherServlet | - | *.do | REST URL | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl | OathPlanServiceImpl·결재콜백 포함 트랜잭션 | @Transactional | 변경 | context-transaction.xml:L24-27, L37-38 |
| context-idgen.xml | sanctnIdGnrService(TB_COCM_IDGEN, SANCTN_ID, SI_+10자리), unityIdGnrService(UNITY_ID, UI_+10자리) | 결재ID·첨부ID 채번 | 채번 컴포넌트 신규(테이블 기반 유지) | 대체 | context-idgen.xml:L8-19, L21-32 |
| context-properties.xml | sanctnStyle, sanctnLogicAt | 결재선 화면 형식, 결재 진행/완료 시 저장 차단 여부 | application.yml | 대체 | context-properties.xml:L23, L25 |
| context-validator.xml | beanValidator | OathPlan.xml | Bean Validation | 대체 | context-validator.xml:L11-23 |
| dispatcher-servlet.xml | Tiles, jsonView, ExceptionResolver | MVC | WebMvcConfigurer | 변경 | dispatcher-servlet.xml:L79, L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| globals.properties | Globals.SanctnStyle / Globals.SanctnLogicAt | 확인 필요 | 결재 동작 | app.sanctn.* | context-properties.xml:L23, L25 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | Spring profile + globals*.properties | application-{profile}.yml |

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<OathPlanVO, OathPlanService> | 상속 | OathPlanController.java:L19, L31-33 | list/search/view/regist/modify/insert/update/delete 등 URL 제공, addViewReference 오버라이드(L35-51) | @RestController 명시 구현 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | OathPlanServiceImpl.java:L18 및 하위 Impl 6종 (OathPlanFormServiceImpl.java:L8, OathPlanAllUserServiceImpl.java:L14, OathPlanDeptServiceImpl.java:L14, OathPlanUserServiceImpl.java:L14, OathPlanClsfServiceImpl.java:L14, OathPlanJobChrgServiceImpl.java:L14) | 상속 필드 fileService·sanctnService 사용(OathPlanServiceImpl.java:L122-123, L140), super.update/delete 경유 첨부·결재 처리(L162, L169) | 상속 제거, FileService·결재 서비스 명시 주입 | 상 |
| GenericService.sanctnAfterCall(EgovMap) | 오버라이드 | OathPlanServiceImpl.java:L54-114 | 결재 상태 → 업무 상태 매핑, 완료 시 알림 | 결재 콜백 인터페이스(예: SanctnCallback) 또는 도메인 이벤트로 대체 (5.2 결재 연동 참조) | 상 |
| EgovMap | 파라미터/결과 | OathPlanServiceImpl.java:L15, L55 / 하위 Mapper trsmTargetList 반환 List<EgovMap> (예: OathPlanDeptMapper.java:L16) / XML resultType EgovMap (OathPlanMapper.xml:L4 등) | 결재 콜백 파라미터, 목록 결과 | 타입 있는 DTO | 중 |
| egovframework @Mapper | 어노테이션 | OathPlanMapper.java:L6,L8 외 6종 | Mapper 스캔 | MyBatis @Mapper | 하 |
| BaseException / EgovBizException | throws / catch | OathPlanServiceImpl.java:L107-113 (로그 후 BaseException 재throw) | 결재 콜백 실패 전파 | 업무 예외 | 하 |
| EgovIdGnrService (간접) | 공통 경유 | SanctnServiceImpl.java:L34-35, L89 (결재ID) / FileServiceImpl.java:L32-33, L82 (첨부 UNITY_ID, EgovFileScrty 암호화) | 계획의 SANCTN_ID, UNITY_ID 생성 | 채번 컴포넌트 | 중 |
| EgovPropertyService (간접) | 공통 경유 | SanctnServiceImpl.java:L116 (sanctnLogicAt) | 결재 진행/완료 시 수정·삭제 차단 | @ConfigurationProperties | 하 |
| EgovMessageSource | 상속 필드 | GenericController 저장/삭제 메시지(common.msg.save.*, delete.*) | 결과 메시지 | MessageSource | 하 |
| EgovUserDetailsHelper (간접) | VO 초기화 | CommonVO.java:L126 → CommonUtil.java:L37-44 | 등록/수정자 suserId | SecurityContext | 중 |
| PageBounds/PageList | 사용 | GenericController.java:L154-155 | 목록 페이징 | Pageable | 중 |
| ComDefaultBeanValidator | 사용 | GenericController.java:L313, L348 / OathPlan.xml:L8-27 | 필수·날짜 검증 | Bean Validation | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황 (결재·첨부 연동 상세)

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재(전자결재) | com.tyli.cpms.cosy.sanctn.SanctnService(Impl) | Y(사내) | 계획 상신/결재선 저장/결재완료 콜백 | 결재 공통 API + 명시적 콜백 | 아래 흐름표 |
| 첨부파일 | com.tyli.cpms.cocm.file.FileService(Impl) | Y | 계획 첨부(UNITY_ID) 업로드·삭제 | 파일 업로드 API(선업로드 후 ID 전달) | FileServiceImpl.java:L56-120 |
| 알림 | com.tyli.cpms.cosy.util.TrsmUtil | Y | 결재완료 시 대상자에게 CPW_311(서약서 제출 알림, 메일 COM_031_001) | 이벤트 기반 알림 서비스 | INSERT_CPSOL_BASIS.sql:L241, L405 |
| 공통코드/직급/업무담당자 코드 | ct:comm 태그(COM_908, CommonMapper.clsfList, JobChrgMapper.chrgCodeList) | - | 등록 화면 선택 목록 | 코드 조회 API | OathPlanRegist.jsp:L70, L79, L87 |
| 부서/사용자 찾기·엑셀업로드 | goFindDeptPopup, goDeptExcelUp, goFindUserPopup, goUserExcelUp (공통 JS) | - | 대상부서/대상자 선택 | 공통 API | OathPlanRegist.jsp:L137-138, L166-167 |

결재 연동 흐름 (AS-IS)

| 단계 | 처리 | 사용 클래스/테이블 | 출처 |
|---|---|---|---|
| 1. 결재선 화면 포함 | 등록 화면이 `/sanctn/incSanctnLine.do`를 import (psanctnKndId=CPW_00315, psanctnSjNm=planSj). hidden: sanctnKndId, sanctnSjNm, sanctnSttusNm(기본 sanctnSttusCdId), sanctnCnncNm(기본 cnncParam), sanctnVriablNm(기본 sanctnId), 결재자 배열 | SanctnController.incSanctnLine, IncSanctnLine.jsp, ParamSanctnVO | OathPlanRegist.jsp:L13-17, SanctnController.java:L65-78, IncSanctnLine.jsp:L7-12, ParamSanctnVO.java:L17, L29, L32 |
| 2. 임시저장/상신 버튼 | fn_save('COM_024_001') 임시저장, fn_save('COM_024_003') 결재상신 → sttusCdId 세팅 후 insert/update.do | OathPlanRegist.jsp | OathPlanRegist.jsp:L127-128, L266-306 |
| 3. 결재ID 채번 | sanctnService.getSanctnId: sanctnId 비어 있으면 sanctnIdGnrService(TB_COCM_IDGEN, SANCTN_ID) 채번 후 VO에 리플렉션 set | SanctnServiceImpl, TB_COCM_IDGEN | OathPlanServiceImpl.java:L123, SanctnServiceImpl.java:L73-100, context-idgen.xml:L21-32 |
| 4. 계획 저장 | TB_COBZ_OATH_PLAN에 SANCTN_ID 저장 (insert만, update는 SANCTN_ID 미갱신) | OathPlanMapper | OathPlanMapper.xml:L107-115, L118-130 |
| 5. 결재 저장 | comSanctn(request, entity, "S"): 진행(COM_011_003)/완료(005)면 저장 차단(sanctnLogicAt≠N), 제목=getPlanSj, 연결파라미터=getCnncParam()="planId=…", 상신여부=getSanctnSttusCdId()(sttusCdId==COM_024_003) → TB_COSY_SANCTN, TB_COSY_SANCTN_USER, TB_COSY_SANCTN_DSPLAY, TB_COSY_SANCTN_OPN 저장 | SanctnServiceImpl.comSanctn/sanctnSave | OathPlanServiceImpl.java:L140, SanctnServiceImpl.java:L104-160, L164-204, OathPlanVO.java:L125-133 |
| 6. 1차 결재자 알림 | 상신 시 1승인자에게 COM_001 알림 | TrsmUtil | SanctnServiceImpl.java:L265-267 |
| 7. 결재 완료/반려 콜백 | sanctnProcsAfter: TB_COSY_SANCTN_KND(CPW_00315)의 STTUS_CLASS_NM='OathPlanServiceImpl', STTUS_METHOD_NM='sanctnAfterCall'로 빈을 getBean 후 getDeclaredMethod 리플렉션 호출, cnncParam(planId) 전달 | SanctnServiceImpl, TB_COSY_SANCTN_KND | SanctnServiceImpl.java:L667-711, INSERT_CPSOL_BASIS.sql:L128-129 |
| 8. 업무 후처리 | COM_011_00X → COM_024_00X 매핑 후 updateSttus. 완료(005)면 대상구분별 수신자 조회 → TrsmUtil("CPW_311") 스레드 시작 | OathPlanServiceImpl.sanctnAfterCall | OathPlanServiceImpl.java:L54-114 |
| 9. 삭제 | super.delete → comFile "D", comSanctn "D"(deleteSanctnAll) → 계획 삭제 → 하위 삭제 | GenericServiceImpl | OathPlanServiceImpl.java:L166-172, GenericServiceImpl.java:L142-146, SanctnServiceImpl.java:L145, L292-294 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Boot ③ 혼합 | 공통 결정 따름 | |
| 결재 콜백 방식 | 리플렉션(클래스명/메서드명 DB 보관) 유지 / 인터페이스 기반 Bean 조회 / 도메인 이벤트 | 인터페이스 기반 권장 (DB의 STTUS_CLASS_NM으로 빈 이름 매핑만 유지) | 리플렉션은 프록시·리네이밍에 취약 (SanctnServiceImpl.java:L695-706) |
| 결재 파라미터 전달 | request 파라미터 이름(sanctnVriablNm 등)으로 VO getter 리플렉션 | 결재 요청 DTO 명시 전달 | SanctnServiceImpl.java:L106-140 |

---

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI / dbcp | WAS | Hikari | 공통 (결재·채번 테이블도 동일 DS, context-idgen.xml:L9, L22) |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| OathPlanMapper.xml | MyBatis | OathPlanMapper | 7 (+selectKey) | TO_CHAR/TO_DATE, LISTAGG WITHIN GROUP, NVL, SYSDATE, `\|\|` | 유지 + 채번 개선 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/oath/OathPlanMapper.xml |
| OathPlanFormMapper.xml | MyBatis | OathPlanFormMapper | 5 | NVL, `DELETE 테이블`(FROM 생략) | 유지 | 하 | .../OathPlanFormMapper.xml |
| OathPlanAllUserMapper.xml | MyBatis | OathPlanAllUserMapper | 4 | `DELETE 테이블` | 미사용 SQL 정리 | 하 | .../OathPlanAllUserMapper.xml |
| OathPlanDeptMapper.xml | MyBatis | OathPlanDeptMapper | 4 | `DELETE 테이블` | 유지 | 하 | .../OathPlanDeptMapper.xml |
| OathPlanUserMapper.xml | MyBatis | OathPlanUserMapper | 6 | `DELETE 테이블` | **list SQL 결함 수정** | 중 | .../OathPlanUserMapper.xml |
| OathPlanClsfMapper.xml | MyBatis | OathPlanClsfMapper | 3 | `DELETE 테이블` | 유지 | 하 | .../OathPlanClsfMapper.xml |
| OathPlanJobChrgMapper.xml | MyBatis | OathPlanJobChrgMapper | 3 | `DELETE 테이블` | 유지 | 하 | .../OathPlanJobChrgMapper.xml |

SQL id별 상세 (경로 접두: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/oath/)

| Mapper | SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| OathPlanMapper | list | select(EgovMap) | TB_COBZ_OATH_PLAN, TB_COSY_CODE×2, TB_COSY_PSN_USER | GenericController.list | TO_CHAR(TO_DATE()) L10-11, L14, L38, L41 | 기간검색이 SUBMIT 기간이 아닌 UPD_DT 기준(원래 조건 주석 L31-36) — 의도 확인 필요 | OathPlanMapper.xml:L4-51 |
| OathPlanMapper | view | select(OathPlanVO) | TB_COBZ_OATH_PLAN, _JOB_CHRG, TB_COBZ_JOBCHRG_CODE, _CLSF, TB_COSY_PSN_CLSF, TB_COSY_CODE | GenericController.view/modify | LISTAGG … WITHIN GROUP L66, L72, L80, L86 | 직급/업무담당자는 콤마 문자열로 반환(LISTAGG 4000바이트 한계) | OathPlanMapper.xml:L53-100 |
| OathPlanMapper | insert | insert+selectKey | TB_COBZ_OATH_PLAN | OathPlanServiceImpl.insert | selectKey `'PLI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(PLAN_ID,5))),0)+1)` L104, SYSDATE L114 | MAX+1 채번 | OathPlanMapper.xml:L102-116 |
| OathPlanMapper | update | update | TB_COBZ_OATH_PLAN | super.update | SYSDATE L127 | SANCTN_ID 미갱신 | OathPlanMapper.xml:L118-130 |
| OathPlanMapper | delete | delete | TB_COBZ_OATH_PLAN | super.delete | - | | OathPlanMapper.xml:L132-135 |
| OathPlanMapper | updateSttus | update | TB_COBZ_OATH_PLAN | sanctnAfterCall | - | COM_024 상태 변경 | OathPlanMapper.xml:L138-142 |
| OathPlanMapper | selectTargetSe | select(String) | TB_COBZ_OATH_PLAN | sanctnAfterCall | - | | OathPlanMapper.xml:L145-149 |
| OathPlanFormMapper | list | select(EgovMap) | TB_COBZ_OATH_PLAN_FORM, TB_COBZ_OATH_FORM_HIST, TB_COSY_CODE, TB_COBZ_OATH_FORM_ITEM_HIST | OathPlanController.addViewReference (flist), OathSttusController | NVL L10 | 양식 이력본 기준 조인 | OathPlanFormMapper.xml:L4-23 |
| OathPlanFormMapper | insert | insert | TB_COBZ_OATH_PLAN_FORM | insertPlanForm | - | (PLAN_ID, FORM_ID, HIST_BGNDT) | OathPlanFormMapper.xml:L25-31 |
| OathPlanFormMapper | update / delete | update/delete | TB_COBZ_OATH_PLAN_FORM | 미호출 | `DELETE 테이블` L41 | 미사용 | OathPlanFormMapper.xml:L33-43 |
| OathPlanFormMapper | deleteAll | delete | TB_COBZ_OATH_PLAN_FORM | deletePlanCom | `DELETE 테이블` L46 | | OathPlanFormMapper.xml:L45-48 |
| OathPlanAllUserMapper | list | select | TB_COBZ_OATH_PLAN_USER, TB_COSY_PSN_USER_HIST, TB_COSY_PSN_DEPT_HIST | 미호출 | GROUP BY … HAVING PLAN_ID | 미사용 | OathPlanAllUserMapper.xml:L4-25 |
| OathPlanAllUserMapper | insert | insert | TB_COBZ_OATH_PLAN_USER | 미호출 | - | **SUBMIT_AT 컬럼은 DDL에 없음**(CREATE_TB_COSOL.sql:L2032-2037) → 호출 시 오류. 데드코드 | OathPlanAllUserMapper.xml:L47-53 |
| OathPlanAllUserMapper | deleteAll | delete | TB_COBZ_OATH_PLAN_USER | 미호출(deletePlanCom은 UserMapper 사용) | `DELETE 테이블` | | OathPlanAllUserMapper.xml:L67-70 |
| OathPlanAllUserMapper | trsmTargetList | select | TB_COSY_PSN_USER (재직·일반) | sanctnAfterCall에서 주석 처리(OathPlanServiceImpl.java:L85) | - | 전사 알림 미발송 | OathPlanAllUserMapper.xml:L73-79 |
| OathPlanDeptMapper | list | select | TB_COBZ_OATH_PLAN_DEPT, TB_COSY_PSN_DEPT_HIST | addViewReference(dlist, COM_908_002) | - | | OathPlanDeptMapper.xml:L4-17 |
| OathPlanDeptMapper | insert | insert | TB_COBZ_OATH_PLAN_DEPT | insertPlanDept (부서×양식 이중 루프) | - | | OathPlanDeptMapper.xml:L39-45 |
| OathPlanDeptMapper | deleteAll | delete | TB_COBZ_OATH_PLAN_DEPT | deletePlanCom | `DELETE 테이블` | | OathPlanDeptMapper.xml:L53-56 |
| OathPlanDeptMapper | trsmTargetList | select | TB_COBZ_OATH_PLAN_DEPT, TB_COSY_PSN_USER | sanctnAfterCall | - | | OathPlanDeptMapper.xml:L59-68 |
| OathPlanUserMapper | list | select | TB_COBZ_OATH_PLAN_USER, TB_COSY_PSN_USER_HIST, TB_COSY_PSN_DEPT_HIST | addViewReference(ulist, COM_908_003) | GROUP BY … HAVING | **결함: `AND F.ENDDE = '99991231` 닫는 따옴표 누락 + 존재하지 않는 컬럼 ENDDE(타 SQL은 HIST_ENDDE)** → 실행 시 ORA-01756 예상. 대상자 계획의 상세/수정 화면 오류(예외는 GenericController.view에서 삼켜짐) — 운영 소스와 차이 확인 필요 | OathPlanUserMapper.xml:L4-23, L22 |
| OathPlanUserMapper | view | select | 동일 | 미호출 | - | | OathPlanUserMapper.xml:L25-41 |
| OathPlanUserMapper | insert | insert | TB_COBZ_OATH_PLAN_USER | insertPlanUser (대상자×양식) | - | | OathPlanUserMapper.xml:L43-49 |
| OathPlanUserMapper | delete | delete | TB_COBZ_OATH_PLAN_USER | 미호출 | `DELETE 테이블` | | OathPlanUserMapper.xml:L51-54 |
| OathPlanUserMapper | deleteAll | delete | TB_COBZ_OATH_PLAN_USER | deletePlanCom | `DELETE 테이블` | | OathPlanUserMapper.xml:L56-59 |
| OathPlanUserMapper | trsmTargetList | select | TB_COBZ_OATH_PLAN_USER | sanctnAfterCall | - | | OathPlanUserMapper.xml:L62-66 |
| OathPlanClsfMapper | insert | insert | TB_COBZ_OATH_PLAN_CLSF | insertPlanClsf | - | | OathPlanClsfMapper.xml:L5-11 |
| OathPlanClsfMapper | deleteAll | delete | TB_COBZ_OATH_PLAN_CLSF | deletePlanCom | `DELETE 테이블` | | OathPlanClsfMapper.xml:L13-16 |
| OathPlanClsfMapper | trsmTargetList | select | TB_COBZ_OATH_PLAN_CLSF, TB_COSY_PSN_USER | sanctnAfterCall | - | | OathPlanClsfMapper.xml:L19-28 |
| OathPlanJobChrgMapper | insert | insert | TB_COBZ_OATH_PLAN_JOB_CHRG | insertPlanJobChrg | - | | OathPlanJobChrgMapper.xml:L4-10 |
| OathPlanJobChrgMapper | deleteAll | delete | TB_COBZ_OATH_PLAN_JOB_CHRG | deletePlanCom | `DELETE 테이블` | | OathPlanJobChrgMapper.xml:L12-15 |
| OathPlanJobChrgMapper | trsmTargetList | select | TB_COBZ_OATH_PLAN_JOB_CHRG, TB_COBZ_JOBCHRG, TB_COBZ_JOBCHRG_USER, TB_COSY_PSN_USER | sanctnAfterCall | - | NTCN_AT='Y' 담당자만 | OathPlanJobChrgMapper.xml:L18-33 |

${} 사용 위치 (SQL Injection 위험)

| 위치 | 내용 | 위험도 |
|---|---|---|
| OathPlan*Mapper.xml 7개 | `${` 사용 없음 (전수 검색 0건) | - |
| 동적 ORDER BY (간접) | 목록 정렬 sortString(CommonVO.java:L175-177, L225-240) → PageBounds Order → OffsetLimitInterceptor. 소스 미보유로 이스케이프 여부 확인 필요 | 중(확인 필요) |

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | *Impl 포인트컷, `*` REQUIRED, rollback-for=Exception + GenericServiceImpl @Transactional | OathPlanServiceImpl 및 하위 Impl 전부 | @Transactional | context-transaction.xml:L24-27, L37-38 |
| 등록(insert) 묶음 | 첨부 저장(comFile, 파일시스템+TB 파일) → 결재ID 채번(TB_COCM_IDGEN) → 계획 insert → 양식 N건 → 대상구분별 대상(부서/대상자/직급/업무담당자 × 양식 N건) → 결재 저장(TB_COSY_SANCTN*) → (1인결재 시) sanctnAfterCall까지 | 단일 트랜잭션 (Mapper 7종 + 결재/첨부 공통) | 단일 @Transactional 유지. 채번(EgovTableIdGnr)이 별도 트랜잭션인지 확인 필요. 파일시스템 저장은 롤백 불가 → 보상 처리 | OathPlanServiceImpl.java:L116-142, L175-255 |
| 수정(update) 묶음 | 하위 5종 deleteAll → 양식·대상 재입력 → super.update(첨부·결재ID·계획 update·결재 저장). 결재 진행/완료 시 comSanctn에서 예외 → 전체 롤백 | 단일 트랜잭션 | 결재 상태 검증을 선행(삭제 전)하도록 순서 개선 | OathPlanServiceImpl.java:L144-164, SanctnServiceImpl.java:L116-123 |
| 삭제(delete) 묶음 | 첨부 삭제 → 결재 전체 삭제 → 계획 삭제 → 하위 5종 deleteAll | 단일 트랜잭션 (FK 없음: DDL에 REFERENCES 0건) | 하위→상위 순서로 정리 | OathPlanServiceImpl.java:L166-172 |
| 결재 콜백 | SanctnServiceImpl(트랜잭션) 안에서 getBean 프록시 경유 sanctnAfterCall 호출 → REQUIRED로 합류 | 결재 처리와 동일 트랜잭션 | 콜백 실패 시 결재 처리도 롤백됨(BaseException 재throw, L107-113) — 정책 유지 여부 결정 | SanctnServiceImpl.java:L695-706 |
| 알림 스레드 | 트랜잭션 내부에서 TrsmUtil.start() → 커밋 전 발송·롤백 후에도 발송 가능 | 트랜잭션 밖(별도 스레드) | @TransactionalEventListener(AFTER_COMMIT) + @Async | OathPlanServiceImpl.java:L101-105 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 계획 ID(PLAN_ID) | selectKey `'PLI_'\|\|MAX+1` | TB_COBZ_OATH_PLAN (OathPlanMapper.xml:L103-106) | 시퀀스/채번 서비스 |
| 결재 ID(SANCTN_ID) | EgovTableIdGnrServiceImpl sanctnIdGnrService, 접두 SI_ + 10자리 | TB_COCM_IDGEN(TABLE_NAME=SANCTN_ID) (context-idgen.xml:L21-32) | 동일 테이블 기반 채번 컴포넌트 |
| 첨부 ID(UNITY_ID) | unityIdGnrService UI_ + 10자리 → EgovFileScrty.getEncryptFile 암호화 | TB_COCM_IDGEN(UNITY_ID) (context-idgen.xml:L8-19, FileServiceImpl.java:L82) | 파일 공통 전환 따름 |

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

공통: `@RequestMapping("/cobz/oathplan/*")`, `@SessionAttributes(types=OathPlanVO.class)` (OathPlanController.java:L16-18). 뷰: `tilessub/cobz/oath//OathPlan{List|View|Regist}`.

(가) 화면에서 실제 호출되는 URL

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| OathPlanController(상속) | /cobz/oathplan/list.do | GET/POST | String(뷰) | OathPlanList.jsp, list | 메뉴, OathPlanRegist.jsp:L126, OathPlanView.jsp:L103 | GET /api/oath/plans?page&size&sttusCdId&srchTargetSe&srchBgnde&srchEndde&srchTy&srchWrd | 변경 | GenericController.java:L143-164 |
| OathPlanController(상속) | /cobz/oathplan/search.do | GET/POST | String(뷰) | 동일 | OathPlanList.jsp:L47 | (list 통합) | 변경 | GenericController.java:L143 |
| OathPlanController(상속+addViewReference) | /cobz/oathplan/view.do | GET/POST | String(뷰) | OathPlanView.jsp, oathPlanVO, flist(양식), dlist(대상부서) 또는 ulist(대상자), 결재정보 include, 첨부목록 include | OathPlanList.jsp:L101 | GET /api/oath/plans/{planId} (forms[], depts[]/users[], clsfIds, jobChrgCdIds, sanctnId, unityId) | 변경 | GenericController.java:L203-218, OathPlanController.java:L35-51 |
| OathPlanController(상속) | /cobz/oathplan/regist.do | GET/POST | String(뷰) | OathPlanRegist.jsp | OathPlanList.jsp:L56, OathPlanView.jsp:L104 | 제거 (React) | 제거 | GenericController.java:L228-236 |
| OathPlanController(상속) | /cobz/oathplan/modify.do | GET/POST | String(뷰) | OathPlanRegist.jsp(+flist/dlist/ulist) | OathPlanView.jsp:L106 (calBtn=true일 때만, L105) | GET 상세 재사용 | 제거 | GenericController.java:L246-261 |
| OathPlanController(상속→Service 오버라이드) | /cobz/oathplan/insert.do | POST(multipart) | ModelAndView(RedirectView) | 검증 실패 시 Regist, 이후 /cobz/oathplan/view.do 리다이렉트 + Flash(resultCd, message) | OathPlanRegist.jsp:L305 | POST /api/oath/plans (body: 계획+formIds[](histBgndt)+대상+결재선+fileIds, action=TEMP/SUBMIT) | 변경 | GenericController.java:L308-332, OathPlanServiceImpl.java:L116-142 |
| OathPlanController(상속→Service 오버라이드) | /cobz/oathplan/update.do | POST(multipart) | ModelAndView(RedirectView) | 동일 | OathPlanRegist.jsp:L305 | PUT /api/oath/plans/{planId} | 변경 | GenericController.java:L343-367, OathPlanServiceImpl.java:L144-164 |
| OathPlanController(상속→Service 오버라이드) | /cobz/oathplan/delete.do | POST | ModelAndView(RedirectView) | /cobz/oathplan/list.do 리다이렉트 | OathPlanRegist.jsp:L129, OathPlanView.jsp:L107 | DELETE /api/oath/plans/{planId} | 변경 | GenericController.java:L407-424, OathPlanServiceImpl.java:L166-172 |
| (호출) OathFormController | /cobz/oathform/popup/list.do, /cobz/oathform/ajaxList.do, /cobz/oathform/preview.do | - | - | 양식 선택/미리보기 팝업 | OathPlanRegist.jsp:L257, L311, OathPlanView.jsp:L176 | OathForm 문서의 /api/oath/forms/selectable, /preview | - | OathForm_pgm_request.md |
| (내부) 결재 콜백 | (URL 없음) sanctnAfterCall | - | - | - | 결재 처리 화면(SanctnController 등) | 내부 인터페이스 (HTTP 미노출) | 대체 | OathPlanServiceImpl.java:L54-114 |

(나) 상속으로 노출되지만 미사용 URL (TO-BE 제거)

| URL | 문제 | 출처 |
|---|---|---|
| listAll/searchAll/ajaxList/ajaxListAll/ajaxView.do | 미사용, 권한 미등록 | GenericController.java:L174, L472, L494, L515 |
| save.do, ajaxSave.do | mapper.save 없음 → 오류 | GenericServiceImpl.java:L101 |
| ajaxInsert/ajaxUpdate/ajaxDelete.do | 오버라이드 Service 경유 실제 변경 가능, 권한 미등록 | GenericController.java:L572, L607, L669 |
| updateSttus.do, ajaxUpdateSttus.do | 업무상태 임의 변경 가능(OathPlanMapper.updateSttus 존재) → 결재 우회 위험 | GenericController.java:L378, L642, OathPlanMapper.xml:L138-142 |
| ajaxDuplChk.do | duplchk 없음 → 오류 | GenericController.java:L436 |
| exceldown/exceldownJxls/exceldownJsp.do | 미구현 | GenericController.java:L697-755 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cobz/oathplan/{동작}.do | /api/oath/plans[/{planId}] |
| 요청 파라미터 | form multipart + 병렬 배열(formIdArr/histBgndtArr, deptIdArr/deptBgndeArr, userIdArr/userBgndeArr, clsfIdArr, targetSeJobChrgCdIdArr) + 결재 hidden + 파일 | JSON DTO (`targets` 구조를 대상구분별 유니온으로), 파일은 선업로드 후 ID 전달 |
| 상태 전송 | sttusCdId(COM_024_001/003)를 클라이언트가 세팅 (OathPlanRegist.jsp:L296) | action(TEMP/SUBMIT) 명시 → 서버가 상태 결정 |
| 응답 형식 | RedirectView + FlashAttribute | {code, message, data:{planId}} |
| 오류 응답 | 메시지 문자열 | ProblemDetail |
| 페이징 | PageBounds | page/size |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | 배열 바인딩 | *.do | 제거 | dispatcher-servlet.xml:L32 |
| @InitBinder DISALLOWED_FIELDS(빈 배열) | Binder | 모든 필드 바인딩 허용 (sttusCdId, sanctnId, suserId 포함) | /cobz/oathplan/* | DTO 분리 | OathPlanController.java:L53-58 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| GenericController try-catch 후 메시지만 (insert/update/delete) | GenericController.java:L320-331 | @RestControllerAdvice |
| view에서 addViewReference 예외 삼킴 → 모델에 조회 결과 미설정 | GenericController.java:L208-216 | 예외 전파 |
| 결재 상태 위반: EgovBizException(ERROR_CD + sanctn.msg.sttus.progrs/compt) | SanctnServiceImpl.java:L119-123 | 409 Conflict + 메시지 코드 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 계획 첨부 업로드 | 등록 화면 /file/fileUpload.do include(pfileUnityId=oathPlanVO.unityId) → insert/update 시 fileService.comFile(request, entity, "S")가 fileVriablNm(기본 unityId) 파라미터로 VO getter 리플렉션, UNITY_ID 채번·암호화 후 fileSave | maxUploadSize 미설정(주석) (context-common.xml:L73), 확장자 제한은 FileService 확인 필요 | 파일 업로드 API 선호출 → unityId를 계획 DTO에 포함. spring.servlet.multipart 용량 제한 |
| 첨부 조회/다운로드 | 상세 화면 /file/fileList.do include | - | 파일 목록/다운로드 공통 API |
| 첨부 삭제 | delete 시 comFile "D" (fileNoDelAt=Y면 상태변경만) | - | 파일 공통 API |
| 엑셀 | 화면 엑셀 없음. 대상부서/대상자 엑셀 업로드는 공통 팝업(goDeptExcelUp/goUserExcelUp) | - | 공통 문서 |

출처: OathPlanRegist.jsp:L117-118, OathPlanView.jsp:L93-94, OathPlanServiceImpl.java:L122, GenericServiceImpl.java:L125, L143, FileServiceImpl.java:L56-110, FileUpload.jsp:L5-6, ParamFileVO.java:L16

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 세션 속성 | @SessionAttributes(OathPlanVO) 제거 |
| CSRF | 등록/수정/삭제/상신 API 적용 |
| 인증 전달 | 공통 결정 |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 | TB_COSY_RSC 등록: CPW_070502_01~08 (list, search, view, regist, modify, insert, update, delete) | API별 권한 매핑 이관 | INSERT_CPSOL_MENU.sql:L1610-1617, L3039-3046 |
| 결재 연결 리소스 | TB_COSY_SANCTN_KND.CNNC_RSC_ID = CPW_070502_03(상세조회) — 결재함에서 계획 상세로 이동 | 결재 문서 링크 → 프론트 라우트 매핑 | INSERT_CPSOL_BASIS.sql:L129 |
| 호출 팝업 권한 | 양식 미리보기(/cobz/oathform/preview.do)는 양식관리 메뉴(CPW_070501_09) 리소스 → 계획관리 권한만 가진 사용자의 접근 가능 여부 확인 필요. /cobz/oathform/popup/list.do는 미등록 | 계획관리 권한으로 접근 허용 | INSERT_CPSOL_MENU.sql:L1606 |
| 세션 사용자 | CommonVO 필드 초기화 suserId/suserBgnde (EgovUserDetailsHelper) | SecurityContext 주입 | CommonVO.java:L126-141 |
| 결재 상태 보호 | sanctnLogicAt≠N이면 결재 진행/완료 문서 수정·삭제 차단(서버). 화면 버튼은 calBtn(003/005/006 숨김) | 서버 검증 유지, 상태 기반 권한 | SanctnServiceImpl.java:L116-123, OathPlanVO.java:L116-124 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로 확인 필요
- [ ] Mass Assignment: DISALLOWED_FIELDS 빈 배열 → sttusCdId를 임의로 보내 상태 조작, suserId 위조 가능 (OathPlanController.java:L53-58, OathPlanMapper.xml:L113-114, L125)
- [ ] 결재 우회: 상속된 /cobz/oathplan/updateSttus.do, ajaxUpdateSttus.do로 COM_024 상태 직접 변경 가능 (권한 미등록 URL 정책 확인 필요)
- [ ] 파일 업로드 용량 무제한, 확장자 검증 (공통)
- [ ] CSRF 적용 범위

---

## 9. 배치·스케줄러 (서약서 배포·알림)

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 서약서 제출 알림(배포) | 스케줄 아님. 결재 완료(COM_011_005) 이벤트 시 sanctnAfterCall에서 TrsmUtil 스레드로 즉시 발송 (알림종류 CPW_311 "서약서 제출 알림", 메일 템플릿 CPW_311_001) | 결재완료 시 1회 | 대상구분별 수신자 조회(대상부서/대상자/직급/업무담당자). **전사(COM_908_001)는 주석 처리되어 미발송** | TB_COBZ_OATH_PLAN_DEPT/USER/CLSF/JOB_CHRG, TB_COSY_PSN_USER, TB_COBZ_JOBCHRG(_USER) / 발송로그 TrsmLogService | 스레드 내부 예외 로그만 (TrsmUtil.java:L68-78), 재발송 없음 | 이벤트 + @Async, 실패 재시도/발송이력, 전사 발송 여부 결정 | OathPlanServiceImpl.java:L77-105, INSERT_CPSOL_BASIS.sql:L241, L405 |
| 정기 스케줄 | 해당 없음 | - | - | - | - | - | spring/*.xml, config/*.xml에서 quartz/@Scheduled/oath 검색 결과 없음 |

---

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 서약서 제출 알림 메일 | 메일 서버(SMTP) | 송신 | SMTP (TrsmEmail) | TrsmUtil → trsmEmail (발송수단 COM_031_001 메일 / 002 SMS / 003 쪽지) | 결재완료 시 | spring-boot-starter-mail + 비동기 | TrsmUtil.java:L57-64, L178-186, L303-309 |

---

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 예외 로깅 | StringUtil.exceptionMsg 후 BaseException 재throw(콜백) / Controller에서 삼킴 | 표준 로깅 + 오류 응답 |
| 알림 실패 | 스레드 내 로그만 | 발송 이력·재시도 |
| 감사 | 결재 이력(TB_COSY_SANCTN*) | 유지 |

---

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/실행 | 공통 기준선 (Eclipse, WAR, Java 1.8, Tomcat) | 공통 결정 | 공통 |

---

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 정합성 | 등록/수정 중 오류 시 계획·양식·대상·결재 데이터가 모두 롤백 | 잔존 0건 | 장애 주입 테스트 |
| NF-002 | 신뢰성 | 결재완료 알림은 커밋 후에만 발송 | 롤백 시 발송 0건 | 통합 테스트 |
| NF-003 | 성능 | 대상자 다수(예: 수백 명 × 양식 N) 저장 시간 | AS-IS 이하 | 부하 테스트 (배치 insert 적용) |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 대상구분 5종별 insert/update/delete, sanctnAfterCall 상태 매핑 5종 | 매핑표 일치 |
| API 비교 | AS-IS/TO-BE 목록·상세 비교 | 일치 |
| SQL 결과 비교 | 32개 SQL(미사용 제외) 결과 비교 | 100% (OathPlanUserMapper.list는 수정 후 기대값 정의) |
| 통합 테스트 | 임시저장 → 상신 → 결재완료 → 상태 COM_024_005 → 알림 수신 → 제출현황 노출 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | OathPlan* 코드의 javax.* 를 jakarta.* 로 전환하고 Java 21에서 동작해야 한다 | 2.1 | TC-ENV-001 | |
| REQ-LIB-001 | mybatis-paginator·commons-fileupload·springmodules-validation 의존을 대체한다 | 3.1, 3.2 | TC-LIB-001 | |
| REQ-CFG-001 | 결재 관련 속성(sanctnStyle, sanctnLogicAt)과 채번 설정(context-idgen sanctn/unity)을 application.yml·Java Config로 이관한다 | 4.2, 4.3 | TC-CFG-001 | |
| REQ-EGV-001 | OathPlanController의 GenericController 상속을 제거하고 실사용 URL 기능만 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | OathPlanServiceImpl 및 하위 6개 ServiceImpl의 GenericServiceImpl 상속을 제거하고 FileService·결재 서비스를 명시 주입한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | sanctnAfterCall(EgovMap) 리플렉션 콜백을 결재 콜백 인터페이스(또는 이벤트)로 대체하고 CPW_00315 결재완료 시 동일하게 호출되어야 한다 | 5.2, 5.3 | TC-EGV-003 | |
| REQ-EGV-004 | 결재 파라미터 전달(sanctnVriablNm/sanctnSjNm/sanctnCnncNm/sanctnSttusNm 리플렉션)을 결재 요청 DTO로 대체한다 | 5.2 | TC-EGV-004 | |
| REQ-EGV-005 | EgovMap 결과·eGov @Mapper·BaseException을 DTO·MyBatis @Mapper·업무 예외로 전환한다 | 5.1 | TC-EGV-005 | |
| REQ-EGV-006 | 결재ID(SI_)·첨부ID(UI_) EgovTableIdGnrService 채번을 TB_COCM_IDGEN 호환 채번 컴포넌트로 대체한다 | 5.1, 6.4 | TC-EGV-006 | |
| REQ-EGV-007 | OathPlan.xml(planSj, targetSe, submitBgnde, submitEndde) 검증을 Bean Validation으로 이관하고 제출 종료일 ≥ 시작일 검증을 추가한다 | 5.1 | TC-EGV-007 | |
| REQ-DAT-001 | OathPlan 관련 7개 XML 32개 SQL을 이관하고 결과가 AS-IS와 같아야 한다 (미사용 SQL은 정리 목록 작성) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | OathPlanUserMapper.list의 문법 결함(`F.ENDDE = '99991231` 따옴표 누락·컬럼명)을 수정하고 대상자 목록이 조회되어야 한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 계획 등록·수정·삭제 시 계획/양식/대상(4종)/결재/첨부 처리가 하나의 트랜잭션으로 처리되어야 한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | PLAN_ID MAX+1 채번을 시퀀스/채번 서비스로 교체한다 | 6.4 | TC-DAT-004 | |
| REQ-DAT-005 | 수정 시 결재 상태(진행/완료) 검증을 하위 데이터 삭제 전에 수행한다 | 6.3 | TC-DAT-005 | |
| REQ-DAT-006 | 대상(부서/대상자/직급/업무담당자)×양식 이중 루프 단건 insert를 배치 insert로 개선한다 | 6.2, 13 | TC-DAT-006 | |
| REQ-DAT-007 | OathPlanAllUserMapper의 미사용 SQL(SUBMIT_AT 미존재 컬럼 insert 등)을 제거한다 | 6.2 | TC-DAT-007 | |
| REQ-DAT-008 | 목록 기간 검색 기준(UPD_DT vs 제출기간)을 업무 확인 후 확정한다 | 6.2 | TC-DAT-008 | |
| REQ-WEB-001 | 계획 목록 API는 상태·대상구분·기간·검색어(sj/cn) 조건과 페이징을 제공한다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 계획 상세 API는 양식 목록(이력본), 대상구분별 대상(부서/대상자 목록, 직급·업무담당자 코드), 결재ID, 첨부ID를 반환한다 | 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 계획 등록/수정 API는 임시저장(COM_024_001)과 결재상신(COM_024_003)을 action으로 구분하고 결재선 정보를 함께 받는다 | 7.1, 7.2 | TC-WEB-003 | |
| REQ-WEB-004 | 계획 삭제 API는 첨부·결재·하위 데이터를 함께 삭제하고 결재 진행/완료 건은 거부한다 | 7.1, 8.1 | TC-WEB-004 | |
| REQ-WEB-005 | 상속된 미사용 URL(updateSttus, ajaxUpdateSttus, save, ajaxInsert 등)을 TO-BE에 만들지 않는다 | 7.1(나) | TC-WEB-005 | |
| REQ-WEB-006 | 계획 첨부는 파일 업로드 API 선호출 방식으로 전환하고 업로드 용량 제한을 설정한다 | 7.5 | TC-WEB-006 | |
| REQ-SEC-001 | CPW_070502_01~08 리소스 권한을 TO-BE API에 매핑하고 양식 선택/미리보기 API는 계획관리 권한으로 접근 가능해야 한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 업무상태(sttusCdId)·등록자(suserId)·결재ID는 클라이언트 값이 아닌 서버에서 결정한다 | 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | 결재 진행/완료 문서의 수정·삭제를 서버에서 차단한다(sanctnLogicAt 정책 유지) | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | @SessionAttributes 세션 저장을 제거한다 | 7.6 | TC-SEC-004 | |
| REQ-BAT-001 | 결재완료 시 대상구분별 수신자에게 CPW_311 알림을 커밋 이후 비동기로 발송한다 | 9, 6.3 | TC-BAT-001 | |
| REQ-BAT-002 | 전사(COM_908_001) 대상 계획의 알림 발송 여부를 업무 확인 후 반영한다(AS-IS 주석 처리) | 9 | TC-BAT-002 | |
| REQ-INT-001 | TrsmUtil(Thread) 메일 발송을 Spring Mail + 비동기 실행기로 대체하고 발송 이력·실패 재시도를 제공한다 | 10 | TC-INT-001 | |
| REQ-LOG-001 | view에서 대상 목록 조회 예외를 삼키는 패턴을 제거하고 오류를 응답한다 | 7.4, 11 | TC-LOG-001 | |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 결재 공통 전환 방식(리플렉션 콜백) 변경 시 다른 업무 결재 콜백과 동시 전환 필요 | 상 | 상 | 결재 공통 전환과 일정 연동 | |
| RSK-002 | OathPlanUserMapper.list 결함이 운영에도 존재한다면 대상자 계획 상세가 이미 비정상 | 중 | 중 | 운영 소스/로그 확인 | |
| RSK-003 | 알림이 롤백 후 발송되거나 커밋 전 발송 | 중 | 하 | AFTER_COMMIT 이벤트 | |
| RSK-004 | 파일시스템 첨부 저장은 DB 롤백과 무관 → 고아 파일 | 하 | 중 | 선업로드+정리 배치 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전사 대상 계획의 결재완료 알림 미발송(주석)이 의도인지 | 9 | 업무 담당 | | 미결 | |
| 2 | OathPlanUserMapper.list 결함의 운영 반영 여부 | 6.2 | 운영팀 | | 미결 | |
| 3 | 목록 기간검색 기준 UPD_DT 여부 | 6.2 | 업무 담당 | | 미결 | |
| 4 | OathPlanMapper.update가 SANCTN_ID를 갱신하지 않는 것이 문제되는 경로(수정 시 신규 결재ID 채번) 존재 여부 | 6.2 | 개발 | | 미결 | |
| 5 | EgovTableIdGnrService 채번이 업무 트랜잭션과 분리되는지 | 6.3 | 개발 | | 미결 | |
| 6 | 미등록 URL(updateSttus 등) 접근 정책 | 8.2 | 보안 담당 | | 미결 | |

---

## 부록 A. 전환 매핑표 (본 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 /cobz/oathplan/* | @RestController /api/oath/plans |
| GenericServiceImpl 상속 + 상속 필드 fileService/sanctnService | @Service + 명시 주입 |
| sanctnAfterCall(EgovMap) 리플렉션 | 결재 콜백 인터페이스/이벤트 |
| request 파라미터명 기반 결재/첨부 리플렉션 | 결재/파일 요청 DTO |
| EgovTableIdGnrService (SANCTN_ID, UNITY_ID) | 채번 컴포넌트 |
| TrsmUtil extends Thread | @TransactionalEventListener + @Async + Spring Mail |
| 병렬 배열 파라미터 | JSON DTO |
| @SessionAttributes | 제거 |

## 부록 B. 소스 분석 체크리스트 (본 프로그램 결과)

| 점검 항목 | 결과 |
|---|---|
| extends EgovAbstractServiceImpl (간접) | 7건 (OathPlan 계열 ServiceImpl) |
| EgovIdGnrService | 간접 2종 (결재 SI_, 첨부 UI_) |
| EgovMap | 콜백 파라미터, 5개 Mapper trsmTargetList, XML resultType |
| `${` | 0건 |
| ROWNUM / DECODE / (+) / CONNECT BY | 0건 |
| LISTAGG / NVL / TO_CHAR / TO_DATE / SYSDATE / `DELETE 테이블` | 있음 |
| Thread 직접 사용 | TrsmUtil.start() (OathPlanServiceImpl.java:L102-104) |
| @Scheduled / Quartz | 없음 |

## 부록 C. 전환 작업 단계 (본 프로그램)

1. 결재 공통 TO-BE 인터페이스 확정(콜백·요청 DTO) 후 착수
2. Plan DTO/Validation, Mapper 정리(결함 수정, 미사용 제거, 채번 교체)
3. OathPlanService 재작성(단일 트랜잭션, 대상구분 전략 분리)
4. 결재 콜백 구현(COM_011→COM_024 매핑) + 커밋 후 알림 이벤트
5. REST Controller, 권한 매핑, 비교·통합 테스트
