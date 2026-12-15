# CprsPlan 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 3개)

화면-프로그램 매핑서 3장 No.24. `CprsPlanController`(`/cprs/plan/*`)는 내부통제 점검 > 내부통제 실태평가의 **평가 계획**을 관리합니다. CPW_010301은 진입 화면입니다. CPW_010302(검토)는 계획의 제출기간 연장·보고완료 상태 변경 AJAX를 호출하고 계획 정보 JSP를 include합니다. CPW_010303(결과보고)은 계획 선택 팝업과 계획 상세 팝업을 엽니다. 매핑서 목록에는 없지만 현업 메뉴 CPS_010501(실태평가 수행)도 CprsPlanService를 서비스 수준에서 호출하고 같은 include JSP를 씁니다.

메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L22(CPW_010000 내부통제 점검), L45(CPW_010300 내부통제 실태평가), L46-48, L190(CPS_010501).

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_010301 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 계획 (L46) | 관리부서 CPW (MENU_TY_CD_ID=COM_005_002) | **진입** (메인 프로그램) | /cprs/plan/list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do (+ 공통 /sanctn/incSanctnLine.do, /sanctn/incSanctn.do, /file/fileUpload.do, /file/fileList.do, /goPagination.do) | blueit/cpms/WebContent/WEB-INF/jsp/cprs/plan/CprsPlanList.jsp:L31, L39, L83, L91 / CprsPlanRegist.jsp:L14-18, L55-57, L65-68, L163 / CprsPlanView.jsp:L7-9, L46-51 |
| CPW_010302 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 검토 (L47) | 관리부서 CPW | **호출(AJAX) + include** — 제출기간 연장, 보고완료(COM_024_006) 상태 변경, 계획 정보 표시 | /cprs/plan/ajaxUpdatePeriod.do, /cprs/plan/ajaxUpdateSttus.do (+ IncCprsPlanView.jsp include) | blueit/cpms/WebContent/WEB-INF/jsp/cprs/exc/CprsExcMngView.jsp:L12, L181, L197 / 서비스 직접 호출: blueit/cpms/src/main/java/com/tyli/cpms/cprs/exc/CprsExcMngServiceImpl.java:L27, L100 |
| CPW_010303 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 결과보고 (L48) | 관리부서 CPW | **팝업** — 보고완료 계획 선택, 계획 상세 보기 | /cprs/plan/popup/list.do, popup/search.do, popup/view.do | blueit/cpms/WebContent/WEB-INF/jsp/cprs/report/CprsReportRegist.jsp:L73, L78-81(fn_setPlanInfo) / CprsReportView.jsp:L58 / cprs/plan/CprsPlanPopupList.jsp:L24, L72-78 / CprsPlanPopupView.jsp:L8 |
| (참고) CPS_010501 | 내부통제 점검 > 내부통제 실태평가 > 내부통제실태평가 수행 (L190) | 현업 CPS (COM_005_003) | **include + 서비스 직접 호출** (URL 호출 없음) | 없음 | blueit/cpms/WebContent/WEB-INF/jsp/cprs/exc/CprsExcRegist.jsp:L68, CprsExcView.jsp:L77 / blueit/cpms/src/main/java/com/tyli/cpms/cprs/exc/CprsExcController.java:L25, L36 |

**데이터·코드 수준 공유** (URL이 아닌 방식으로 이 프로그램에 의존):

| 공유 대상 | 사용 프로그램 | 내용 | 출처 |
|---|---|---|---|
| CprsPlanVO 상속 | CprsExcVO(수행), CprsExcMngVO(검토, CprsExcVO 상속), CprsReportVO(결과보고) | 이 VO들이 CprsPlanVO를 상속하고 getCalBtn·getCnncParam·getSanctnSttusCdId를 다시 오버라이드 | blueit/cpms/src/main/java/com/tyli/cpms/cprs/exc/CprsExcVO.java:L5, L52, L60, L64 / CprsExcMngVO.java:L3 / blueit/cpms/src/main/java/com/tyli/cpms/cprs/report/CprsReportVO.java:L5, L14, L21, L27 |
| CprsPlanService.view | CprsExcController(CPS_010501) | 수행 상세의 `pvo`를 채움 | CprsExcController.java:L36 |
| CprsPlanService.trsmTargetArr | CprsExcMngServiceImpl(CPW_010302 독촉 알림) | srchPage=TS + deptIdArr로 지정 부서 담당자만 조회 후 CPW_229 알림 | CprsExcMngServiceImpl.java:L97-107 / blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cprs/plan/CprsPlanMapper.xml:L270-276 |
| CprsPlanService 주입만 | CprsExcMngController | 필드 주입만 있고 사용 없음 | blueit/cpms/src/main/java/com/tyli/cpms/cprs/exc/CprsExcMngController.java:L37 |
| TB_CPRS_PLAN | CprsExcMapper, CprsExcMngMapper, CprsReportMapper | 계획 테이블을 직접 조인 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cprs/exc/CprsExcMapper.xml:L26, L70 / CprsExcMngMapper.xml:L21, L56 / cprs/report/CprsReportMapper.xml:L20, L58 |
| TB_CPRS_EXC·TB_CPRS_EXC_CHKIEM·TB_CPRS_EXC_EVL_GRAD | CprsExc / CprsExcMng (수행·평가 결과) | 계획 저장 시 이 프로그램이 생성·**삭제** (6.2 copyAllItem/deleteAllItem) | CprsPlanMapper.xml:L141-151, L164-166 |
| TB_CPRS_CHKIEM(_DEPT) | CprsChkiem (CPW_010304 항목관리, 별개 프로그램) | 등록 화면에 CprsChkiemService.list 결과를 표시, 계획 저장 시 항목을 스냅샷 복사 | blueit/cpms/src/main/java/com/tyli/cpms/cprs/plan/CprsPlanController.java:L32-33, L54-56 / CprsPlanMapper.xml:L115-129 |
| TB_CPCA_TARGET_USER_MNG / TB_CPCA_TARGET_USER | 자율점검 담당자(cpca/targetuser, 별개 프로그램) | 알림 대상자를 **자율점검 담당자 테이블**에서 찾음 | CprsPlanMapper.xml:L261-265 |
| 결재 종류 CPW_00215 | 사내 결재 모듈(cosy/sanctn) | 결재 완료 시 CprsPlanServiceImpl.sanctnAfterCall을 리플렉션으로 호출 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L86 |

### 메뉴·파라미터별 동작 분기

| URL | 분기 조건 | 메뉴별 동작 | 출처 |
|---|---|---|---|
| popup/list.do, popup/search.do | 서버 고정 조건 | CPW_010303 전용. `srchSttusCdId=COM_024_006`(완료)를 **서버가 강제**해 보고완료된 계획만 표시. 진입 목록(CPW_010301)은 사용자가 고른 상태로 조회 | CprsPlanController.java:L104-125(L113) |
| popup/list.do vs popup/search.do | URL 접미어 | list → VO 초기화(addReference) 후 조회, search → 검색조건 유지 | CprsPlanController.java:L108-110 |
| ajaxUpdateSttus.do | 요청 sttusCdId | CPW_010302 "보고완료"가 COM_024_006을 보냄 → 이 값이 CPW_010303 팝업 노출 조건이 됨 (메뉴 간 상태값 연결). 서버는 값·현재 상태를 검증하지 않음 | CprsExcMngView.jsp:L196-197 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericController.java:L642-659 |
| ajaxUpdatePeriod.do | - | CPW_010302 제출기간 연장(시작·종료일만 수정) | CprsExcMngView.jsp:L180-181 / CprsPlanController.java:L84-101 |
| insert.do / update.do | 요청 sttusCdId | CPW_010301 등록 화면: 임시저장 COM_024_001, 결재상신 COM_024_003. 상신이면 결재선 확인(sanctnCheck) 후 결재 데이터 생성 | CprsPlanRegist.jsp:L66-67, L128-163 |
| view.do vs popup/view.do vs include | 모델 이름 | view.do는 `cprsPlanVO`+`clist`, popup/view.do와 include JSP는 `pvo`를 씀. include를 쓰는 CprsExcMngController·CprsExcController가 `pvo`를 각자 채움 | CprsPlanController.java:L39-43, L127-144 / IncCprsPlanView.jsp:L14-30 / CprsExcController.java:L36 |
| 수정·삭제 버튼 | VO.getCalBtn | 상태 003(진행)·005(제출중)·006(완료)이면 버튼 숨김 (화면 제어만) | blueit/cpms/src/main/java/com/tyli/cpms/cprs/plan/CprsPlanVO.java:L37-43 / CprsPlanView.jsp:L48-51 |
| trsmTargetList | srchPage == "TS" && deptIdArr | 결재 완료 알림(CPW_230)은 전체 수행부서 담당자, CPW_010302 독촉(CPW_229)은 지정 부서 담당자만 | CprsPlanMapper.xml:L258-277 / CprsExcMngServiceImpl.java:L97-107 |

### 계획 상태 흐름 (COM_024, 결재 COM_011 연동)

| 단계 | 상태 | 발생 위치 | 후속 처리 | 출처 |
|---|---|---|---|---|
| 임시저장 | COM_024_001 작성 | CPW_010301 insert/update | 결재 데이터 COM_011_001(작성)로 저장 | CprsPlanRegist.jsp:L66 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L166 |
| 결재상신 | COM_024_003 진행 | CPW_010301 insert/update | 결재 COM_011_003. 결재자 1명이면 즉시 COM_011_005 → sanctnAfterCall | CprsPlanRegist.jsp:L67 / SanctnServiceImpl.java:L170-182, L201-203 |
| 결재 진행·반려·완료 | COM_024_00x ← COM_011_00x 1:1 | 결재함(공통 결재 모듈) | sanctnAfterCall이 상태 매핑 후 updateSttus, **완료면 CPW_230 알림** | blueit/cpms/src/main/java/com/tyli/cpms/cprs/plan/CprsPlanServiceImpl.java:L97-131 |
| 제출중 | COM_024_005 | 결재 완료 | 현업(CPS_010501)이 평가 수행 | 코드명: blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_CODE.sql:L209-214 |
| 완료 | COM_024_006 | CPW_010302 보고완료 (ajaxUpdateSttus) | CPW_010303 결과보고에서 선택 가능 | CprsExcMngView.jsp:L197 / CprsPlanController.java:L113 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인` (같은 파일 반복 시 파일명:L라인) |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요"로 표기 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CprsPlanController (사용 메뉴 3개) / 프로그램: CprsPlan (CprsPlanController, CprsPlanService, CprsPlanServiceImpl, CprsPlanMapper, CprsPlanVO, CprsPlanMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 이 프로그램 JSP 6개 + 이 프로그램을 호출·include하는 외부 JSP 5개(CprsExcMngView, CprsExcRegist, CprsExcView, CprsReportRegist, CprsReportView)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CprsPlanController(153줄), CprsPlanService(21줄), CprsPlanServiceImpl(134줄), CprsPlanMapper(24줄), CprsPlanVO(226줄), CprsPlanMapper.xml(279줄, SQL 11개 + selectKey 1개), 검증 규칙 validator/cprs/plan/CprsPlan.xml, JSP 6개(CprsPlanList/Regist/View/PopupList/PopupView, IncCprsPlanView) |
| 제외 범위 | 공통 베이스(GenericController/GenericServiceImpl), 결재 공통(cosy/sanctn), 첨부(cocm/file), 알림(TrsmUtil), CprsChkiem·CprsExc·CprsExcMng·CprsReport(별개 프로그램, 의존 관계만 기록) |
| 전환 원칙 | 업무 로직(계획 CRUD, 항목·부서 스냅샷 복사, 결재 연동 상태 변경, 결재 완료 알림)은 유지하고 프레임워크·설정·라이브러리만 전환 / eGov 의존 제거 / 3개 메뉴(+CPS_010501)가 같이 쓰는 API는 메뉴 공통으로 설계 |
| 전제 조건 | DB 스키마(TB_CPRS_PLAN, TB_CPRS_PLAN_CHKIEM, TB_CPRS_PLAN_CHKIEM_DEPT, TB_CPRS_EXC 등) 변경 없음, 운영 Oracle DB 그대로 사용 |
| 제약 사항 | 결재 종류 CPW_00215의 STTUS_CLASS_NM='CprsPlanServiceImpl'·STTUS_METHOD_NM='sanctnAfterCall'(INSERT_CPSOL_BASIS.sql:L86)을 TO-BE 빈 이름·메서드와 맞춰야 함. 검토·결과보고·수행 화면이 이 프로그램 API를 함께 쓰므로 응답 구조 변경 시 4개 화면 동시 회귀 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 CPMS |
| TO-BE | 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 실태평가 계획(PLAN) | 평가 기간·제목을 정하고 평가 항목·대상 부서를 스냅샷으로 고정하는 단위. PLAN_ID 'RPI_n' |
| 평가 항목(CHKIEM) | 4단계 트리(1 평가부문 / 2 평가항목 / 3 체크항목 / 4 상세항목). 원본 TB_CPRS_CHKIEM → 계획 사본 TB_CPRS_PLAN_CHKIEM |
| 수행(EXC) | 부서별 평가 수행 건. 계획 저장 시 TB_CPRS_EXC에 수행부서 행을 생성 |
| 결재(SANCTN) | 사내 결재 모듈(com.tyli.cpms.cosy.sanctn). 결재 종류 CPW_00215 '내부통제 실태평가 계획 보고' |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 출처: blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CprsPlanController.java:L5-6, CprsPlanServiceImpl.java:L5 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ (mybatis-spring-boot-starter) | 변경 | PL/SQL 익명 블록 2개 포함 |
| 뷰 | JSP + Tiles3 (tilessub / tilespopup) | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션 + Spring Security(egov-security), session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | @SessionAttributes(types=CprsPlanVO.class)로 VO를 세션에 보관 (CprsPlanController.java:L29). SessionStatus.setComplete 호출 없음 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cprs.plan | 실태평가 계획 | 5 (Controller, Service, ServiceImpl, Mapper, VO) | blueit/cpms/src/main/java/com/tyli/cpms/cprs/plan/ |
| com.tyli.cpms.cprs.chkiem | 평가 항목 원본 (별개 프로그램) | CprsChkiemService 주입 | CprsPlanController.java:L21-22, L32-33 |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | GenericController/GenericServiceImpl/GenericMapper | 상속 대상 |
| com.tyli.cpms.cosy.sanctn | 사내 결재 모듈 | GenericServiceImpl이 SanctnService 주입 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L38-39 |
| sqlmap/mappers/oracle/cprs/plan | MyBatis XML | 1 | CprsPlanMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 558줄 | |
| Controller 수 / URL 수 | 1 / 직접 선언 6개(regist·modify 오버라이드, ajaxUpdatePeriod, popup/list·popup/search, popup/view) + 상속 URL 26개 | 화면 실사용 URL 13개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 11 (select 4, insert 2, update 3, delete 2) + selectKey 1 | MyBatis. 그중 2개는 PL/SQL BEGIN~END 블록 |
| Spring 설정 XML 수 | 0 (프로그램 전용 없음) | 공통 설정 사용 |
| JSP 수 | 6 | 외부 호출·include JSP 5개 별도 |
| 배치 Job 수 | 0 | |
| 외부 라이브러리 수 | 0 (프로그램 전용 없음) | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 자체 업무 예외 | - | 대체 | CprsPlanController.java:L24-25, CprsPlanServiceImpl.java:L11-12 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | org.apache.ibatis.annotations.Mapper, DTO | Boot 관리 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cprs/plan/CprsPlanMapper.java:L7-8, L10 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds/PageList | PageHelper 또는 OFFSET/FETCH | 최신 | 대체 | popupList에서 getPageBounds 사용 (CprsPlanController.java:L114) |
| 4 | Apache Tiles 3 | 미확인 | 뷰 레이아웃 | - | - | 제거 | |
| 5 | commons-validator (springmodules) | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cprs/plan/CprsPlan.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper 또는 직접 페이징 | 공통 기준선 |
| commons-validator 기반 egov 검증 | 미확인 | Jakarta 미지원 | Bean Validation | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램이 직접 쓰는 비공개 jar 없음 (CAS 라이선스·ClipReport는 시스템 공통) | - | - | 공통 문서에서 처리 |

## 4. 설정 분석

### 4.1 web.xml 분석

공통 기준선과 같습니다(encodingFilter, HTMLTagFilter, DispatcherServlet *.do, springSecurityFilterChain). 이 프로그램과 관련된 부분만 적습니다.

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do 요청 파라미터 태그 치환 → planSj·planCn 저장값에 영향 | 출력 이스케이프로 전환 여부 결정 | blueit/cpms/WebContent/WEB-INF/web.xml:L51 |
| Servlet | DispatcherServlet | - | *.do | REST URL 정책 | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `com.tyli.cpms..*Impl.*` | CprsPlanServiceImpl 전 메서드 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-27, L37-38 |
| context-idgen.xml | sanctnIdGnrService (EgovTableIdGnrServiceImpl) | 결재 ID 채번 (결재상신 시) | 결재 모듈 문서에서 처리 | 대체 | blueit/cpms/src/main/resources/spring/context-idgen.xml:L22-25 |
| context-properties.xml | sanctnLogicAt ← Globals.SanctnLogicAt | 결재 진행/완료 문서 수정·삭제 차단 스위치 | @ConfigurationProperties | 대체 | blueit/cpms/src/main/resources/spring/context-properties.xml:L25 |
| dispatcher-servlet.xml | jsonView, TilesViewResolver | ajax* 응답, 화면 | @RestController | 변경 | 공통 기준선 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 (민감정보는 마스킹) | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| globals.properties | Globals.SanctnLogicAt | N | **N이면 결재 진행·완료 문서도 수정·삭제 허용** (SanctnServiceImpl.java:L114-121 검사 생략) | application.yml | blueit/cpms/src/main/resources/egovProps/globals.properties:L86. 이 프로그램의 서버측 수정 차단이 사실상 없음(8.1) |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 클래스 수 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| EgovAbstractServiceImpl (GenericServiceImpl 경유) | 상속 | 1 (CprsPlanServiceImpl) | 서비스 공통 | 상속 제거, @Service | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | 1 (CprsPlanMapper.java:L10) | Mapper 스캔 | @Mapper(MyBatis) + @MapperScan | 하 |
| EgovMap | 반환 타입 | 3 (Service L13·L16, Mapper L18·L20, ServiceImpl sanctnAfterCall 인자) | 점검항목·알림대상 목록, 결재 콜백 인자 | 전용 DTO (ChkiemTreeItem, 결재 콜백 DTO) | 중 |
| BaseException / EgovBizException | throws·catch | 4 | 예외 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMessageSource (상속 필드) | 사용 | 1 | 성공·실패 메시지, 팝업 제목(cpw.rs.plan.popup.info, cpw.rs.plan.stitle) | MessageSource | 하 |
| EgovPropertyService (결재 모듈 경유) | 간접 | - | sanctnLogicAt | @ConfigurationProperties | 하 |
| EgovTableIdGnrServiceImpl (결재 모듈 경유) | 간접 | - | 결재 ID | DB 시퀀스 | 중 |
| EgovRequestMappingHandlerAdapter / AnnotationCommandMapArgumentResolver | 설정 | 공통 | 바인딩 | Boot 기본 | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn (사내 개발) | Y | 결재상신·결재선(incSanctnLine), 결재 현황(incSanctn), 사후 콜백 | 10장 | CprsPlanRegist.jsp:L14-18, CprsPlanView.jsp:L7-9 |
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y | UNITY_ID 저장·삭제 (comFile S/D) | 공통 업로드 API | GenericServiceImpl.java:L112, L143 |
| 알림 | com.tyli.cpms.cosy.util.TrsmUtil (Thread) | Y | 결재 완료 시 CPW_230 | 공통 알림 서비스(@Async, 커밋 후) | CprsPlanServiceImpl.java:L67-79 |
| 공통코드 태그 | ct:comm | Y | 상태(COM_024) 검색 | 코드 API | CprsPlanList.jsp:L16 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 공통 기준선 |
| 계획 프로그램 공통화 | 계획 4종(CpcaPlan·CprsPlan·CpauPlan·CpccPlan) 공통 베이스 도입 / 개별 유지 | 15.3 근거 참조, 미결 | 구조 유사도 비교 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 | Hikari | 공통 기준선. 이 프로그램 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cprs/plan/CprsPlanMapper.xml | MyBatis | CprsPlanMapper | 11 + selectKey 1 | PL/SQL 익명 블록, CONNECT BY/START WITH/ORDER SIBLINGS BY, XMLAGG/XMLELEMENT, ROWNUM, COUNT() OVER, 다중 컬럼 IN, NVL, SYSDATE, TO_CHAR/TO_DATE | MyBatis 유지, PL/SQL 블록은 개별 문장 + @Transactional로 분리 | 상 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cprs/plan/CprsPlanMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 경로 | Oracle 종속·주의 | 출처 |
|---|---|---|---|---|---|
| list | select | TB_CPRS_PLAN, TB_COSY_CODE, TB_COSY_PSN_USER, TB_CPRS_PLAN_CHKIEM_DEPT, TB_CPRS_RESULT_REPORT | list/search, popup/list·search | `SELECT DISTINCT COUNT(DEPT_ID) OVER(PARTITION BY ...)`로 부서 수 계산(비직관적, 결과 확인 필요), REPORT_AT 서브쿼리, TO_CHAR(TO_DATE()) | CprsPlanMapper.xml:L5-44 (L19, L20-23) |
| view | select | TB_CPRS_PLAN, TB_COSY_CODE | view, modify, popup/view, CprsExcController | - | L46-63 |
| insert | insert | TB_CPRS_PLAN | insert.do | selectKey `'RPI_'||NVL(MAX(TO_NUMBER(SUBSTR(PLAN_ID,5))),0)+1` (6.4) | L65-74 |
| update | update | TB_CPRS_PLAN | update.do | SANCTN_ID·STTUS_CD_ID까지 요청값으로 덮어씀 | L76-89 |
| delete | delete | TB_CPRS_PLAN | delete.do | 하위 테이블은 deleteAllItem이 먼저 삭제 | L91-94 |
| updateSttus | update | TB_CPRS_PLAN | ajaxUpdateSttus.do(CPW_010302), updateSttus.do(미사용), sanctnAfterCall | 상태값 검증 없음 | L97-101 |
| updatePeriod | update | TB_CPRS_PLAN | ajaxUpdatePeriod.do(CPW_010302) | - | L104-109 |
| copyAllItem | insert (PL/SQL BEGIN…END) | TB_CPRS_PLAN_CHKIEM, TB_CPRS_PLAN_CHKIEM_DEPT, TB_CPRS_EXC ← TB_CPRS_CHKIEM, TB_CPRS_CHKIEM_DEPT, TB_COSY_PSN_DEPT_HIST | insert/update 후처리 (comSavePlan) | **하위 항목 스냅샷 복사**: ① 사용 중(USE_AT='Y')이고 현재 부서가 매핑된 항목을 시작점으로 `CONNECT BY PRIOR UPPER_CHKIEM_ID = CHKIEM_ID` 상위 경로까지 복사 ② 항목-부서 복사 ③ 현재 유효 부서(HIST_ENDDE='99991231', STTUS_CD_ID='COM_001_001')로 수행부서 생성. 요청의 chkiemIdArr·deptIdArr는 쓰지 않음(항상 전체 복사) | L112-154 |
| deleteAllItem | delete (PL/SQL BEGIN…END) | TB_CPRS_PLAN_CHKIEM, TB_CPRS_PLAN_CHKIEM_DEPT, TB_CPRS_EXC, **TB_CPRS_EXC_CHKIEM, TB_CPRS_EXC_EVL_GRAD** | update 전처리, delete | 수행·평가등급 결과까지 삭제 (15.1 RSK-004) | L157-169 |
| listChkiem | select | TB_CPRS_PLAN_CHKIEM, TB_CPRS_PLAN_CHKIEM_DEPT, TB_COSY_PSN_DEPT | view/modify 이후 addViewReference(clist), popup/view | 2중 CONNECT BY + ORDER SIBLINGS BY, XMLAGG 부서명 합치기, `ROWNUM = 1` 대표 부서, 4단 셀프조인 | L172-255 |
| trsmTargetList | select | TB_CPRS_EXC, **TB_CPCA_TARGET_USER_MNG, TB_CPCA_TARGET_USER**, TB_COSY_PSN_USER | trsmTargetArr ← sendTrsm(결재 완료), CprsExcMngServiceImpl(독촉) | `(1, TM.TARGET_DEPT_ID) IN ((1,#{item}),...)` 다중 컬럼 IN(1000건 제한 회피 관용구) | L258-277 |

상속 URL 대비 누락 SQL id: `save`, `duplchk` 없음 → save.do, ajaxSave.do, ajaxDuplChk.do 호출 시 MyBatis BindingException(화면 미사용). 출처: GenericMapper.java:L17-19, GenericServiceImpl.java:L90-107.

`${}` 사용: **0건** (CprsPlanMapper.xml 전수 검색). SQL Injection 위험 위치 없음.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception + pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | CprsPlanServiceImpl 전체, GenericServiceImpl @Transactional도 중복 | @Transactional(rollbackFor=Exception.class) | context-transaction.xml:L26, L37 / GenericServiceImpl.java:L26 |
| insert 순서 | super.insert(첨부→결재ID→INSERT→결재 저장/1인 결재면 사후 콜백) → copyAllItem | 한 트랜잭션 | 순서 재설계: **항목 복사 후 결재 저장** | CprsPlanServiceImpl.java:L25-30. 1인 결재 완료 시 sanctnAfterCall→sendTrsm이 copyAllItem 전에 실행되어 TB_CPRS_EXC가 비어 알림 대상 0명 (결함 의심, 15.1 RSK-006) |
| update 순서 | deleteAllItem → copyAllItem → super.update(첨부·결재·UPDATE) | 한 트랜잭션 | 동일 순서 유지 + 상태 검증 선행 | CprsPlanServiceImpl.java:L33-38 |
| 알림 스레드 | TrsmUtil.start()는 트랜잭션과 무관한 별도 스레드 | sendTrsm | 커밋 후 발송(@TransactionalEventListener AFTER_COMMIT) | CprsPlanServiceImpl.java:L73-77 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L43, L68 |
| 결재 콜백 | SanctnServiceImpl.sanctnProcsAfter가 리플렉션으로 sanctnAfterCall 호출 (결재 모듈 트랜잭션 안) | sanctnAfterCall | 결재 이벤트 → 계획 서비스 인터페이스 호출 | SanctnServiceImpl.java:L667-712 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 계획 ID (PLAN_ID) | selectKey `'RPI_'||(MAX(숫자부)+1)` | TB_CPRS_PLAN | DB 시퀀스(SEQ_CPRS_PLAN) + 'RPI_' 접두. 동시 등록 시 PK 충돌 가능 |
| 결재 ID (SANCTN_ID) | sanctnIdGnrService(EgovTableIdGnr) — 결재상신·임시저장 모두 sanctnVriablNm 있으면 채번 | 결재 모듈 테이블 | 결재 모듈 문서 기준 |
| 첨부 묶음 ID (UNITY_ID) | FileService.comFile | 첨부 테이블 | 공통 첨부 API |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CprsPlanController | /cprs/plan/list.do, search.do (상속) | GET/POST | String(뷰) | tilessub/cprs/plan/CprsPlanList | CPW_010301 | GET /api/cprs/plans?ym=&status=&srchTy=&q=&page= | 변경 | GenericController.java:L143-164 / CprsPlanList.jsp:L31, L91 |
| CprsPlanController | /cprs/plan/view.do (상속) | POST | String(뷰) | CprsPlanView + clist(listChkiem) | CPW_010301 | GET /api/cprs/plans/{planId} (+ /items) | 변경 | GenericController.java:L203-218, CprsPlanController.java:L39-43 |
| CprsPlanController | /cprs/plan/regist.do (오버라이드) | POST | String(뷰) | CprsPlanRegist + clist(**원본 항목** CprsChkiemService.list, srchUseAt=Y) | CPW_010301 | GET /api/cprs/chkiems?useAt=Y (항목관리 API 재사용) | 변경 | CprsPlanController.java:L46-59 |
| CprsPlanController | /cprs/plan/modify.do (오버라이드) | POST | String(뷰) | CprsPlanRegist + clist(원본 항목) — 계획 사본이 아니라 현재 원본을 표시 | CPW_010301 | GET /api/cprs/plans/{id} + 원본 항목 API | 변경 | CprsPlanController.java:L62-81 |
| CprsPlanController | /cprs/plan/insert.do (상속, ServiceImpl 오버라이드) | POST multipart | ModelAndView(Redirect) | → view.do + Flash | CPW_010301 | POST /api/cprs/plans (multipart 또는 첨부 선업로드) | 변경 | GenericController.java:L308-332 / CprsPlanServiceImpl.java:L25-30 |
| CprsPlanController | /cprs/plan/update.do (상속, ServiceImpl 오버라이드) | POST multipart | ModelAndView(Redirect) | → view.do | CPW_010301 | PUT /api/cprs/plans/{id} | 변경 | GenericController.java:L343-367 / CprsPlanServiceImpl.java:L33-38 |
| CprsPlanController | /cprs/plan/delete.do (상속, ServiceImpl 오버라이드) | POST | ModelAndView(Redirect) | → list.do | CPW_010301 (View·Regist) | DELETE /api/cprs/plans/{id} | 변경 | GenericController.java:L407-424 / CprsPlanServiceImpl.java:L42-45 / CprsPlanRegist.jsp:L68, CprsPlanView.jsp:L50 |
| CprsPlanController | /cprs/plan/ajaxUpdatePeriod.do (추가) | POST(AJAX) | ModelAndView(jsonView) | {resultCd, message} | **CPW_010302** | PATCH /api/cprs/plans/{id}/period | 변경 | CprsPlanController.java:L84-101 / CprsExcMngView.jsp:L181 |
| CprsPlanController | /cprs/plan/ajaxUpdateSttus.do (상속) | POST(AJAX) | ModelAndView(jsonView) | {resultCd, message} | **CPW_010302** (보고완료) | PATCH /api/cprs/plans/{id}/status (허용 전이만: 005→006) | 변경 | GenericController.java:L642-659 / CprsExcMngView.jsp:L197 |
| CprsPlanController | /cprs/plan/popup/list.do, popup/search.do (추가) | POST | String(뷰) | tilespopup/cprs/plan/CprsPlanPopupList, 상태 COM_024_006 고정 | **CPW_010303** | GET /api/cprs/plans?status=COM_024_006 (같은 목록 API) | 변경 | CprsPlanController.java:L104-125 / CprsReportRegist.jsp:L73 |
| CprsPlanController | /cprs/plan/popup/view.do (추가) | POST | String(뷰) | tilespopup/cprs/plan/CprsPlanPopupView (pvo + clist) | **CPW_010303** | GET /api/cprs/plans/{id} (같은 상세 API) | 변경 | CprsPlanController.java:L127-144 / CprsReportView.jsp:L58 |
| (공통) SanctnController | /sanctn/incSanctnLine.do, /sanctn/incSanctn.do | c:import | 뷰 조각 | 결재선 입력·결재 현황 | CPW_010301 | 결재 모듈 API | 변경 | CprsPlanRegist.jsp:L14, CprsPlanView.jsp:L7 |

상속되지만 화면이 쓰지 않는 URL: listAll/searchAll, save(SQL 없음 → 실패), updateSttus.do, ajaxDuplChk(SQL 없음 → 실패), ajaxList, ajaxListAll, ajaxView, ajaxSave(실패), ajaxInsert, ajaxUpdate, ajaxDelete, exceldown(빈 구현), exceldownJxls, exceldownJsp(엑셀 JSP 없음). 그중 ajaxInsert·ajaxUpdate·ajaxDelete는 **실제 동작하는 쓰기 URL**인데 권한 자원 미등록 → TO-BE에서 제거 (REQ-WEB-002). 출처: GenericController.java:L174-755.

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cprs/plan/{동작}.do, 팝업은 /popup/* 별도 | /api/cprs/plans 하나로 통합하고 메뉴 차이는 조회 조건(status)으로만 표현 (REQ-WEB-001) |
| 요청 파라미터 | @ModelAttribute VO + @SessionAttributes | JSON DTO, planId는 경로 변수 |
| 응답 형식 | Tiles 뷰 / jsonView {resultCd, message} | 공통 응답 {code, message, data} |
| 오류 응답 | 예외를 로그 후 삼키고 빈 목록·FAILURE 반환 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds(pageNo, pageUnit, sortString) | page, size, sort (sortString 화이트리스트) |
| 날짜·숫자 형식 | 화면 'YYYY-MM(-DD)' ↔ DB 'YYYYMM(DD)' REPLACE 변환 | LocalDate/YearMonth DTO, DB 변환은 Mapper에서 |
| 기존 URL 호환 | - | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 메뉴·세션 처리(공통) | *.do | 공통 문서 | dispatcher-servlet.xml:L40 |
| @InitBinder DISALLOWED_FIELDS | WebDataBinder | **빈 배열** → suserId·sttusCdId·sanctnId 등 모든 필드 바인딩 허용 | /cprs/plan/* | DTO에 허용 필드만 선언, 사용자 ID는 서버 주입 | CprsPlanController.java:L146-151 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| Controller에서 EgovBizException/Exception을 잡아 로그 후 FAILURE 메시지 또는 빈 화면 | CprsPlanController.java:L75-79, L93-97, L117-121, L136-140 | @RestControllerAdvice + 업무 예외 코드 |
| sanctnAfterCall은 BaseException으로 감싸 재던짐 → 결재 처리 전체 롤백 | CprsPlanServiceImpl.java:L127-131 | 결재 이벤트 처리 실패 정책 결정 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | 등록 폼 multipart + /file/fileUpload.do include, 저장 시 fileService.comFile(request, entity, "S")로 UNITY_ID 설정 | 공통 FileService 기준(확인 필요) | 공통 업로드 API로 선업로드 후 unityId 전달 (CprsPlanRegist.jsp:L7, L55-57 / GenericServiceImpl.java:L112) |
| 첨부 삭제 | delete 시 comFile(…, "D") | - | 계획 삭제 시 첨부 삭제 유지 (GenericServiceImpl.java:L143) |
| 첨부 조회 | /file/fileList.do (팝업·include는 pfileDelAt=N) | - | 공통 첨부 목록 API (IncCprsPlanView.jsp:L29-32) |
| 엑셀 | 없음 (exceldown 상속 URL은 빈 구현) | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 정책 따름 |
| 인증 전달 방식 | 공통 정책 따름 (세션 유지 시 @SessionAttributes 의존 제거) |
| CSRF | 쓰기 API(POST/PUT/PATCH/DELETE) CSRF 토큰 적용. AS-IS는 메서드 제한 없음(@RequestMapping method 미지정) |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | 등록됨 CPW_010301_01~12 (list, search, view, regist, modify, insert, update, delete, ajaxUpdateSttus, ajaxUpdatePeriod, popup/list, popup/search, 모두 SECU_AT='Y'). **미등록**: popup/view.do(CPW_010303 사용), 상속 ajax*·save 등 | 화면이 쓰는 API 전부 등록, 미사용 URL 제거 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L880-891 |
| 메뉴-자원 매핑 | CPW_010301 ← _01~_10, CPW_010302 ← _10(ajaxUpdatePeriod)만, CPW_010303 ← _11·_12(popup). **_09(ajaxUpdateSttus)는 CPW_010301에만** 매핑인데 실제 호출은 CPW_010302 | ajaxUpdateSttus 권한을 CPW_010302에 매핑 (REQ-SEC-001) | INSERT_CPSOL_MENU.sql:L2255-2264, L2282, L2292-2293 / CprsExcMngView.jsp:L197 |
| 권한 판정 방식 | egov-security sqlRolesAndUrl: SECU_AT='Y' 자원은 `RSC_PTTRN.*` 패턴에 'ROLE_'(빈 역할) + TB_COSY_AUTH_MENU_RSC 역할을 부여 | DB 기반 AuthorizationManager | blueit/cpms/src/main/resources/spring/context-security.xml:L106-134 |
| 역할 | CPW_(COM_005_002) 메뉴 3개 모두 ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT. 세 메뉴의 역할이 같아서 매핑 누락이 지금은 드러나지 않음 | 메뉴별 권한 분리 시 매핑 보완 필수 | INSERT_CPSOL_MENU.sql:L3112-3119, L3134-3143 |
| 미등록 URL 처리 | popup/view.do가 운영에서 동작한다면 미등록 URL은 권한 검사 없이 허용되는 구조 (확인 필요) | 기본 거부 | context-security.xml:L106-134 |
| 세션 사용자 | RGS/UPD_USER_ID = VO 필드 suserId(CommonVO 초기값 CommonUtil.getUserId()). DISALLOWED_FIELDS가 빈 배열이라 요청 파라미터 suserId로 덮어쓸 수 있음 (확인 필요: 공통 필터에서 제거 여부) | 서버에서 SecurityContext 사용자 주입 | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126 / CprsPlanMapper.xml:L72, L87 / CprsPlanController.java:L146-151 |
| 상태별 수정 제한 | 화면 제어만: getCalBtn이 003/005/006이면 수정·삭제 버튼 숨김. 서버는 결재 모듈 검사(sanctnLogicAt≠N일 때 결재 진행·완료 문서 저장·삭제 차단)에 의존하는데 **Globals.SanctnLogicAt=N**이라 검사 생략 → update.do/delete.do 직접 호출 시 제출중·완료 계획도 수정·삭제 가능 | 서버 상태 검증(001·002·004만 수정·삭제) (REQ-SEC-002) | CprsPlanVO.java:L37-43 / SanctnServiceImpl.java:L113-121 / globals.properties:L86 |
| 상태 변경 API | ajaxUpdateSttus는 임의 sttusCdId를 그대로 UPDATE (예: 완료→작성 되돌리기 가능) | 허용 전이만 처리 | GenericController.java:L642-659, CprsPlanMapper.xml:L97-101 |
| 데이터 권한 | 없음 (관리부서 역할이면 전체 계획) | 동일 (요건 확인) | |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] DISALLOWED_FIELDS 빈 배열 → suserId·sttusCdId·sanctnId 바인딩 (8.1)
- [ ] 서버측 상태 검증 없음 (update/delete/ajaxUpdateSttus)
- [ ] 미사용 상속 쓰기 URL(ajaxInsert/ajaxUpdate/ajaxDelete) 차단
- [ ] 미등록 URL(popup/view.do) 권한
- [ ] CSRF: 메서드 미지정
- [ ] XSS: planSj는 c:out, 팝업 선택 시 clearXSS(CprsReportRegist.jsp:L80). 평가기준(chkiemEvlStdrCn)은 crlfToBr + escapeXml=false 출력(CprsPlanRegist.jsp:L107, CprsPlanView.jsp:L90) → 원본 항목 입력값 이스케이프 여부 확인 필요

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cprs/plan 패키지에 배치 Controller·@Scheduled·Quartz 없음 (CpcaPlan의 CpcaPlanBatchController 같은 월별 자동 생성 없음) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cprs/plan/ 전수 확인 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사내 결재 (CPW_00215) | 결재 모듈 cosy/sanctn (내부) | 송수신 | 메서드 호출 + 리플렉션 콜백 | ① 등록 화면 incSanctnLine(psanctnKndId=CPW_00215, psanctnSjNm=planSj)이 hidden(sanctnKndId, sanctnSjNm, sanctnSttusNm=sanctnSttusCdId, sanctnCnncNm=cnncParam, sanctnVriablNm=sanctnId) 생성 ② GenericServiceImpl.insert/update가 getSanctnId(결재 ID 채번) → mapper → comSanctn("S")로 결재 저장(제목=planSj, 연결 파라미터=`planId=…`, 상신 여부=getSanctnSttusCdId()=상태 003) ③ 결재자 1명이면 즉시 완료 처리 ④ 결재 완료·반려 등 상태 변경 시 sanctnProcsAfter가 TB_COSY_SANCTN_KND(STTUS_CLASS_NM=CprsPlanServiceImpl, STTUS_METHOD_NM=sanctnAfterCall)를 보고 빈 이름 `cprsPlanServiceImpl`의 메서드를 리플렉션 호출 ⑤ delete 시 comSanctn("D")로 결재 데이터 삭제 | 이벤트 | 결재 모듈을 인터페이스(SanctnCallback)로 바꾸고 계획 서비스가 구현. 빈 이름·메서드명 문자열 의존 제거 (REQ-INT-001) | CprsPlanRegist.jsp:L14-18 / blueit/cpms/WebContent/WEB-INF/jsp/cosy/sanctn/IncSanctnLine.jsp:L7-12 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/ParamSanctnVO.java:L17, L29, L32 / GenericServiceImpl.java:L110-133, L142-146 / SanctnServiceImpl.java:L73-161, L164-204, L667-712 / CprsPlanVO.java:L46-55 / INSERT_CPSOL_BASIS.sql:L86 |
| 결재 완료 알림 (CPW_230) | 알림(메일 등) — TrsmUtil | 송신 | 별도 Thread | sanctnAfterCall에서 COM_011_005면 sendTrsm → trsmTargetList(수행부서의 **자율점검 담당자** TB_CPCA_TARGET_USER_MNG.APPN_AT='Y', 재직 COM_003_001) → TrsmUtil.setTrsm("CPW_230") | 이벤트 | 공통 알림 서비스, 커밋 후 발송 (REQ-INT-002) | CprsPlanServiceImpl.java:L67-79, L123-125 / CprsPlanMapper.xml:L258-277 / INSERT_CPSOL_BASIS.sql:L222, L374(링크 메뉴 CPS_010501) |
| 독촉 알림 (CPW_229) | 알림 | 송신 | Thread | CprsExcMngServiceImpl이 이 프로그램의 trsmTargetArr를 srchPage=TS로 호출 (CPW_010302 기능, 별개 프로그램) | 이벤트 | 공유 메서드로 유지 | CprsExcMngServiceImpl.java:L97-107 / INSERT_CPSOL_BASIS.sql:L221 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 라이브러리 | 공통(Log4j 계열, 확인 필요) | Logback |
| 예외 로그 | StringUtil.exceptionMsg로 로그 후 삼킴 (CprsPlanController.java:L76-78, L118-120) | 공통 예외 처리 |
| 알림 실패 | TrsmUtil.run에서 로그만 (TrsmUtil.java:L68-78) | 알림 이력·재시도 |
| 감사 로그 | 없음 (계획 상태 변경 이력 없음) | 상태 변경 이력 필요 여부 확인 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드·패키징·배포 | 공통 기준선 (Eclipse WAR) | 공통 결정 따름 | 이 프로그램 전용 설정 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 계획 저장(copyAllItem CONNECT BY 복사 포함) 응답 시간 | AS-IS 이하 | 운영 규모 항목·부서 데이터로 측정 |
| NF-002 | 성능 | 계획 상세 점검항목 트리(listChkiem 2중 CONNECT BY + XMLAGG) | AS-IS 이하 | SQL 실행계획 비교 |
| NF-003 | 정합성 | 계획 ID 동시 채번 충돌 없음 | 0건 | 동시 등록 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 계획 서비스(insert/update/delete 순서, 상태 검증), Mapper(@MybatisTest) | 주요 분기 |
| API 비교 테스트 | 목록·상세·팝업 목록(상태 006 고정)·기간 연장·상태 변경 | 데이터 일치 |
| SQL 결과 비교 | copyAllItem 결과(항목·항목부서·수행부서 건수), listChkiem 트리 순서 | 100% 일치 |
| 통합 테스트 | CPW_010301 등록→결재 완료→CPS_010501 수행→CPW_010302 보고완료→CPW_010303 계획 선택 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 계획 목록·상세 API를 메뉴 공통으로 설계한다. CPW_010303 팝업은 같은 목록 API에 status=COM_024_006 조건으로, CPW_010302·CPS_010501·결과보고 상세는 같은 상세 API로 처리한다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 화면이 쓰지 않는 상속 URL(save, ajaxSave, ajaxDuplChk, ajaxInsert, ajaxUpdate, ajaxDelete, listAll, exceldown*, updateSttus.do)을 TO-BE에서 제공하지 않는다 | 6.2, 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 제출기간 연장(PATCH period)과 보고완료(PATCH status)를 별도 API로 제공하고 기존 응답 의미(resultCd S/F)를 유지한다 | 7.1, 공유 현황 | TC-WEB-003 | |
| REQ-WEB-004 | @SessionAttributes 의존을 제거하고 planId를 경로로 받는다 | 2.2 | TC-WEB-004 | |
| REQ-SEC-001 | 메뉴별 권한을 분리한다: ajaxUpdatePeriod·ajaxUpdateSttus는 CPW_010301·CPW_010302, 팝업 목록·상세는 CPW_010301·CPW_010303에 허용. 현재 누락(CPW_010302의 상태 변경, popup/view 미등록)을 보완한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 수정·삭제는 상태 COM_024_001·002·004에서만 서버에서 허용하고, 상태 변경은 허용 전이(005→006 등)만 처리한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 등록·수정자 ID는 요청값이 아닌 인증 사용자로 저장한다 (DISALLOWED_FIELDS 빈 배열 문제 해소) | 7.3, 8.1 | TC-SEC-003 | |
| REQ-DAT-001 | CprsPlanMapper.xml SQL 11개를 MyBatis 3.5로 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | copyAllItem·deleteAllItem PL/SQL 블록을 개별 SQL로 나누고 한 트랜잭션에서 실행한다. 복사 범위(USE_AT='Y' + 현재 부서 매핑 항목 + 상위 경로, 유효 부서만 수행부서)는 유지한다 | 6.2, 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | 계획 ID를 DB 시퀀스로 채번하고 'RPI_' 형식을 유지한다 | 6.4 | TC-DAT-003 | |
| REQ-DAT-004 | 계획 수정 시 수행 결과(TB_CPRS_EXC_CHKIEM, TB_CPRS_EXC_EVL_GRAD)를 삭제하지 않도록 수정 가능 상태를 제한하거나 삭제 범위를 업무와 확정한다 | 6.2, 15.1 | TC-DAT-004 | |
| REQ-DAT-005 | insert 시 항목 복사를 결재 저장보다 먼저 실행해 1인 결재 완료 알림 대상이 비지 않게 한다 | 6.3 | TC-DAT-005 | |
| REQ-INT-001 | 결재 종류 CPW_00215 사후 처리를 인터페이스 기반 콜백으로 전환하고 COM_011→COM_024 상태 매핑을 유지한다 | 10 | TC-INT-001 | |
| REQ-INT-002 | 결재 완료 알림(CPW_230)은 트랜잭션 커밋 후 발송하고, 대상 조회(자율점검 담당자 테이블 사용)를 업무와 확인한다 | 10, 6.3 | TC-INT-002 | |
| REQ-EGV-001 | GenericController/GenericServiceImpl 상속, EgovMap, egov @Mapper, BaseException 의존을 제거한다 | 5.1 | TC-EGV-001 | |
| REQ-EGV-002 | CprsPlanVO 상속(CprsExcVO, CprsReportVO)을 메뉴별 DTO로 분리한다 | 공유 현황, 15.1 | TC-EGV-002 | |
| REQ-CFG-001 | 결재 수정 차단 스위치(Globals.SanctnLogicAt)를 TO-BE 설정으로 옮기고 운영값을 확정한다 | 4.3 | TC-CFG-001 | |
| REQ-NF-001 | 계획 저장·상세 응답 시간이 AS-IS 이하이다 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 ①** 상태값 COM_024_006이 메뉴 간 연결고리: CPW_010302가 ajaxUpdateSttus로 완료 처리 → CPW_010303 팝업이 006만 조회(Controller 하드코딩). 계획 메뉴 기준으로 상태 코드·전이를 바꾸면 결과보고에서 계획을 고를 수 없음 | 상 | 중 | 상태 전이를 API에 명시, 3개 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 ②** CprsPlanVO를 CprsExcVO·CprsReportVO가 상속하고 getCalBtn·getCnncParam·getSanctnSttusCdId를 오버라이드. 계획용으로 필드·기본값·검증을 바꾸면 수행(CPS_010501)·결과보고(CPW_010303)의 바인딩과 **결재 연결 파라미터**가 바뀜 | 상 | 중 | DTO 분리 (REQ-EGV-002) | |
| RSK-003 | **공유로 인한 변경 영향 ③** IncCprsPlanView.jsp를 CprsExcMngView·CprsExcRegist·CprsExcView·CprsPlanPopupView 4곳이 include하고 `pvo`를 각 Controller가 채움. 상세 응답 구조를 바꾸면 4개 화면 표시가 같이 바뀜 | 중 | 중 | 공통 상세 응답 고정 | |
| RSK-004 | **공유로 인한 변경 영향 ④** 계획 수정(update)이 deleteAllItem으로 수행·평가 결과(EXC, EXC_CHKIEM, EXC_EVL_GRAD)를 지우고 다시 만듦. 서버 상태 검증이 없고 SanctnLogicAt=N이라 제출중 계획을 수정하면 CPS_010501·CPW_010302의 평가 결과가 소실 | 상 | 중 | REQ-SEC-002, REQ-DAT-004 | |
| RSK-005 | **공유로 인한 변경 영향 ⑤** trsmTargetArr를 CprsExcMng(독촉)가 공유. 결재 완료 알림 대상 조건을 바꾸면 검토 메뉴 독촉 대상도 바뀜 | 중 | 중 | 공유 메서드 회귀 테스트 | |
| RSK-006 | insert에서 1인 결재 완료 시 알림이 항목·수행부서 복사 전에 실행되어 대상 0명 (결함 의심) | 중 | 중 | REQ-DAT-005 | |
| RSK-007 | ajaxUpdateSttus 권한 자원이 CPW_010301에만 매핑. TO-BE 메뉴별 권한 엄격 적용 시 CPW_010302 보고완료가 막힘 | 중 | 상 | REQ-SEC-001 | |
| RSK-008 | 결재 콜백이 빈 이름 문자열(CprsPlanServiceImpl)·메서드명 리플렉션에 의존 → TO-BE에서 클래스명 변경 시 결재 완료 후 상태 미반영 | 상 | 중 | REQ-INT-001 | |
| RSK-009 | 등록·수정 화면 clist는 **원본 항목 전체(USE_AT=Y)**를 보여 주지만 실제 복사는 부서가 매핑된 항목과 상위 경로만 → 화면 미리보기와 저장 결과 불일치 가능. 수정 화면도 계획 사본이 아닌 현재 원본을 표시 | 중 | 중 | 업무 확인 후 TO-BE 화면 정의 | |
| RSK-010 | 알림이 트랜잭션 커밋 전 별도 스레드로 발송 → 결재 처리 롤백 시에도 알림 발송 | 중 | 하 | REQ-INT-002 | |
| RSK-011 | 검증 규칙 CprsPlan.xml이 자율점검 메시지 키(cpw.ca.plan.*)를 사용 → 오류 메시지 문구가 다른 업무명으로 나올 수 있음 | 하 | 중 | TO-BE 메시지 키 정리 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 운영 Globals.SanctnLogicAt 값(소스 N)과 결재 진행·완료 계획 수정 허용 정책 | 4.3, 8.1 | 운영팀·업무 담당 | | 미결 | |
| 3 | 계획 수정 시 수행·평가 결과 삭제가 의도인지 | 6.2 | 업무 담당 | | 미결 | |
| 4 | 알림 대상을 자율점검 담당자(TB_CPCA_TARGET_USER_MNG)에서 찾는 것이 의도인지 (실태평가 전용 담당자 테이블 존재 여부) | 10 | 업무 담당 | | 미결 | |
| 5 | 미등록 URL(popup/view.do 등)에 대한 egov-security 기본 동작 | 8.1 | 운영팀 | | 미결 | |
| 6 | 운영 DB의 TB_COSY_MENU_RSC가 INSERT 스크립트와 같은지(CPW_010301_09의 CPW_010302 매핑 여부) | 8.1 | 운영팀 | | 미결 | |
| 7 | list SQL의 `DISTINCT COUNT(DEPT_ID) OVER(PARTITION BY PLAN_ID) … GROUP BY PLAN_ID, DEPT_ID` 부서 수 계산 결과 검증 | 6.2 | 개발팀 | | 미결 | |
| 8 | 계획 프로그램 4종 공통화 여부 (15.3) | 5.3 | 아키텍트 | | 미결 | |

### 15.3 계획 프로그램 공통화 판단 근거

같은 폴더의 CpcaPlan_pgm_request.md(내부통제 자율점검 계획, 다른 에이전트 작성)와 이 문서, CpauPlan·CpccPlan 문서를 비교했습니다. CpcaPlan 문서는 공통화 결론을 따로 적지 않았으므로 아래 비교는 소스 기준입니다.

| 비교 항목 | CpcaPlan (자율점검) | CprsPlan (실태평가) | CpauPlan (자점감사) | CpccPlan (준법점검) |
|---|---|---|---|---|
| 테이블 접두 / ID | TB_CPCA_PLAN / PGI_ | TB_CPRS_PLAN / RPI_ | TB_CPAU_PLAN / PAI_ | TB_CPCC_PLAN / CPI_ |
| 공통 컬럼 | PLAN_YM, PLAN_BGNDE, PLAN_ENDDE, PLAN_SJ, PLAN_CN, UNITY_ID, SANCTN_ID, STTUS_CD_ID | 같음 | 같음 | PLAN_STTUS_CD_ID(이름 다름), SANCTN_ID 없음, PLAN_KND_CD_ID·DAYCNT·NMPR 추가 |
| 상태 코드 | CPW_202 (작성/제출중/완료) | COM_024 (결재 연동 6단계) | CPW_202 | CPW_015 (작성/완료) |
| 확정 방식 | 확정 버튼 → 알림 | **결재(CPW_00215)** → 콜백 → 알림 | 확정 버튼 → 알림 | 확정 버튼, 알림 없음 |
| 하위 항목 복사 | copyAllItem(항목·보고항목·수행부서) | copyAllItem(항목·항목부서·수행부서) | insertAllExcDept(수행부서만) + 대상유형·부서 | 관련문서 매핑만 |
| 기간 연장·보고완료 AJAX | 있음 | 있음 | 있음 | 없음 |
| 선택 팝업 | 있음(완료 고정) | 있음(006 고정) | 권한만 등록, 핸들러 없음 | 있음(CPW_015_002 고정, ajaxView로 값 전달) |
| sanctnAfterCall | 있음(결재 종류 없음 → 죽은 코드) | **실사용** | 있음(죽은 코드) | 없음 |

판단:
- CpcaPlan·CprsPlan·CpauPlan은 컬럼·URL·서비스 흐름(삭제 후 재생성, 확정 시 알림, 기간 연장·보고완료, 계획 상세 include)이 거의 같습니다. TO-BE에서 **추상 계획 서비스(템플릿 메서드: 저장 → 하위 스냅샷 생성 → 확정 후처리)와 공통 API 규약(/api/{업무}/plans, /period, /status)**을 두고, 업무별로 하위 복사 SQL·상태 코드·확정 방식(결재/버튼)만 구현하는 방식을 권장합니다.
- 테이블이 업무별로 나뉘어 있으므로 Mapper는 업무별로 둡니다. 테이블명을 `${}`로 치환하는 공통 Mapper는 SQL Injection 위험 때문에 쓰지 않습니다.
- CprsPlan만 결재 연동이 있으므로 공통 베이스에서 "확정 전략"을 분리해야 합니다(결재형/즉시확정형).
- CpccPlan은 컬럼·상태·후처리가 달라 공통 베이스 대상에서 빼고 API 규약만 맞추는 편이 낫습니다.
- 공통화는 4개 업무 12개 이상 메뉴의 회귀 범위를 키우므로, 미결 8번으로 아키텍트가 결정합니다.

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CprsPlanController extends GenericController | CprsPlanController (@RestController, /api/cprs/plans) |
| ajaxUpdatePeriod.do / ajaxUpdateSttus.do (CPW_010302용) | PATCH /api/cprs/plans/{id}/period, /status |
| popup/list.do, popup/view.do (CPW_010303용) | GET /api/cprs/plans?status=COM_024_006, GET /api/cprs/plans/{id} |
| CprsPlanServiceImpl extends GenericServiceImpl | CprsPlanService (@Service, @Transactional) |
| sanctnAfterCall (리플렉션) | 결재 콜백 인터페이스 구현 |
| TrsmUtil extends Thread | 공통 알림 서비스 (@Async, AFTER_COMMIT) |
| PL/SQL 익명 블록 (copyAllItem/deleteAllItem) | 개별 SQL + @Transactional |
| CprsPlanVO 상속 체인 | 메뉴별 DTO |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovPropertyService(결재 모듈 경유)
- [x] PageBounds, EgovMap, EgovBizException, BaseException
- [x] import javax.servlet, javax.annotation.Resource
- [x] `${` 0건
- [x] Oracle 종속: PL/SQL 블록, CONNECT BY, XMLAGG, ROWNUM, COUNT() OVER, 다중 컬럼 IN, NVL, SYSDATE
- [x] 배치 0건 / 알림(TrsmUtil 스레드) / 결재 실사용(CPW_00215)
- [x] 타 메뉴 호출·include·서비스 직접 호출·VO 상속 확인

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 계획 DTO·Mapper 이관 (PL/SQL 분리, 채번 변경)
2. 계획 서비스(스냅샷 복사 순서 조정, 상태 검증, 커밋 후 알림) 작성
3. 결재 콜백 인터페이스 연동 (CPW_00215)
4. 계획 공통 API + 메뉴별 권한 매핑, CprsExc·CprsExcMng·CprsReport 의존 수정
5. 3개 메뉴(+CPS_010501) 회귀·비교 테스트
