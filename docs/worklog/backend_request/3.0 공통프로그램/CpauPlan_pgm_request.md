# CpauPlan 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.33. `CpauPlanController`(`/cpau/plan/*`)는 내부통제 점검 > 자점감사의 **감사 계획**을 관리합니다. CPA_010401은 진입 화면이고, CPA_010403(검토관리)은 계획의 제출기간 연장·보고완료 상태 변경 AJAX를 호출하고 계획 정보 JSP를 include합니다. 매핑서 목록에는 없지만 현업 메뉴 CPS_010402(자점감사 수행)도 CpauPlanService를 서비스 수준에서 호출하고 같은 include JSP를 씁니다.

메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L156(CPS_010000 내부통제 점검), L180(CPS_010400 자점감사), L181, L182, L183. CPA_ 메뉴는 UPPER_MENU_ID가 CPS_010400(현업 메뉴 트리 아래)이지만 MENU_TY_CD_ID=COM_005_003이고 ID 접두가 CPA_인 감사 담당 메뉴입니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPA_010401 | 내부통제 점검 > 자점감사 > 자점감사 계획관리 (L181) | 기타 (감사 담당 CPA_, ROLE_ADMIN/MANAGE/CNFIT/AUDIT) | **진입** (메인 프로그램) | /cpau/plan/list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do (+ 대상부서 팝업 /cpau/targetdept/popup/list.do, 공통 /file/fileUpload.do, /file/fileList.do, /goPagination.do) | blueit/cpms/WebContent/WEB-INF/jsp/cpau/plan/CpauPlanList.jsp:L40, L49, L96, L104 / CpauPlanRegist.jsp:L93-95, L103-106, L149-160, L217 / CpauPlanView.jsp:L72-77 |
| CPA_010403 | 내부통제 점검 > 자점감사 > 자점감사 검토관리 (L183) | 기타 (감사 담당) | **호출(AJAX) + include** — 제출기간 연장, 보고완료(CPW_202_003), 계획 정보 표시 | /cpau/plan/ajaxUpdatePeriod.do, /cpau/plan/ajaxUpdateSttus.do (+ IncCpauPlanView.jsp include) | blueit/cpms/WebContent/WEB-INF/jsp/cpau/exc/CpauExcMngView.jsp:L12, L202, L218 / 서비스 직접 호출: blueit/cpms/src/main/java/com/tyli/cpms/cpau/exc/CpauExcMngController.java:L36, L48, blueit/cpms/src/main/java/com/tyli/cpms/cpau/exc/CpauExcMngServiceImpl.java:L26, L64 |
| (참고) CPS_010402 | 내부통제 점검 > 자점감사 > 자점감사 수행 (L182) | 현업 CPS | **include + 서비스 직접 호출** (URL 호출 없음) | 없음 | blueit/cpms/WebContent/WEB-INF/jsp/cpau/exc/CpauExcRegist.jsp:L34, CpauExcView.jsp:L22 / blueit/cpms/src/main/java/com/tyli/cpms/cpau/exc/CpauExcController.java:L25, L33-34 |

**데이터·코드 수준 공유**:

| 공유 대상 | 사용 프로그램 | 내용 | 출처 |
|---|---|---|---|
| CpauPlanVO 상속 | CpauExcVO(수행), CpauExcMngVO(검토, CpauExcVO 상속) | getCalBtn·getSanctnSttusCdId·getCnncParam 오버라이드 | blueit/cpms/src/main/java/com/tyli/cpms/cpau/exc/CpauExcVO.java:L5, L60, L68, L72 / CpauExcMngVO.java:L3 |
| CpauPlanService.view / listDept | CpauExcController(CPS_010402), CpauExcMngController(CPA_010403) | include JSP용 `pvo`·`dlist` 채움 | CpauExcController.java:L33-34 / CpauExcMngController.java:L48 |
| CpauPlanService.trsmTargetArr | CpauExcMngServiceImpl(CPA_010403 독촉 알림 CPW_227) | srchPage=TS + deptIdArr | CpauExcMngServiceImpl.java:L61-71 / blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpau/plan/CpauPlanMapper.xml:L240-246 |
| TB_CPAU_PLAN·TB_CPAU_EXC | CpauExcMapper(6회), CpauExcMngMapper(23회) | 계획·수행 테이블 직접 조인 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpau/exc/CpauExcMapper.xml, CpauExcMngMapper.xml (grep 집계) |
| TB_CPAU_EXC 행 생성·**삭제** | CpauExc(수행 내용 EXC_SJ·EXC_CN·UNITY_ID·SANCTN_ID를 같은 행에 UPDATE) | 계획 저장 시 이 프로그램이 수행부서 행을 지우고 다시 만듦 | CpauPlanMapper.xml:L191-225 / CpauExcMapper.xml:L122-128 |
| TB_CPAU_TARGET_DEPT | CpauTargetDept(CPA_010404, 별개 프로그램) | 대상유형별 수행부서 산출·계획 부서 목록 조인 | CpauPlanMapper.xml:L169-170, L196-217 |
| TB_CPAU_TARGET_USER(_MNG) | CpauTargetUser(CPA_010405·CPS_010406, 별개 프로그램) | 알림 대상 감사담당자 | CpauPlanMapper.xml:L231-235 |
| /cpau/targetdept/popup/list.do | CpauTargetDept | 등록 화면이 대상부서 다건 선택 팝업 호출(viewType=M) | CpauPlanRegist.jsp:L149-160 |

### 메뉴·파라미터별 동작 분기

| URL | 분기 조건 | 메뉴별 동작 | 출처 |
|---|---|---|---|
| ajaxUpdateSttus.do | 요청 sttusCdId | CPA_010403 "보고완료"가 CPW_202_003을 보냄. 서버는 값·현재 상태 검증 없음 | CpauExcMngView.jsp:L217-218 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericController.java:L642-659 |
| ajaxUpdatePeriod.do | - | CPA_010403 제출기간 연장 | CpauExcMngView.jsp:L201-202 / blueit/cpms/src/main/java/com/tyli/cpms/cpau/plan/CpauPlanController.java:L38-55 |
| insert.do / update.do | 요청 sttusCdId | 임시저장 CPW_202_001 / 확정 CPW_202_002(제출중). **확정이면 감사담당자에게 CPW_226 알림** (update로 다시 확정해도 매번 발송) | CpauPlanRegist.jsp:L104-105 / blueit/cpms/src/main/java/com/tyli/cpms/cpau/plan/CpauPlanServiceImpl.java:L34-35, L49-50 |
| insert.do / update.do | targetTyCdIdArr, deptIdArr | 대상유형(CPW_030 체크박스) 또는 대상부서 중 하나 이상 필수 — **화면 검증만** | CpauPlanRegist.jsp:L203-209 / CpauPlanServiceImpl.java:L62-83 |
| 수정·삭제 버튼 | VO.getCalBtn | 상태 CPW_202_002·003이면 숨김 (화면 제어만) | blueit/cpms/src/main/java/com/tyli/cpms/cpau/plan/CpauPlanVO.java:L53-59 / CpauPlanView.jsp:L74-77 |
| view.do vs include | 모델 이름 | view.do는 `cpauPlanVO`+`dlist`, include JSP는 `pvo`+`dlist` | CpauPlanController.java:L31-35 / IncCpauPlanView.jsp:L13-64 |
| trsmTargetList | srchPage == "TS" && deptIdArr | 확정 알림(CPW_226)은 수행부서 전체 감사담당자, CPA_010403 독촉(CPW_227)은 지정 부서만 | CpauPlanMapper.xml:L228-247 |

### 계획 상태 흐름 (CPW_202)

| 단계 | 상태 | 발생 위치 | 후속 처리 | 출처 |
|---|---|---|---|---|
| 임시저장 | CPW_202_001 작성 | CPA_010401 insert/update | 대상유형·대상부서·수행부서 저장 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L1050 |
| 확정 | CPW_202_002 제출중 | CPA_010401 insert/update | CPW_226 알림 → 현업(CPS_010402) 감사 수행 | INSERT_CPSOL_CODE.sql:L1051 / CpauPlanServiceImpl.java:L34-35 |
| 완료 | CPW_202_003 | CPA_010403 보고완료 (ajaxUpdateSttus) | - | INSERT_CPSOL_CODE.sql:L1052 / CpauExcMngView.jsp:L218 |

결재 없음: insert에서 결재 호출이 주석 처리되어 있고(CpauPlanServiceImpl.java:L27, L30), 등록 화면에 결재선 include가 없으며, 결재 종류 데이터에 CpauPlan이 없습니다(INSERT_CPSOL_BASIS.sql에는 CpauExc CPW_00213, CpauTargetUser CPW_00214만, L81, L83). sanctnAfterCall(CpauPlanServiceImpl.java:L132-163)은 호출되지 않는 죽은 코드입니다.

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpauPlanController (사용 메뉴 2개) / 프로그램: CpauPlan (CpauPlanController, CpauPlanService, CpauPlanServiceImpl, CpauPlanMapper, CpauPlanVO, CpauPlanMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 이 프로그램 JSP 4개 + 호출·include하는 외부 JSP 3개(CpauExcMngView, CpauExcRegist, CpauExcView)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpauPlanController(64줄), CpauPlanService(21줄), CpauPlanServiceImpl(165줄), CpauPlanMapper(31줄), CpauPlanVO(334줄), CpauPlanMapper.xml(248줄, SQL 15개 + selectKey 1개), 검증 규칙 validator/cpau/plan/CpauPlan.xml, JSP 4개(CpauPlanList/Regist/View, IncCpauPlanView) |
| 제외 범위 | 공통 베이스, 첨부(cocm/file), 알림(TrsmUtil), CpauTargetDept·CpauTargetUser·CpauExc·CpauExcMng(별개 프로그램, 의존 관계만 기록) |
| 전환 원칙 | 업무 로직(계획 CRUD, 대상유형·대상부서 저장, 수행부서 자동 산출, 확정 알림)은 유지 / eGov 의존 제거 / 2개 메뉴(+CPS_010402)가 같이 쓰는 API는 메뉴 공통으로 설계 |
| 전제 조건 | DB 스키마(TB_CPAU_PLAN, TB_CPAU_PLAN_TARGET, TB_CPAU_PLAN_DEPT, TB_CPAU_EXC) 변경 없음, 운영 Oracle DB 그대로 사용 |
| 제약 사항 | 수행·검토 화면이 계획 상세(pvo·dlist)와 알림 대상 메서드를 공유하므로 응답·조건 변경 시 3개 화면 동시 회귀 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE / RTE | 공통 정의와 같음 |
| 자점감사 계획(PLAN) | 감사 기간·대상을 정하는 단위. PLAN_ID 'PAI_n' |
| 대상유형(TARGET_TY, CPW_030) | 대상부서를 분류하는 코드. 계획에 유형을 고르면 해당 유형의 모든 대상부서가 수행부서가 됨 |
| 대상부서(PLAN_DEPT) | 유형과 별개로 직접 고른 부서 |
| 수행부서(TB_CPAU_EXC) | 유형·부서를 합쳐 계획 저장 시 생성. 현업이 같은 행에 감사 수행 내용을 저장 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpauPlanController.java:L3, CpauPlanServiceImpl.java:L5 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | @SessionAttributes(types=CpauPlanVO.class) (CpauPlanController.java:L24) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpau.plan | 자점감사 계획 | 5 | blueit/cpms/src/main/java/com/tyli/cpms/cpau/plan/ |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | 상속 | |
| sqlmap/mappers/oracle/cpau/plan | MyBatis XML | 1 | CpauPlanMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 615줄 | |
| Controller 수 / URL 수 | 1 / 직접 선언 1개(ajaxUpdatePeriod) + 상속 URL 28개 | 화면 실사용 URL 10개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 15 (select 4, insert 4, update 3, delete 4) + selectKey 1 | |
| Spring 설정 XML 수 | 0 | |
| JSP 수 | 4 | 외부 3개 별도 |
| 배치 Job 수 | 0 | |
| 외부 라이브러리 수 | 0 (전용 없음) | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpauPlanController.java:L19-20 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cpau/plan/CpauPlanMapper.java:L8-9, L11 |
| 3 | mybatis-paginator | 미확인 | 목록 페이징(상속 list) | PageHelper 등 | 최신 | 대체 | GenericController.java:L154 |
| 4 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |
| 5 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpau/plan/CpauPlan.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator, commons-validator | 미확인 | 유지보수 중단 / Jakarta 미지원 | PageHelper, Bean Validation | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 전용 비공개 jar 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석

공통 기준선과 같습니다. HTMLTagFilter(*.do)가 planSj·planCn 입력값을 치환합니다(blueit/cpms/WebContent/WEB-INF/web.xml:L51).

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do 파라미터 치환 | 출력 이스케이프 정책 결정 | web.xml:L51 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `*Impl.*` | CpauPlanServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26, L37-38 |
| dispatcher-servlet.xml | jsonView, Tiles | AJAX·화면 | @RestController | 변경 | 공통 기준선 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | 이 프로그램 전용 설정 키 없음 (결재 미사용이라 Globals.SanctnLogicAt 영향 없음) | - | - |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 클래스 수 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| EgovAbstractServiceImpl (GenericServiceImpl 경유) | 상속 | 1 | 서비스 공통 | 상속 제거 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | 1 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 파라미터·반환 | 3 (Service L13, Mapper L14·L18·L26·L28, ServiceImpl comSavePlan L66·L75) | 대상유형·부서 INSERT 파라미터, 부서·알림 목록 | DTO | 중 |
| BaseException / EgovBizException | throws·catch | 4 | 예외 | 업무 예외 | 하 |
| EgovMessageSource (상속 필드) | 사용 | 1 | 메시지 | MessageSource | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y | insert에서 직접 comFile 호출, update/delete는 상속 경유 | 공통 업로드 API | CpauPlanServiceImpl.java:L26 / GenericServiceImpl.java:L125, L143 |
| 알림 | TrsmUtil (Thread) | Y | 확정 시 CPW_226 | 공통 알림 서비스 | CpauPlanServiceImpl.java:L116-128 |
| 결재 | cosy/sanctn | - | **미사용** (GenericServiceImpl.update/delete가 comSanctn을 호출하지만 sanctnVriablNm 파라미터가 없어 동작 없음) | 결재 호출 제거 | GenericServiceImpl.java:L126, L130, L144 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L74-76, L108-110 |
| 공통코드 태그 | ct:comm | Y | 상태 CPW_202, 대상유형 CPW_030 | 코드 API | CpauPlanList.jsp:L19, L24 / CpauPlanRegist.jsp:L43 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Spring Boot ③ 혼합 | 미결 | 공통 기준선 |
| 계획 프로그램 공통화 | 공통 베이스 / 개별 | 15.3, 미결 | CprsPlan_pgm_request.md 15.3과 같은 근거 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI/DBCP | 공통 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpau/plan/CpauPlanMapper.xml | MyBatis | CpauPlanMapper | 15 + selectKey 1 | XMLAGG/XMLELEMENT, ROWNUM, 다중 컬럼 IN, NVL, SYSDATE, TO_CHAR/TO_DATE | MyBatis 유지, XMLAGG는 LISTAGG 검토(Oracle 버전 확인) | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpau/plan/CpauPlanMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 경로 | Oracle 종속·주의 | 출처 |
|---|---|---|---|---|---|
| list | select | TB_CPAU_PLAN, TB_CPAU_PLAN_TARGET, TB_CPAU_PLAN_DEPT, TB_COSY_CODE, TB_COSY_PSN_DEPT, TB_COSY_PSN_USER | list/search | `ROWNUM = 1` 대표값, XMLAGG 합치기, 기간(srchPlanBgnYm~EndYm)·대상유형 조건 | CpauPlanMapper.xml:L5-61 (L19, L21, L25, L27) |
| view | select | TB_CPAU_PLAN, TB_CPAU_PLAN_TARGET, TB_COSY_CODE | view, modify, CpauExc·CpauExcMng | XMLAGG로 대상유형 ID(';')·이름 합치기 → 수정 화면 체크박스 selectedVal | L63-94 (L84-85) |
| insert | insert | TB_CPAU_PLAN | insert.do | selectKey `'PAI_'||MAX+1` (6.4) | L96-105 |
| update | update | TB_CPAU_PLAN | update.do | SANCTN_ID·STTUS_CD_ID 요청값으로 덮어씀 | L107-120 |
| delete | delete | TB_CPAU_PLAN | delete.do | | L122-125 |
| updateSttus | update | TB_CPAU_PLAN | ajaxUpdateSttus.do (CPA_010403), (죽은 코드) sanctnAfterCall | 상태값 검증 없음 | L128-132 |
| updatePeriod | update | TB_CPAU_PLAN | ajaxUpdatePeriod.do (CPA_010403) | | L135-140 |
| insertTarget | insert | TB_CPAU_PLAN_TARGET | comSavePlan (유형별 1건씩 루프) | | L143-149 / CpauPlanServiceImpl.java:L64-71 |
| deleteTarget | delete | TB_CPAU_PLAN_TARGET | comDeletePlan | | L151-154 |
| listDept | select | TB_CPAU_PLAN, TB_CPAU_PLAN_DEPT, TB_COSY_PSN_DEPT, **TB_CPAU_TARGET_DEPT**, TB_COSY_CODE | view/modify(dlist), CpauExc·CpauExcMng | TB_CPAU_TARGET_DEPT와 INNER JOIN, **DEL_AT 조건 없음** → 삭제된 대상부서도 표시, 대상부서 데이터가 물리 삭제되면 계획 부서 목록에서 빠짐 | L157-175 |
| insertDept | insert | TB_CPAU_PLAN_DEPT | comSavePlan (부서별 루프) | | L177-183 / CpauPlanServiceImpl.java:L73-80 |
| deleteDept | delete | TB_CPAU_PLAN_DEPT | comDeletePlan | | L185-188 |
| insertAllExcDept | insert…select | **TB_CPAU_EXC** ← TB_CPAU_TARGET_DEPT, TB_COSY_PSN_DEPT_HIST, TB_CPAU_PLAN_TARGET, TB_CPAU_PLAN_DEPT | comSavePlan 마지막 | **하위 데이터 생성**: (대상유형에 속한 대상부서 ∪ 직접 고른 대상부서) 중 DEL_AT='N', 현재 유효 부서(HIST_ENDDE='99991231', COM_001_001)만 수행부서로 INSERT | L191-218 |
| deleteAllExcDept | delete | **TB_CPAU_EXC** | comDeletePlan (update·delete) | 수행 내용(EXC_SJ, EXC_CN, UNITY_ID, SANCTN_ID)이 같은 행에 있어 **수행 결과까지 삭제** (15.1 RSK-003) | L221-225 / CpauExcMapper.xml:L122-128 |
| trsmTargetList | select | TB_CPAU_EXC, TB_CPAU_TARGET_USER_MNG, TB_CPAU_TARGET_USER, TB_COSY_PSN_USER | sendTrsm(확정), CpauExcMngServiceImpl(독촉) | 다중 컬럼 IN `((1,#{item}),…)` | L228-247 |

상속 URL 대비 누락 SQL id: `save`, `duplchk` → save.do·ajaxSave.do·ajaxDuplChk.do 실패(화면 미사용).

`${}` 사용: **0건**.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception | CpauPlanServiceImpl 전체 | @Transactional | context-transaction.xml:L26, L37 |
| insert 순서 | comFile → mapper.insert → comSavePlan(유형·부서·수행부서) → 확정이면 sendTrsm | 한 트랜잭션 (super.insert 미호출) | 동일 + 커밋 후 알림 | CpauPlanServiceImpl.java:L25-39 |
| update 순서 | comDeletePlan(유형·부서·**수행부서**) → comSavePlan → super.update(첨부·UPDATE) → 확정이면 sendTrsm | 한 트랜잭션 | 상태 검증 선행, 수행부서는 차분 갱신 검토 | CpauPlanServiceImpl.java:L42-54 |
| delete | comDeletePlan → super.delete(첨부 삭제, 결재 삭제 호출(무동작), DELETE) | 한 트랜잭션 | 동일 | CpauPlanServiceImpl.java:L57-60 |
| 알림 스레드 | TrsmUtil.start() 별도 스레드 | sendTrsm | AFTER_COMMIT | CpauPlanServiceImpl.java:L124-126 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 계획 ID | selectKey `'PAI_'||(MAX(숫자부)+1)` | TB_CPAU_PLAN | DB 시퀀스 + 'PAI_' 접두 (동시 등록 충돌 방지) |
| 첨부 UNITY_ID | FileService.comFile | 첨부 테이블 | 공통 첨부 API |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CpauPlanController | /cpau/plan/list.do, search.do (상속) | GET/POST | String(뷰) | tilessub/cpau/plan/CpauPlanList | CPA_010401 | GET /api/cpau/plans?fromYm=&toYm=&status=&targetTy=&q=&page= | 변경 | GenericController.java:L143-164 / CpauPlanList.jsp:L40, L104 |
| CpauPlanController | /cpau/plan/view.do (상속) | POST | String(뷰) | CpauPlanView + dlist | CPA_010401 | GET /api/cpau/plans/{id} (+ depts) | 변경 | GenericController.java:L203-218 / CpauPlanController.java:L31-35 |
| CpauPlanController | /cpau/plan/regist.do (상속) | POST | String(뷰) | CpauPlanRegist (addReference는 빈 VO) | CPA_010401 | 화면 전용 → API 불필요 | 제거 | GenericController.java:L228-236 |
| CpauPlanController | /cpau/plan/modify.do (상속) | POST | String(뷰) | CpauPlanRegist + dlist | CPA_010401 | GET /api/cpau/plans/{id} | 변경 | GenericController.java:L246-261 |
| CpauPlanController | /cpau/plan/insert.do (상속, ServiceImpl 오버라이드) | POST multipart | ModelAndView(Redirect) | → view.do + Flash | CPA_010401 | POST /api/cpau/plans | 변경 | GenericController.java:L308-332 / CpauPlanServiceImpl.java:L25-39 |
| CpauPlanController | /cpau/plan/update.do (상속, 오버라이드) | POST multipart | ModelAndView(Redirect) | → view.do | CPA_010401 | PUT /api/cpau/plans/{id} | 변경 | GenericController.java:L343-367 / CpauPlanServiceImpl.java:L42-54 |
| CpauPlanController | /cpau/plan/delete.do (상속, 오버라이드) | POST | ModelAndView(Redirect) | → list.do | CPA_010401 | DELETE /api/cpau/plans/{id} | 변경 | GenericController.java:L407-424 / CpauPlanRegist.jsp:L106, CpauPlanView.jsp:L76 |
| CpauPlanController | /cpau/plan/ajaxUpdatePeriod.do (추가) | POST(AJAX) | jsonView | {resultCd, message} | **CPA_010403** | PATCH /api/cpau/plans/{id}/period | 변경 | CpauPlanController.java:L38-55 / CpauExcMngView.jsp:L202 |
| CpauPlanController | /cpau/plan/ajaxUpdateSttus.do (상속) | POST(AJAX) | jsonView | {resultCd, message} | **CPA_010403** | PATCH /api/cpau/plans/{id}/status (002→003만) | 변경 | GenericController.java:L642-659 / CpauExcMngView.jsp:L218 |
| (권한만 등록) | /cpau/plan/popup/list.do, popup/search.do | - | - | **핸들러 없음 → 404** | 호출 화면 없음 | 제공하지 않음 (필요 시 목록 API 재사용) | 제거 | INSERT_CPSOL_MENU.sql:L826-827 / CpauPlanController.java 전체(매핑 없음) |
| (외부) CpauTargetDeptController | /cpau/targetdept/popup/list.do, popup/ajaxList.do | POST | 뷰/JSON | 대상부서 다건 선택 | CPA_010401 | CpauTargetDept 문서 | - | CpauPlanRegist.jsp:L150 |

상속되지만 화면이 쓰지 않는 URL: listAll/searchAll, save(실패), updateSttus.do, ajaxDuplChk(실패), ajaxList, ajaxListAll, ajaxView, ajaxSave(실패), ajaxInsert, ajaxUpdate, ajaxDelete, exceldown*, exceldownJsp. ajaxInsert·ajaxUpdate·ajaxDelete는 동작하는 쓰기 URL이며 권한 미등록 → 제거 대상.

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpau/plan/{동작}.do | /api/cpau/plans (메뉴 공통) |
| 요청 파라미터 | @ModelAttribute VO, 배열 targetTyCdIdArr·deptIdArr | JSON DTO {targetTypes:[], deptIds:[]} |
| 응답 형식 | Tiles / jsonView | 공통 응답 |
| 오류 응답 | 예외 삼킴 | ProblemDetail |
| 페이징 | PageBounds | page/size/sort |
| 날짜 형식 | 'YYYY-MM(-DD)' ↔ DB 'YYYYMM(DD)' | YearMonth/LocalDate |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS | WebDataBinder | 빈 배열 → suserId·sttusCdId 등 전 필드 바인딩 | /cpau/plan/* | DTO 허용 필드, 사용자 서버 주입 | CpauPlanController.java:L57-62 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | 배열 파라미터(targetTyCdIdArr 등) 바인딩 | 공통 | Boot 기본 바인딩 | 공통 기준선 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| ajaxUpdatePeriod가 예외를 잡아 FAILURE 응답 | CpauPlanController.java:L47-51 | @RestControllerAdvice |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | multipart 폼 + /file/fileUpload.do, comFile("S") | 공통 기준(확인 필요) | 공통 업로드 API (CpauPlanRegist.jsp:L7, L93-95) |
| 첨부 삭제 | delete 시 comFile("D") | - | 유지 |
| 엑셀 | 없음 | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 | 공통 정책 |
| CSRF | 쓰기 API 적용 (AS-IS 메서드 제한 없음) |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | 등록됨 CPA_010401_01~12 (list, search, view, regist, modify, insert, update, delete, ajaxUpdateSttus, ajaxUpdatePeriod, popup/list, popup/search). popup/*은 **핸들러가 없는 자원** | 실제 API 기준으로 정리 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L816-827 |
| 메뉴-자원 매핑 | CPA_010401 ← _01~_10, CPA_010403 ← _10(ajaxUpdatePeriod)만. **_09(ajaxUpdateSttus)는 CPA_010401에만** 매핑인데 호출은 CPA_010403. _11·_12는 어느 메뉴에도 매핑 없음 | ajaxUpdateSttus를 CPA_010403에 매핑 (REQ-SEC-001) | INSERT_CPSOL_MENU.sql:L2195-2204, L2219 / CpauExcMngView.jsp:L218 |
| 역할 | CPA_ 메뉴(COM_005_003)는 ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT·ROLE_AUDIT. 두 메뉴의 역할이 같아 매핑 누락이 드러나지 않음 | 메뉴별 권한 분리 시 보완 | INSERT_CPSOL_MENU.sql:L3112-3125, L3134-3155 |
| 권한 판정 방식 | egov-security sqlRolesAndUrl (SECU_AT='Y' 자원 + AUTH_MENU_RSC) | DB 기반 AuthorizationManager | blueit/cpms/src/main/resources/spring/context-security.xml:L106-134 |
| 세션 사용자 | RGS/UPD_USER_ID = suserId(CommonVO 초기값). DISALLOWED_FIELDS 빈 배열로 요청값 덮어쓰기 가능(확인 필요) | 서버 주입 | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126 / CpauPlanMapper.xml:L103, L118 |
| 상태별 수정 제한 | 화면 제어만(getCalBtn: 002·003이면 버튼 숨김). update.do/delete.do 직접 호출 시 제출중·완료 계획도 수정·삭제 → 수행 결과 삭제 | 서버에서 CPW_202_001만 수정·삭제 허용 (REQ-SEC-002) | CpauPlanVO.java:L53-59 |
| 상태 변경 API | ajaxUpdateSttus가 임의 상태로 변경 가능 | 허용 전이만 | GenericController.java:L642-659 |
| 입력 필수 | 대상유형·대상부서 중 하나 필수는 화면 검증만 | 서버 검증 | CpauPlanRegist.jsp:L203-209 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] DISALLOWED_FIELDS 빈 배열 (suserId, sttusCdId)
- [ ] 서버 상태 검증 없음 (update/delete/ajaxUpdateSttus)
- [ ] 미사용 상속 쓰기 URL 차단
- [ ] 핸들러 없는 권한 자원(popup/*) 정리
- [ ] CSRF: 메서드 미지정
- [ ] XSS: 목록·상세 c:out 사용, 대상부서 팝업 결과(vo.deptNm, targetTyCdNm)를 append로 그대로 삽입(CpauPlanRegist.jsp:L172-173) → 부서명 이스케이프 확인 필요

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpau/plan 패키지에 배치·스케줄 없음 | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpau/plan/ 전수 확인 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 확정 알림 (CPW_226 '자점감사 계획 등록 알림') | 알림(TrsmUtil) | 송신 | 별도 Thread | 확정(CPW_202_002) 저장 시 trsmTargetList(수행부서의 지정 감사담당자 APPN_AT='Y', 재직 COM_003_001) → setTrsm("CPW_226") | 이벤트 | 공통 알림 서비스, 커밋 후 발송, **최초 확정 때만** 발송 (REQ-INT-001) | CpauPlanServiceImpl.java:L34-35, L49-50, L116-128 / INSERT_CPSOL_BASIS.sql:L216, L364 |
| 독촉 알림 (CPW_227) | 알림 | 송신 | Thread | CpauExcMngServiceImpl이 trsmTargetArr를 srchPage=TS로 호출 (CPA_010403 기능) | 이벤트 | 공유 메서드 유지 | CpauExcMngServiceImpl.java:L61-71 / INSERT_CPSOL_BASIS.sql:L217 |
| 사내 결재 | cosy/sanctn | - | - | **미사용**. sanctnAfterCall은 결재 종류 데이터가 없어 호출 경로 없음 | - | 죽은 코드 제거 (REQ-EGV-002) | CpauPlanServiceImpl.java:L27, L30, L132-163 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 예외 로그 | StringUtil.exceptionMsg 후 삼킴 | 공통 예외 처리 |
| 알림 실패 | TrsmUtil.run 로그만 | 알림 이력·재시도 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드·패키징·배포 | 공통 기준선 | 공통 결정 따름 | 전용 설정 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 계획 저장(대상부서 루프 INSERT + 수행부서 산출) | AS-IS 이하 | 부서 수 최대치로 측정, 배치 INSERT 검토 |
| NF-002 | 정합성 | 계획 ID 동시 채번 충돌 없음 | 0건 | 동시 등록 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 계획 서비스(유형·부서·수행부서 저장, 상태 검증, 알림 조건) | 주요 분기 |
| SQL 결과 비교 | insertAllExcDept(유형 ∪ 부서, 유효 부서만) 건수·값 | 100% 일치 |
| 통합 테스트 | CPA_010401 확정 → CPS_010402 수행 → CPA_010403 기간 연장·보고완료 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 계획 목록·상세 API를 메뉴 공통으로 설계하고, CPA_010403·CPS_010402가 쓰는 상세(pvo)·부서 목록(dlist)을 같은 API로 제공한다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 제출기간 연장·보고완료를 PATCH API로 제공하고 응답 의미(S/F)를 유지한다 | 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 화면 미사용 상속 URL과 핸들러 없는 popup/* 자원을 TO-BE에서 제공하지 않는다 | 7.1, 8.1 | TC-WEB-003 | |
| REQ-WEB-004 | @SessionAttributes 의존을 제거한다 | 2.2 | TC-WEB-004 | |
| REQ-SEC-001 | 메뉴별 권한 분리: ajaxUpdatePeriod·ajaxUpdateSttus를 CPA_010401·CPA_010403에 허용한다 (현재 CPA_010403의 상태 변경 매핑 누락 보완) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 수정·삭제는 CPW_202_001 상태에서만 서버에서 허용하고, 상태 변경은 002→003만 허용한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 등록·수정자 ID를 인증 사용자로 저장한다 | 7.3, 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 대상유형·대상부서 중 하나 이상 필수를 서버에서 검증한다 | 8.1 | TC-SEC-004 | |
| REQ-DAT-001 | CpauPlanMapper.xml SQL 15개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 수행부서 산출 규칙(대상유형 소속 ∪ 지정 부서, DEL_AT='N', 현재 유효 부서)을 유지한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 계획 수정 시 TB_CPAU_EXC 수행 내용을 지우지 않도록 상태 제한 또는 차분 갱신으로 바꾼다 | 6.2, 6.3, 15.1 | TC-DAT-003 | |
| REQ-DAT-004 | 계획 ID를 DB 시퀀스로 채번하고 'PAI_' 형식을 유지한다 | 6.4 | TC-DAT-004 | |
| REQ-DAT-005 | listDept의 대상부서 조인 조건(DEL_AT 미적용)을 업무와 확인해 확정한다 | 6.2 | TC-DAT-005 | |
| REQ-INT-001 | 확정 알림(CPW_226)은 커밋 후, 상태가 작성→제출중으로 바뀔 때 한 번만 발송한다 | 10 | TC-INT-001 | |
| REQ-EGV-001 | Generic 상속, EgovMap, egov @Mapper, BaseException 의존을 제거한다 | 5.1 | TC-EGV-001 | |
| REQ-EGV-002 | 결재 미사용 죽은 코드(sanctnAfterCall, 주석 결재 호출, 상속 결재 호출)를 제거한다 | 5.2, 10 | TC-EGV-002 | |
| REQ-EGV-003 | CpauPlanVO 상속(CpauExcVO, CpauExcMngVO)을 메뉴별 DTO로 분리한다 | 공유 현황 | TC-EGV-003 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 ①** CpauPlanVO를 CpauExcVO·CpauExcMngVO가 상속. 계획용으로 필드·기본값·getCalBtn을 바꾸면 수행(CPS_010402)·검토(CPA_010403) 바인딩·버튼·결재 연결 파라미터가 바뀜 | 상 | 중 | REQ-EGV-003 | |
| RSK-002 | **공유로 인한 변경 영향 ②** listDept·view·trsmTargetArr를 CpauExc·CpauExcMng가 직접 호출하고 IncCpauPlanView.jsp를 3개 화면이 include. 계획 메뉴 요구로 listDept 조인 조건이나 알림 대상 조건을 바꾸면 수행·검토 화면 부서 목록과 독촉 대상이 바뀜 | 중 | 중 | 공유 메서드 회귀 테스트, 응답 구조 고정 | |
| RSK-003 | **공유로 인한 변경 영향 ③** 계획 수정이 TB_CPAU_EXC를 지우고 재생성. 수행 내용(EXC_SJ/EXC_CN/첨부/결재 ID)이 같은 행에 있어 서버 상태 검증 없이 수정하면 현업 감사 수행 결과·결재 연결이 소실 | 상 | 중 | REQ-SEC-002, REQ-DAT-003 | |
| RSK-004 | **공유로 인한 변경 영향 ④** ajaxUpdateSttus 권한 자원이 CPA_010401에만 매핑. 메뉴별 권한 엄격 적용 시 CPA_010403 보고완료가 막힘 | 중 | 상 | REQ-SEC-001 | |
| RSK-005 | **공유로 인한 변경 영향 ⑤** 수행부서 산출이 CpauTargetDept(대상부서 관리, CPA_010404) 데이터에 의존. 대상부서 관리 쪽에서 DEL_AT·대상유형 규칙을 바꾸면 계획 저장 결과가 바뀜 | 중 | 중 | 두 프로그램 함께 회귀 | |
| RSK-006 | 확정 상태에서 update.do를 다시 호출하면 알림이 중복 발송 | 하 | 중 | REQ-INT-001 | |
| RSK-007 | 알림이 커밋 전 별도 스레드로 발송 → 저장 롤백 시에도 발송 | 중 | 하 | REQ-INT-001 | |
| RSK-008 | 계획 ID MAX+1 채번 동시성 | 중 | 하 | REQ-DAT-004 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 제출중·완료 계획 수정·삭제 허용 여부와 수행 결과 보존 방식 | 6.2, 8.1 | 업무 담당 | | 미결 | |
| 3 | CPA_010401_11·_12(popup/list, popup/search) 자원의 의도 (계획 선택 팝업 계획 여부) | 7.1 | 개발팀 | | 미결 | |
| 4 | 운영 DB 메뉴-자원 매핑이 INSERT 스크립트와 같은지 | 8.1 | 운영팀 | | 미결 | |
| 5 | listDept가 삭제된 대상부서를 포함하는 것이 의도인지 | 6.2 | 업무 담당 | | 미결 | |
| 6 | 계획 프로그램 4종 공통화 여부 | 15.3 | 아키텍트 | | 미결 | |

### 15.3 계획 프로그램 공통화 판단 근거

CpcaPlan_pgm_request.md(다른 에이전트 작성)와 소스를 비교한 결과, CpauPlan은 **CpcaPlan의 축약형**입니다.

| 비교 항목 | CpcaPlan | CpauPlan | 차이 |
|---|---|---|---|
| 대상유형·대상부서 저장 | insertTarget/insertDept 루프 | 같음 | 없음 |
| 하위 데이터 생성 | copyAllItem: 점검항목·보고항목·수행부서 복사 (PL/SQL) | insertAllExcDept: 수행부서만 (INSERT…SELECT UNION) | 항목 복사 없음 |
| 확정 처리 | CPW_202_002 → CPW_213 알림 | CPW_202_002 → CPW_226 알림 | 알림 종류만 다름 |
| 상태 코드 | CPW_202 | CPW_202 (같은 코드 그룹) | 없음 |
| 검토 메뉴 AJAX | ajaxUpdatePeriod / ajaxUpdateSttus(CPW_202_003) | 같음 | 없음 |
| 선택 팝업 | popup/list·view 있음 | 권한만 있고 핸들러 없음 | Cpau 미구현 |
| 배치 | CpcaPlanBatchController 월별 생성 | 없음 | |
| 죽은 결재 코드 | sanctnAfterCall | sanctnAfterCall | 둘 다 제거 대상 |

판단: CpcaPlan·CpauPlan은 같은 상태 코드(CPW_202)·같은 화면 흐름·같은 알림 패턴을 쓰므로 TO-BE에서 **공통 계획 서비스 베이스(대상유형·대상부서 저장, 확정 시 알림, 기간·상태 PATCH)**를 두고 업무별로 "하위 데이터 생성 SQL"과 "알림 종류"만 다르게 구현하는 방식이 가장 효과가 큽니다. CprsPlan은 결재형 확정 전략이 추가로 필요하고, CpccPlan은 구조가 달라 공통 대상에서 뺍니다(CprsPlan_pgm_request.md 15.3 표 참조). 테이블은 업무별이므로 Mapper는 분리 유지하고 테이블명 `${}` 치환은 금지합니다.

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpauPlanController extends GenericController | CpauPlanController (@RestController, /api/cpau/plans) |
| ajaxUpdatePeriod.do / ajaxUpdateSttus.do (CPA_010403용) | PATCH /api/cpau/plans/{id}/period, /status |
| CpauPlanServiceImpl extends GenericServiceImpl | CpauPlanService (@Service, @Transactional) |
| TrsmUtil extends Thread | 공통 알림 서비스 (AFTER_COMMIT) |
| CpauPlanVO 상속 체인 | 메뉴별 DTO |
| EgovMap INSERT 파라미터 | PlanTargetRow / PlanDeptRow DTO |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMap, BaseException, EgovBizException, egov @Mapper
- [x] import javax.servlet
- [x] `${` 0건
- [x] Oracle 종속: XMLAGG, ROWNUM, 다중 컬럼 IN, NVL, SYSDATE
- [x] 배치 0건 / 알림(TrsmUtil) / 결재 미사용(죽은 코드)
- [x] 타 메뉴 호출·include·서비스 직접 호출·VO 상속 확인

## 부록 C. 전환 작업 단계 (이 프로그램)

1. DTO·Mapper 이관, 채번 변경
2. 계획 서비스(상태 검증, 수행부서 보존 정책, 커밋 후 알림) 작성
3. 공통 API + 메뉴별 권한, CpauExc·CpauExcMng 의존 수정
4. 2개 메뉴(+CPS_010402) 회귀·비교 테스트
