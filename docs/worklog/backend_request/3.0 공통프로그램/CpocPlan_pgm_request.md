# CpocPlan 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.54. `CpocPlanController`(`/cpoc/plan/*`)는 사무지도점검 **계획**(TB_CPOC_PLAN, 점검대상부서 TB_CPOC_PLAN_CHKDEPT, 교육대상부서 TB_CPOC_PLAN_EDUDEPT)을 관리하는 프로그램이다. 매핑서상 사용 메뉴는 2개(진입 1, 팝업 1)이지만, **CpocPlanService·CpocPlanVO·IncCpocPlanView.jsp를 사무지도점검 하위 메뉴 10개 전부가 직접 참조**하므로 실질 영향 범위는 사무지도점검 업무 전체다. 메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L156(CPS_010000 내부통제 점검), L167(CPS_010300 사무지도점검), L168-L177.

메뉴ID 접두사(INSERT_CPSOL_MENU.sql:L3): `CPW_` 준법 관리부서, `CPS_` 준법 현업, **`CPC_` 사무지도 현업**, `CPM_` 경영기획 현업. CPC_ 메뉴는 권한 ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT·ROLE_COACH에만 매핑되고 ROLE_STOPRT(집행부서)에는 매핑되지 않는다(INSERT_CPSOL_MENU.sql:L3112-L3121, L3134-L3150).

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_010301 | 내부통제 점검 > 사무지도점검 > 사무점검 계획보고 (L168) | 현업 CPS (보고부서 = 계획 작성 부서) | **진입** (메인 프로그램) | /cpoc/plan/list.do, search.do, regist.do, modify.do, view.do, insert.do, update.do, delete.do | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/plan/CpocPlanList.jsp:L40, L49, L101, L103 / CpocPlanRegist.jsp:L170, L173, L489 / CpocPlanView.jsp:L154, L155, L157, L158 |
| CPC_010303 | 내부통제 점검 > 사무지도점검 > 사무점검 계획 (L170) | 기타 — 사무지도 현업(CPC_, 사무지도 담당) | **팝업** (계획보고서에 넣을 승인 완료 계획 선택·조회) | /cpoc/plan/popup/list.do, popup/ajaxList.do, popup/view.do (popup/search.do·popup/ajaxSearch.do는 매핑만 있고 화면 호출 없음) | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/planrprt/CpocPlanRprtRegist.jsp:L151, L189 / CpocPlanRprtView.jsp:L110 / blueit/cpms/WebContent/WEB-INF/jsp/cpoc/plan/CpocPlanPopupList.jsp:L194 |

**Java·JSP 수준 공유(매핑서 2개 메뉴 외)** — 변경 시 반드시 함께 확인할 지점:

| 공유 대상 | 사용하는 쪽 (메뉴) | 사용 내용 | 출처 |
|---|---|---|---|
| CpocPlanService.view / listChkDept / listEdcDept | CpocPlanExmntController(CPC_010302 계획검토), CpocResultController(CPS_010304, CPC_010309 팝업), CpocFlmgController(CPS_010305), CpocFlmgExmntController(CPS_010306), CpocFlpmnController(CPS_010307), CpocFlpmnExmntController(CPS_010308), CpocSttusController(CPS_010310) | 각 화면 상단 "점검계획" 영역 모델 `pvo`, `chkdlist`, `edcdlist` 생성 (7개 Controller) | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/planexmnt/CpocPlanExmntController.java:L23, L31-33 / cpoc/result/CpocResultController.java:L34, L45-47 / cpoc/flmg/CpocFlmgController.java:L25, L39-41 / cpoc/flmgexmnt/CpocFlmgExmntController.java:L35, L49-51 / cpoc/flpmn/CpocFlpmnController.java:L27, L44-46 / cpoc/flpmnexmnt/CpocFlpmnExmntController.java:L37, L51-53 / cpoc/sttus/CpocSttusController.java:L40, L60-62 |
| CpocPlanVO (상속) | CpocPlanExmntVO extends CpocPlanVO (CPC_010302), CpocPlanRprtVO extends CpocPlanVO (CPC_010303) | 필드·getter(getCalBtn 포함) 변경 시 두 프로그램의 바인딩·SQL 파라미터·버튼 표시가 함께 바뀜. CpocPlanRprtVO는 `sttusCdId`를 같은 이름으로 재선언(필드 가림)하고 getCalBtn을 재정의 | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/planexmnt/CpocPlanExmntVO.java:L5 / cpoc/planrprt/CpocPlanRprtVO.java:L5, L17, L36-45 |
| CpocPlanExmntController가 CpocPlanService.view에 **하위 타입 VO**를 그대로 전달 | CPC_010302 | `cpocPlanService.view(entity)`(entity: CpocPlanExmntVO) — VO 상속에 의존 | CpocPlanExmntController.java:L31-33 |
| IncCpocPlanView.jsp (계획 요약 공통 조각) | 14개 외부 JSP: result 3(Regist·View·PopupView), flmg 2, flmgexmnt 2, flpmn 2, flpmnexmnt 3(Regist·View·PopupView), sttus 2 + 이 패키지 CpocPlanPopupView 1 | 모델명 `pvo`, `chkdlist`, `edcdlist`에 의존 | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/plan/IncCpocPlanView.jsp:L13-L118 / cpoc/result/CpocResultRegist.jsp:L20 등 (7.1 하단 표) |
| 테이블 TB_CPOC_PLAN / _CHKDEPT / _EDUDEPT (읽기·쓰기) | 쓰기: CpocPlanExmnt(검토 결과 STTUS_CD_ID·EXMNT_*), CpocPlanRprt(승인 시 결과 테이블로 복사) / 읽기: CpocResult, CpocFlmg, CpocFlmgExmnt, CpocFlpmn, CpocFlpmnExmnt, CpocResultRprt, CpocSttus Mapper XML | 컬럼 형식(PLAN_YM 'YYYYMM', 일자 'YYYYMMDD')·상태코드 의미를 9개 Mapper가 공유 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpoc/planexmnt/CpocPlanExmntMapper.xml:L109-117 / planrprt/CpocPlanRprtMapper.xml:L224-267 (grep 결과 cpoc 하위 10개 XML이 TB_CPOC_PLAN 참조) |

- `cpoc/planexmnt`(CpocPlanExmnt, CPC_010302)와 `cpoc/planrprt`(CpocPlanRprt, CPC_010303 진입 프로그램)는 별개 프로그램이다. 이 문서는 의존 관계만 기술한다.

### 사무지도점검 데이터 흐름 (계획 → 결과 → 후속조치)

| 단계 | 메뉴 / 프로그램 | 처리 | 상태(TB_COSY_CODE CPW_212) | 알림(TB_COSY_TRSM_KND) | 출처 |
|---|---|---|---|---|---|
| 1 계획 작성·확정 | CPS_010301 / **CpocPlan (이 프로그램)** | TB_CPOC_PLAN INSERT/UPDATE + 점검·교육대상부서 전체 삭제 후 재입력 | 임시저장 001(작성) / 확정 **005(승인요청)** | 확정 시 CPW_201 "계획 등록 알림" → 업무담당 CGI_002(사무지도 검토 담당자) | CpocPlanRegist.jsp:L171-172 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/plan/CpocPlanServiceImpl.java:L38-45, L58-65 / blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L183, L420 |
| 2 계획 검토 | CPC_010302 / CpocPlanExmnt | TB_CPOC_PLAN.STTUS_CD_ID·EXMNT_ID·EXMNT_CN UPDATE (같은 테이블) | 승인 008(완료) / 반려 006(승인반려) → 006이면 1단계에서 다시 수정 가능(calBtn) | 반려 시 CPW_202 → 계획 보고자(REPRTER_ID) | CpocPlanExmntMapper.xml:L109-117, L120-127 / cpoc/planexmnt/CpocPlanExmntServiceImpl.java:L24-38 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/plan/CpocPlanVO.java:L85-91 |
| 3 계획보고(결재) | CPC_010303 / CpocPlanRprt | **이 프로그램 팝업(popup/list.do)으로 상태 008이면서 다른 계획보고에 포함되지 않은 계획 선택** → TB_CPOC_PLAN_RPRT(_CHKDEPT) 저장 + 사내 결재 상신 | 계획보고 자체 상태 001~004, 결재 완료 시 008 | 결재 완료 시 CPW_203 "계획 완료 알림" → 계획 보고자 + 점검대상부서 재직자 | CpocPlanRprtRegist.jsp:L13-16, L119, L151 / cpoc/planrprt/CpocPlanRprtServiceImpl.java:L24-33, L85-126 |
| 3-1 **하위 데이터 복사** | CpocPlanRprt.sanctnAfterCall (결재 완료 COM_011_005) | `insertResultInfo` PL/SQL 블록: TB_CPOC_PLAN_RPRT_CHKDEPT의 계획 → **TB_CPOC_RESULT(PLAN_ID), TB_CPOC_RESULT_CHKDEPT, TB_CPOC_RESULT_EDUDEPT** INSERT-SELECT (계획의 점검·교육대상부서 복사) | - | - | CpocPlanRprtServiceImpl.java:L113-116 / CpocPlanRprtMapper.xml:L224-267 |
| 4 결과 보고 | CPS_010304 / CpocResult | 복사된 결과 행 UPDATE (PLAN_ID 동일 키) | 001/008/007 | CPW_204·205 | CpocResult_pgm_request.md (같은 폴더) |
| 5 조치·사후관리 | CPS_010305~08 / CpocFlmg, FlmgExmnt, Flpmn, FlpmnExmnt | 결과 하위 조치요구 → 사후관리 | - | CPW_206~212 | CpocFlpmnExmnt_pgm_request.md (같은 폴더) |

- 키 전파: TB_CPOC_PLAN.PLAN_ID(`POI_n`)가 TB_CPOC_RESULT 이하 모든 결과·조치·사후관리 테이블의 PK 선두 컬럼으로 그대로 쓰인다(CREATE_TB_CPSOL.sql:L6990-7550, FK 제약 0건). 따라서 **이 프로그램의 계획 삭제·PLAN_ID 규칙 변경은 하위 단계 전체에 영향**을 준다(15.1 RSK-001, RSK-004).
- 결재: 이 프로그램 자체는 사내 결재 모듈을 쓰지 않는다(insert의 sanctn 호출은 주석 처리, CpocPlanServiceImpl.java:L31, L34). 결재는 3단계 CpocPlanRprt에서만 일어난다(10장).
- 배치: 계획 확정·승인과 관련된 스케줄 작업 없음(Quartz 클래스 blueit/cpms/src/main/java/com/tyli/cpms/cocm/quartz/에 cpoc 참조 0건).

### 메뉴·파라미터별 동작 분기

서버는 호출 메뉴를 구분하지 않는다(selectedMenuId는 세션 기록용, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L207-210 — CpocResult 문서와 동일). 분기는 URL·파라미터·JSP 선택으로만 이루어진다.

| URL | 분기 조건 | 메뉴별 동작 | 출처 |
|---|---|---|---|
| list.do / search.do | 세션 부서 `sdeptId` | 보고부서(REPRT_DEPT_ID)가 로그인 사용자 부서인 계획만 조회 — CPS_010301 전용 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpoc/plan/CpocPlanMapper.xml:L46 |
| popup/list.do / popup/ajaxList.do | 고정 조건 + `srchPlanRprtId` | 상태 **CPW_212_008(완료)** 이면서 다른 계획보고(TB_CPOC_PLAN_RPRT_CHKDEPT)에 포함되지 않은 계획. 수정 중인 계획보고 ID는 제외 대상에서 뺌. **부서 범위 제한 없음** (CPC_010303 전용) | CpocPlanMapper.xml:L322-330 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/plan/CpocPlanController.java:L40-63 |
| popup/list.do 검색 | `srchTy` | 메인 목록(sj, cn)과 달리 `dept`(보고부서명) 검색 추가 | CpocPlanMapper.xml:L344-349 / CpocPlanPopupList.jsp:L26-28 |
| 목록 행 클릭 | 상태코드(클라이언트 판단) | CPW_212_001(작성) → modify.do, 그 외 → view.do. **CPW_212_006(반려)도 view.do로 감** — View의 수정 버튼(calBtn: 001·006)으로 다시 진입 | CpocPlanList.jsp:L96-105, CpocPlanView.jsp:L156-159, CpocPlanVO.java:L85-91 |
| insert.do / update.do | 요청 파라미터 `sttusCdId`(버튼) | 임시저장 CPW_212_001 / 확정 CPW_212_005. 005일 때만 CGI_002 담당자에게 CPW_201 알림. **서버는 현재 상태를 확인하지 않음** | CpocPlanRegist.jsp:L171-172, L303-305 / CpocPlanServiceImpl.java:L38, L58 |
| view.do (CPS_010301) vs popup/view.do (CPC_010303) | 호출 JSP | 같은 SQL(view, listChkDept, listEdcDept). view.do는 검토정보(exmnt*)까지 표시하는 CpocPlanView, popup/view.do는 IncCpocPlanView만 포함한 CpocPlanPopupView. 모델명도 다름(cpocPlanVO vs **pvo**) | CpocPlanController.java:L80-96 / CpocPlanView.jsp:L128-151 / CpocPlanPopupView.jsp:L7 |
| URL 권한 | 메뉴별 권한 매핑 | popup/list.do·popup/search.do 자원(CPS_010301_10/11)은 **ID는 CPS_지만 CPC_010303 메뉴에만 매핑** → CPC 권한(ADMIN·MANAGE·CNFIT·COACH)만 접근. popup/view.do, popup/ajaxList.do는 미등록 | INSERT_CPSOL_MENU.sql:L531-532, L1925-1926 |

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpocPlanController (사용 메뉴 2개) / 프로그램: CpocPlan (CpocPlanController, CpocPlanService, CpocPlanServiceImpl, CpocPlanMapper, CpocPlanVO, CpocPlanMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 이 패키지 JSP 6개 + IncCpocPlanView를 include하는 외부 JSP 14개는 React로 별도 전환 (JSP→React 요구사항 정의서 참조) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpocPlanController(105줄), CpocPlanService(22줄), CpocPlanServiceImpl(130줄), CpocPlanMapper(35줄), CpocPlanVO(749줄), CpocPlanMapper.xml(355줄, SQL 13개 + selectKey 1개), 검증 규칙 blueit/cpms/src/main/resources/validator/cpoc/plan/CpocPlan.xml(폼 1개, 필드 5개) |
| 제외 범위 | 공통 베이스(GenericController/GenericServiceImpl), 첨부파일(FileService), 알림(TrsmUtil), 업무담당자(JobChrgUserService), 부서·사용자 선택 공통 팝업(goFindDeptPopup·goFindUserPopup), 계획을 참조하는 다른 프로그램(CpocPlanExmnt, CpocPlanRprt, CpocResult, CpocFlmg, CpocFlmgExmnt, CpocFlpmn, CpocFlpmnExmnt, CpocSttus) 본체 — 의존 관계만 기술 |
| 전환 원칙 | 업무 로직(계획 저장·확정 알림, 부서 목록 저장, 계획보고용 선택 목록)은 유지. **계획 조회(상세+부서 목록)는 사무지도 10개 메뉴가 공통으로 쓰므로 조회 API를 하나로 설계**하고, 편집 API는 보고부서·상태 조건을 서버에서 검증 |
| 전제 조건 | DB 스키마(TB_CPOC_PLAN, _CHKDEPT, _EDUDEPT) 변경 없음, 운영 Oracle DB 그대로 사용 |
| 제약 사항 | 7개 외부 Controller가 CpocPlanService를, 2개 VO가 CpocPlanVO를 직접 참조 → 이 프로그램만 먼저 바꾸면 참조 프로그램 컴파일·화면이 깨짐. 서비스 인터페이스 유지 또는 동시 전환 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 사무지도점검 계획(PLAN) | 현업 보고부서가 작성하는 점검 계획. PK PLAN_ID = 'POI_'+순번 (CpocPlanMapper.xml:L109-111) |
| 점검대상부서(CHKDEPT) | 계획 하위. 부서별 점검자(INSCTR)·점검일자·전 점검년월·점검대상 기간 |
| 교육대상부서(EDUDEPT) | 계획 하위. 부서별 교육일자·장소·대상자·내용 |
| 계획보고(PLAN_RPRT) | 사무지도 담당(CPC_010303)이 승인 완료 계획을 묶어 결재 상신하는 문서. 별개 프로그램 CpocPlanRprt |
| 상태코드 CPW_212 | 001 작성, 002 회수, 003 결재진행, 004 결재반려, 005 승인요청, 006 승인반려, 007 이행조치, 008 완료 (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L1059-1066). 이 프로그램은 001·005를 쓰고, 006·008은 CpocPlanExmnt가 기록 |
| CGI_002 | 업무담당자 코드 "사무지도 검토 담당자" (INSERT_CPSOL_BASIS.sql:L420) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 출처: blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1, javax.annotation.Resource | jakarta.servlet 6.x, jakarta.annotation | 변경 | CpocPlanController.java:L5, CpocPlanServiceImpl.java:L5-6 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ (mybatis-spring-boot-starter) | 변경 | |
| 뷰 | JSP + Tiles3 (tilessub, tilespopup) | 제거 (REST + React) | 제거 | |
| 비동기 | TrsmUtil extends Thread (알림 스레드 직접 생성) | @Async / 이벤트 + 트랜잭션 커밋 후 발송 | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L43 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션 + Spring Security(egov-security), session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpocPlanVO.class)` — 메인 화면(CPS_010301)과 계획 선택 팝업(CPC_010303)이 **같은 세션 키(cpocPlanVO)** 를 공유. CPC 사용자가 계획보고 작성 중 팝업을 열면 그 세션의 cpocPlanVO가 팝업 검색 조건으로 바뀜(같은 사용자 세션 안에서만 영향, 확인 필요) (CpocPlanController.java:L25, L60) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpoc.plan | 사무지도점검 계획 | 5 (Controller, Service, ServiceImpl, Mapper, VO) | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/plan/ |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | GenericController/GenericServiceImpl/GenericMapper | 상속 대상 |
| sqlmap/mappers/oracle/cpoc/plan | MyBatis XML | 1 | CpocPlanMapper.xml |
| validator/cpoc/plan | commons-validator 규칙 | 1 | CpocPlan.xml |
| 의존: cobz.jobchrg.JobChrgUserService / cosy.util.TrsmUtil / cocm.file.FileService | 알림 수신자, 알림 발송, 첨부 | - | CpocPlanServiceImpl.java:L11-13, L21-22, L30 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 1,041줄 | VO 749줄(단일 필드 41개, 배열 필드 14개, 검색 필드 5개) |
| Controller 수 / URL 수 | 1 / 직접 선언 3개 메서드(@RequestMapping 3개, 복수 매핑 포함 URL 5개) + addViewReference 오버라이드 + 상속 URL 28개 | 화면 실사용 URL 11개 (7.1 A) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 13 (select 5, insert 3, update 2, delete 3) + selectKey 1 | MyBatis, `${}` 0건 |
| Spring 설정 XML 수 | 0 (프로그램 전용 없음) | 공통 설정 사용 |
| JSP 수 | 6 (이 패키지) + IncCpocPlanView를 include하는 외부 JSP 14개 + 팝업 호출 외부 JSP 2개(CpocPlanRprtRegist·View) | |
| 배치 Job 수 | 0 | |
| 외부 라이브러리 수 | 0 (프로그램 전용 없음) | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException, EgovAbstractServiceImpl(부모) | 자체 업무 예외, 일반 @Service | - | 대체 | CpocPlanController.java:L20-21 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap(목록 결과·부서 저장 파라미터) | org.apache.ibatis @Mapper, DTO | Boot 관리 | 대체 | CpocPlanMapper.java:L8-9, CpocPlanServiceImpl.java:L16 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds 페이징 (list; listPlanSelect는 받기만 하고 미사용) | PageHelper 또는 OFFSET/FETCH | 최신 | 대체 | CpocPlanService.java:L5, CpocPlanServiceImpl.java:L126-128 |
| 4 | Apache Tiles 3 | 미확인 | 뷰 레이아웃 | - | - | 제거 | |
| 5 | commons-validator (springmodules) | 미확인 | 입력 검증 (폼 cpocPlanVO) | Bean Validation | Boot 관리 | 대체 | validator/cpoc/plan/CpocPlan.xml:L8-46 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator (miemiedev) | 미확인 | 유지보수 중단, 정렬 파라미터 처리 확인 필요 | PageHelper 또는 직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램이 직접 쓰는 비공개 jar 없음 (import 검색 결과 없음) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 (*.do) | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 (*.do) — 계획내용(4000byte)·교육내용 자유입력에 적용 | 출력 이스케이프(React) 또는 필터 재등록 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do 매핑 | /api/** REST | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | CpocPlanMapper 스캔·XML 로딩 | mybatis.mapper-locations + @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice(*, rollback-for=Exception), pointcut *Impl.* | CpocPlanServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| context-validator.xml | validator/**/*.xml 로딩 | CpocPlan.xml 규칙 | Bean Validation | 대체 | blueit/cpms/src/main/resources/spring/context-validator.xml:L23 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, CustomInterceptor | 뷰·로그·로그인 체크 | 제거 / HandlerInterceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L40, L96, L118 |
| context-security.xml | sqlRolesAndUrl (TB_COSY_RSC·MENU_RSC·AUTH_MENU_RSC, RSC_PTTRN||'.*') | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-134 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 (민감정보는 마스킹) | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cpoc.planInfo | "점검계획" | 팝업 제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L2448 |
| message-common.properties | common.msg.dcsn | "확정하시겠습니까?" | 확정 확인 | messages.properties | message-common.properties:L298 |
| (코드 하드코딩) | CPW_212_001/005/006/008, CPW_201, CGI_002 | 상태·알림종류·업무담당 코드 | 상태 판단·알림 | enum/상수 클래스 | CpocPlanServiceImpl.java:L38-42, L58-62, CpocPlanVO.java:L86, CpocPlanMapper.xml:L322 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile(prod/dev=JNDI, local=DBCP) | Spring Profile (application-{profile}.yml) |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpocPlanVO, CpocPlanService> (사내 공통, eGov 의존) | 상속 | CpocPlanController.java:L26 | 상속으로 28개 URL 생성(list~delete 등 화면 CRUD 전부를 부모가 처리), addViewReference 오버라이드로 view/modify/popup/view에 부서 목록 2종 추가 | 상속 제거, 명시적 @RestController (조회 API 공통 / 편집 API 분리) | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpocPlanServiceImpl.java:L19 / GenericServiceImpl.java:L27 | insert 오버라이드(첨부 + INSERT + 부서 저장, 결재 호출 주석), update 오버라이드에서 super.update 호출(첨부 + 결재 + UPDATE), delete 오버라이드에서 super.delete(첨부 삭제 + 결재 + DELETE) | 상속 제거, 첨부 서비스 조합 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpocPlanMapper.java:L11-12 | list/view/insert/update/delete/updateSttus 상속 | MyBatis @Mapper | 하 |
| EgovMap | 반환형·파라미터 | Mapper 인터페이스 L15, L18, L21, L33 / ServiceImpl.comSavePlan(EgovMap에 put 후 insert) | 목록 결과, 부서 행 파라미터 | 목록 DTO + 부서 행 DTO | 중 |
| EgovMessageSource | 주입(부모) | CpocPlanController.java:L61, L94 | 팝업 제목 | Spring MessageSource | 하 |
| BaseException / EgovBizException | throws / catch (삼킴) | Controller 3개 메서드 전부 | 예외 삼킴 → 조회 실패 시 빈 팝업. ajaxList는 실패해도 빈 list JSON | 업무 예외 + @RestControllerAdvice | 중 |
| EgovPropertyService | 주입(부모) | GenericController.java:L49-50 | 직접 사용 없음 | - | 하 |
| PageBounds / PageList | 사용 | CpocPlanController.java:L52, L68 / GenericController.java:L775-827 | 페이징. **listPlanSelect는 PageBounds를 Mapper에 넘기지 않아 전체 건 반환** → getPageTotalCnt가 ClassCastException 경로로 list.size()를 총건수로 사용 | 페이징 DTO, 실제 페이징 적용 | 하 |
| EgovUserDetailsHelper (간접) | CommonVO 필드 초기값 | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126(suserId), L129(suserBgnde), L135(sdeptId), L141(sdeptBgnde) | 보고자·보고부서·등록자 값과 목록 부서 범위 | SecurityContextHolder 기반 주입 | 중 |
| ComDefaultBeanValidator (싱글톤) | 부모 validateCheck | GenericController.java:L997-1012 | insert.do/update.do 검증(폼명 미지정 → VO 이름 cpocPlanVO). 싱글톤 폼명 변경 문제는 시스템 공통 | Bean Validation | 하 |
| EgovIdGnrService (간접) | 첨부파일 UNITY_ID | FileServiceImpl.comFile | 첨부 ID 채번 | 공통 파일 모듈 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일(단건) | com.tyli.cpms.cocm.file (comFile) | Y | 계획 첨부(UNITY_ID) 저장·삭제 | 공통 파일 API | CpocPlanServiceImpl.java:L30, GenericServiceImpl.java:L125, L143 / CpocPlanRegist.jsp:L160-163 |
| 알림 | com.tyli.cpms.cosy.util.TrsmUtil (Thread) | Y | 확정 시 CPW_201 "사무지도점검 계획 등록 알림" (양식 링크 메뉴 CPS_010301) | 알림 서비스 + 커밋 후 비동기 | CpocPlanServiceImpl.java:L38-45, L58-65 / INSERT_CPSOL_BASIS.sql:L183, L308 |
| 업무담당자 | com.tyli.cpms.cobz.jobchrg.JobChrgUserService.trsmChrgUserArr("CGI_002") | Y | 알림 수신자 | 이관 | CpocPlanServiceImpl.java:L39, L59 |
| 결재 | com.tyli.cpms.cosy.sanctn.SanctnService | Y | insert는 주석 처리, update/delete는 GenericServiceImpl을 통해 호출되나 `sanctnVriablNm` 요청 파라미터가 없어 **실제 동작 없음** (plan JSP sanctn 검색 0건) | 호출 제거 | CpocPlanServiceImpl.java:L31, L34 / GenericServiceImpl.java:L126, L130, L144 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L74-76, L108-110 |
| 부서·사용자 선택 팝업 | goFindDeptPopup('M', ...), goFindUserPopup('S', ...) (공통 JS) | 확인 필요 | 점검·교육대상부서 다중 선택, 부서별 점검자 선택 | 공통 조직 API + React 선택 컴포넌트 | CpocPlanRegist.jsp:L48, L77, L243-276 |
| 공통코드 | ct:comm (CPW_212, removeVal 002·003·004·007) | Y | 목록 상태 검색 | 공통코드 API | CpocPlanList.jsp:L24 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (시스템 공통 결정 따름) | 발주 기관 표준프레임워크 적용 의무 확인 필요 |
| 공유 구조 | ① 현행처럼 7개 Controller가 CpocPlanService 직접 주입, 2개 VO가 CpocPlanVO 상속 ② 계획 조회 API(`GET /api/cpoc/plans/{planId}`) + 계획 도메인 서비스 단일화, VO 상속 해소 | ② 권장 | 사무지도 10개 메뉴 화면 상단 계획 영역이 같은 데이터. CpocPlanRprtVO의 필드 가림(sttusCdId) 같은 상속 부작용 제거 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local commons-dbcp | 공통 기준선 참조 | Hikari | 이 프로그램 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpoc/plan/CpocPlanMapper.xml | MyBatis | CpocPlanMapper | 13 (+selectKey 1) | ROWNUM, XMLAGG/XMLELEMENT/EXTRACT 문자열 집계, NVL, TO_CHAR/TO_DATE, SUBSTR/TO_NUMBER, SYSDATE, REPLACE, `\|\|` | EgovMap→DTO, XMLAGG→LISTAGG 검토, MAX+1 채번 변경 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpoc/plan/CpocPlanMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (공유 메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPOC_PLAN, COSY_CODE, PSN_USER_HIST, PSN_DEPT_HIST + 스칼라 서브쿼리 6개(PLAN_CHKDEPT·EDUDEPT × 대표명·건수·집계명) | list.do/search.do (CPS_010301) | ROWNUM=1, XMLAGG(XMLELEMENT).EXTRACT('//text()'), TO_CHAR(TO_DATE()), REPLACE | 없음 | `WHERE A.REPRT_DEPT_ID = #{sdeptId}` 부서 범위. 기간 검색은 시작·종료 각각 "계획기간에 포함" 조건(범위 겹침 아님) | XML:L5-68 |
| view | select (CpocPlanVO) | TB_CPOC_PLAN, CODE, USER_HIST ×2, DEPT_HIST | view.do, modify.do, popup/view.do / **CpocPlanExmnt·CpocResult·CpocFlmg·CpocFlmgExmnt·CpocFlpmn·CpocFlpmnExmnt·CpocSttus Controller** | TO_CHAR | 없음 | 부서·권한 조건 없음 (planId만). 검토정보(EXMNT_*) 포함 | XML:L70-106 |
| insert (+selectKey) | insert | TB_CPOC_PLAN | insert.do (CPS_010301) | `'POI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(PLAN_ID,5))),0)+1)`, REPLACE, SYSDATE | 없음 | 보고자·보고부서 = 세션 VO의 suserId/sdeptId. MAX+1 채번 (6.4) | XML:L108-147 |
| update | update | TB_CPOC_PLAN | update.do, ajaxUpdate.do(상속) | REPLACE, SYSDATE | 없음 | **REPRTER_ID·REPRT_DEPT_ID를 수정하는 사람의 suserId/sdeptId로 덮어씀** → 다른 사람이 수정하면 보고자가 바뀜(반려 알림 CPW_202 수신자도 바뀜, CpocPlanExmntMapper.xml:L120-127) | XML:L149-165 |
| delete | delete | TB_CPOC_PLAN | delete.do (CPS_010301), ajaxDelete.do(상속) | - | 없음 | 상태 확인 없음. 계획보고·결과 테이블 참조 여부 확인 없음(FK 0건) → **고아 결과 행 발생 가능** | XML:L167-170 |
| updateSttus | update | TB_CPOC_PLAN | updateSttus.do, ajaxUpdateSttus.do (상속, 화면 미사용) | - | 없음 | **화면에서 쓰지 않지만 SQL이 있어 호출 시 검토 없이 임의 상태(예: 008 완료)로 변경 가능** (8.1) | XML:L173-177 |
| listChkDept | select (EgovMap) | PLAN, PLAN_CHKDEPT, DEPT_HIST, USER_HIST | addViewReference / **7개 외부 Controller** | TO_CHAR(TO_DATE) | 없음 | 모델명 chkdlist (IncCpocPlanView 의존) | XML:L180-204 |
| insertChkDept | insert | TB_CPOC_PLAN_CHKDEPT | insert.do, update.do (comSavePlan) | REPLACE | 없음 | PK(PLAN_ID, DEPT_ID) — 같은 부서 2행이면 PK 위반 → 저장 전체 롤백 (6.3) | XML:L206-228 |
| deleteChkDept | delete | TB_CPOC_PLAN_CHKDEPT | update.do, delete.do (comDeletePlan) | - | 없음 | 파라미터 String planId | XML:L230-233 |
| listEdcDept | select (EgovMap) | PLAN, PLAN_EDUDEPT, DEPT_HIST | addViewReference / **7개 외부 Controller** | TO_CHAR(TO_DATE) | 없음 | 모델명 edcdlist | XML:L236-253 |
| insertEdcDept | insert | TB_CPOC_PLAN_EDUDEPT | insert.do, update.do | REPLACE | 없음 | | XML:L255-273 |
| deleteEdcDept | delete | TB_CPOC_PLAN_EDUDEPT | update.do, delete.do | - | 없음 | | XML:L275-278 |
| listPlanSelect | select (EgovMap) | TB_CPOC_PLAN, CODE, USER_HIST, DEPT_HIST, PLAN_RPRT_CHKDEPT + 서브쿼리 6개 | popup/list.do, popup/ajaxList.do (**CPC_010303**) | ROWNUM, XMLAGG, NOT IN 서브쿼리 | 없음 | 상태 008 고정 + `srchSttusCdId` 조건이 함께 있어 다른 상태로 검색하면 0건(의미 없는 조건). **PageBounds 미전달 → 페이징 없음** | XML:L281-353, CpocPlanServiceImpl.java:L126-128 |

- GenericMapper에 선언됐지만 XML에 없는 id: `save`, `duplchk` (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java:L17, L19). 따라서 상속 URL save.do / ajaxSave.do / ajaxDuplChk.do는 호출 시 MyBatis BindingException → Controller가 삼키고 실패 메시지.
- 상속 URL 중 SQL이 있어 **동작하는** 미사용 URL: updateSttus.do·ajaxUpdateSttus.do(updateSttus), ajaxInsert.do·ajaxUpdate.do·ajaxDelete.do(오버라이드된 insert/update/delete 전체 수행 — 알림 포함), ajaxView.do·listAll.do·ajaxList.do (7.1 B).
- **SQL Injection 위험 (`${}`)**: 전수 검색 결과 0건. (validator/cpoc/plan/CpocPlan.xml:L32, L40의 `${var:maxByte}`는 commons-validator 메시지 인자로 SQL과 무관)
- **잠재 위험 (확인 필요)**: 정렬 파라미터(CommonVO sortString)가 PageBounds를 통해 페이징 플러그인 ORDER BY에 들어감. 목록 헤더 `orderNm`(CpocPlanList.jsp:L69-74, 예: "CHK_DEPT_NM_SUM") — 플러그인 소스 부재로 이스케이프 여부 확인 불가 (시스템 공통).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut execution(* com.tyli.cpms..*Impl.*(..)) | CpocPlanServiceImpl 전 메서드 | @Transactional, 조회 readOnly | context-transaction.xml |
| 어노테이션 | GenericServiceImpl 클래스 레벨 @Transactional | 동일 (중복) | 하나로 통일 | GenericServiceImpl.java:L26 |
| insert.do 경계 | comFile(첨부 저장) → mapper.insert(selectKey 채번) → comSavePlan(부서 INSERT 반복) → 확정이면 **알림 스레드 start()** | 한 트랜잭션 | 알림은 커밋 후 발송 | CpocPlanServiceImpl.java:L29-48 |
| update.do 경계 | comDeletePlan(부서 2종 DELETE) → comSavePlan → super.update(첨부 + UPDATE + 결재 no-op) → 확정이면 알림 스레드 | 한 트랜잭션 | 동일 | CpocPlanServiceImpl.java:L51-68 |
| delete.do 경계 | comDeletePlan → super.delete(첨부 삭제 "D" + 결재 "D" no-op + DELETE) | 한 트랜잭션 | 하위 결과 존재 시 삭제 거부 | CpocPlanServiceImpl.java:L71-74, GenericServiceImpl.java:L142-146 |
| 알림 스레드 | `new TrsmUtil().start()`가 트랜잭션 안에서 별도 스레드 실행 → 롤백돼도 CPW_201 발송, 발송 실패는 사용자에게 안 보임 | 확정 시 | 이벤트 기반 비동기(@TransactionalEventListener AFTER_COMMIT) | CpocPlanServiceImpl.java:L41-44, L61-64, TrsmUtil.java:L43, L68 |
| 배열 인덱스 의존 | chkDeptIdArr[i]와 chkDeptBgndeArr·insctrIdArr·insctrBgndeArr·chkDeArr·beforeChkYmArr·chkBgnymArr·chkEndymArr, edc* 6개 배열을 같은 인덱스로 사용 → 길이가 다르면 ArrayIndexOutOfBounds로 전체 롤백 | insert, update | 행 단위 DTO 리스트(@RequestBody) | CpocPlanServiceImpl.java:L78-106 |
| 중복 부서 → PK 위반 | 화면 fn_setChkDept는 새로 추가한 행에 `id="chk_"+deptId`를 붙이지 않아(교육부서 fn_setEdcDept는 붙임) 같은 부서를 다시 선택하면 중복 행 생성 → insertChkDept PK 위반 → 저장 실패(예외 삼킴, "저장 실패" 메시지만) | CPS_010301 | 서버에서 부서 중복 검증·명확한 오류 응답 | CpocPlanRegist.jsp:L246-250 vs L281-285, CREATE_TB_CPSOL.sql:L7050-7053 |
| 파일·DB 정합성 | 첨부 디스크 저장 후 DB 롤백 시 파일 잔존 | insert, update | 보상 정리 | |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 계획 PK (PLAN_ID) | selectKey `'POI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(PLAN_ID,5))),0)+1)` (BEFORE) — 동시 등록 시 같은 ID → PK 위반 | TB_CPOC_PLAN | DB 시퀀스 또는 채번 테이블(EgovTableIdGnr 대체). **PLAN_ID는 결과·조치·사후관리 전 테이블의 키로 전파되므로 형식('POI_'+숫자) 유지** (XML:L109-111) |
| 하위 부서 행 | 별도 순번 없음, PK(PLAN_ID, DEPT_ID) | TB_CPOC_PLAN_CHKDEPT, _EDUDEPT | 유지 (중복 검증 추가) |
| 첨부 UNITY_ID | 공통 FileService 채번 | 확인 필요 (context-idgen.xml) | 공통 파일 모듈 결정 따름 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpoc/plan/*")` (CpocPlanController.java:L24). 뷰 규칙: `tilessub/cpoc/plan/CpocPlan{List|View|Regist}`(GenericController.viewMapper), 팝업은 `tilespopup/cpoc/plan/CpocPlanPopup{List|View}` (CpocPlanController.java:L62, L95).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| (상속 list) | /cpoc/plan/list.do | GET/POST | String (뷰) | CpocPlanList (list, cpocPlanVO, ivo) | 메뉴 진입 (CPS_010301), Regist/View 목록 버튼 | GET /api/cpoc/plans?scope=my-dept&planYm&from&to&status&srchTy&srchWrd&page&size | 변경 | GenericController.java:L143-164 |
| (상속 search) | /cpoc/plan/search.do | GET/POST | String (뷰) | 동일 | CpocPlanList.jsp:L40 | 위와 동일 | 변경 | GenericController.java:L143 |
| (상속 regist) | /cpoc/plan/regist.do | GET/POST | String (뷰) | CpocPlanRegist (빈 VO, registFlag=insert) | CpocPlanList.jsp:L49, CpocPlanView.jsp:L155 | 제거 (React 신규 화면) | 제거 | GenericController.java:L228-236 |
| (상속 view + addViewReference) | /cpoc/plan/view.do | GET/POST | String (뷰) | CpocPlanView (cpocPlanVO, chkdlist, edcdlist, 검토정보) | CpocPlanList.jsp:L103, insert/update 후 리다이렉트 | GET /api/cpoc/plans/{planId} (부서 목록·검토정보 포함) — **10개 메뉴 공통 조회 API** | 변경 | GenericController.java:L203-218, CpocPlanController.java:L32-37 |
| (상속 modify + addViewReference) | /cpoc/plan/modify.do | GET/POST | String (뷰) | CpocPlanRegist (registFlag=update) | CpocPlanList.jsp:L101 (상태 001), CpocPlanView.jsp:L157 (calBtn: 001·006) | GET /api/cpoc/plans/{planId} 재사용 + `editable` 서버 계산 | 제거 | GenericController.java:L246-261, CpocPlanVO.java:L85-91 |
| (상속 insert, ServiceImpl 오버라이드) | /cpoc/plan/insert.do | POST (multipart) | ModelAndView (RedirectView) | 검증 실패 → Regist 뷰, 그 외 → redirect view.do + Flash | CpocPlanRegist.jsp:L489 (registFlag=insert, 임시저장/확정) | POST /api/cpoc/plans (본문: 계획 + chkDepts[] + edcDepts[] + fileId) → 201 | 변경 | GenericController.java:L308-332, CpocPlanServiceImpl.java:L28-48 |
| (상속 update, ServiceImpl 오버라이드) | /cpoc/plan/update.do | POST (multipart) | ModelAndView (RedirectView) | 동일 | CpocPlanRegist.jsp:L489 (registFlag=update) | PUT /api/cpoc/plans/{planId} (임시저장) + POST /api/cpoc/plans/{planId}/submit (확정 005·알림 분리) | 변경 | GenericController.java:L343-367, CpocPlanServiceImpl.java:L50-68 |
| (상속 delete, ServiceImpl 오버라이드) | /cpoc/plan/delete.do | POST | ModelAndView (RedirectView → list.do) | Flash 메시지 | CpocPlanRegist.jsp:L173 (수정 모드), CpocPlanView.jsp:L158 (calBtn 안) | DELETE /api/cpoc/plans/{planId} (상태 001·006이고 계획보고 미포함일 때만) | 변경 | GenericController.java:L407-425, CpocPlanServiceImpl.java:L70-74 |
| 추가 | /cpoc/plan/popup/list.do (/popup/search.do) | GET/POST | String (팝업 뷰) | CpocPlanPopupList (list, cpocPlanVO) | **CPC_010303** CpocPlanRprtRegist.jsp:L151 (파라미터 srchPlanRprtId) | GET /api/cpoc/plans/selectable?excludeReportId=&planYm&...&page&size (상태 008, 다른 계획보고 미포함) | 변경 | CpocPlanController.java:L40-63 |
| 추가 | /cpoc/plan/popup/ajaxList.do (/popup/ajaxSearch.do) | POST | JsonView (list, cpocPlanVO.pageTotalCnt) | 페이지 이동·검색 | CpocPlanPopupList.jsp:L194 | 위와 동일 | 변경 | CpocPlanController.java:L65-77 |
| 추가 | /cpoc/plan/popup/view.do | GET/POST | String (팝업 뷰) | CpocPlanPopupView (pvo, chkdlist, edcdlist → IncCpocPlanView) | **CPC_010303** CpocPlanRprtRegist.jsp:L189, CpocPlanRprtView.jsp:L110 | GET /api/cpoc/plans/{planId} 재사용 | 변경 | CpocPlanController.java:L80-96 |

- 선택 결과 전달: 팝업이 `opener.fn_setPlanDept(arr)`로 계획보고 화면에 선택 계획(planId, reprtDeptNm, planYm, 기간, 부서 요약)을 넘김 (CpocPlanPopupList.jsp:L281-282, CpocPlanRprtRegist.jsp:L156-185) → React 모달 + 상태 갱신.
- 화면 공통 include: `/goPagination.do`, `/file/fileUpload.do`, `/file/fileList.do` (CpocPlanList.jsp:L90, CpocPlanRegist.jsp:L160, CpocPlanView.jsp:L119, IncCpocPlanView.jsp:L117).
- IncCpocPlanView.jsp를 include하는 외부 JSP (모델 `pvo`·`chkdlist`·`edcdlist`를 각 외부 Controller가 CpocPlanService로 채움): blueit/cpms/WebContent/WEB-INF/jsp/cpoc/result/CpocResultRegist.jsp:L20, CpocResultView.jsp:L17, CpocResultPopupView.jsp:L15 / cpoc/flmg/CpocFlmgRegist.jsp:L29, CpocFlmgView.jsp:L24 / cpoc/flmgexmnt/CpocFlmgExmntRegist.jsp:L20, CpocFlmgExmntView.jsp:L17 / cpoc/flpmn/CpocFlpmnRegist.jsp:L32, CpocFlpmnView.jsp:L25 / cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L21, CpocFlpmnExmntView.jsp:L21, CpocFlpmnExmntPopupView.jsp:L15 / cpoc/sttus/CpocSttusRegist.jsp:L20, CpocSttusView.jsp:L17 → TO-BE에서 React 공통 컴포넌트 + `GET /api/cpoc/plans/{planId}` 하나로 통일.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cpoc/plan/listAll.do, searchAll.do | 전체 목록 | 동작함 (부서 조건은 SQL에 있음) | 제거 |
| /cpoc/plan/save.do, ajaxSave.do | save | XML에 `save` 없음 → 실패 | 제거 |
| /cpoc/plan/ajaxDuplChk.do | 중복 체크 | XML에 `duplchk` 없음 | 제거 |
| /cpoc/plan/updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | **SQL 존재 → 동작함. 검토(CPC_010302)를 거치지 않고 STTUS_CD_ID=CPW_212_008로 바꾸면 계획보고 선택 목록(listPlanSelect)에 바로 노출** | 제거. **즉시 차단 권장** |
| /cpoc/plan/ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON CRUD | 동작함 (오버라이드 전체 수행, 확정 알림 포함, 검증 없음) | 제거 |
| /cpoc/plan/ajaxList.do, ajaxListAll.do, ajaxView.do | JSON 조회 | ajaxView는 부서 범위 없이 planId로 조회 | 제거 (A의 API로 대체) |
| /cpoc/plan/exceldown.do | 엑셀 | 부모 구현 비어 있음(GenericController.java:L697-701). RSC 등록(CPS_010301_09, INSERT_CPSOL_MENU.sql:L530) | 제거 (요건 확인) |
| /cpoc/plan/exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpoc/plan/{동작}.do, /popup/* | /api/cpoc/plans REST, 하위 리소스 chk-depts / edc-depts, 선택용 /selectable |
| 공유 설계 | 메뉴마다 같은 SQL을 다른 URL·다른 모델명(cpocPlanVO/pvo)으로 사용, 외부 7개 Controller가 Service 직접 호출 | **계획 조회 API 1개를 10개 메뉴 공통**으로 쓰고, 편집 API는 CPS_010301 보고부서만, 선택 API는 CPC_010303 권한만 |
| 요청 파라미터 | @ModelAttribute VO + 병렬 배열 14개 | JSON @RequestBody, 부서 행 리스트 DTO |
| 응답 형식 | Tiles JSP, RedirectView+Flash, 팝업 JSON | 공통 응답 { code, message, data } |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds + pageTotalCnt (선택 팝업은 실제 페이징 없음) | page, size, totalCount (선택 API도 서버 페이징) |
| 날짜·숫자 | SQL에서 'YYYY-MM'/'YYYY-MM-DD' 변환, 저장 시 REPLACE로 '-' 제거 | ISO-8601 (YearMonth, LocalDate) |
| API 문서화 | 없음 | springdoc-openapi |
| 기존 URL 호환 | | CPC_010303 계획보고 화면과 동시 전환이 어려우면 popup URL 병행 유지 (미결) |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 요청 로깅, 미인증 시 /login.do forward, selectedMenuId 세션 저장, 시스템 로그 | *.do | Spring Security 인증 + 감사 로그 | CustomInterceptor.java:L169-216 (CpocResult 문서 7.3과 동일) |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 바인딩 금지 필드 없음 → suserId, suserBgnde, **sdeptId**, sdeptBgnde, sttusCdId, planId 모두 요청으로 덮어쓰기 가능 | 이 Controller | DTO로 바인딩 제한 | CpocPlanController.java:L98-103 |
| @SessionAttributes | Session | 메인·팝업이 같은 세션 VO 공유 | 전체 | 제거 (무상태 API) | L25 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| Controller try/catch 삼킴 | 팝업 조회 실패 시 빈 목록/빈 상세 (CpocPlanController.java:L55-59, L71-75, L88-92). 저장 실패는 Flash "저장 실패" + 예외 문구 일부 노출(StringUtil.getExceptionMsg) | 예외 전파 + 오류 응답 (PK 위반 등은 업무 메시지로 변환) |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 계획 첨부 | Regist 화면 `/file/fileUpload.do` import(pfileUnityId), insert는 ServiceImpl에서 comFile(.., "S"), update는 super.update에서 comFile | 공통 파일 모듈 설정 (확인 필요) | 공통 파일 API 선업로드 후 fileId 전달 (CpocPlanRegist.jsp:L160-163, CpocPlanServiceImpl.java:L30, GenericServiceImpl.java:L125) |
| 첨부 삭제 | delete 시 comFile(.., "D") | - | 계획 삭제 API에서 공통 파일 삭제 호출 (GenericServiceImpl.java:L143) |
| 첨부 조회 | `/file/fileList.do` import (View, IncCpocPlanView — 외부 14개 화면 포함) | - | GET /api/files?unityId= |
| 엑셀 | 해당 없음 — exceldown.do 상속(빈 구현), 화면 호출 없음. RSC는 등록됨 | - | 요건 확인 후 미제공 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. 계획보고 화면(CPC_010303)과 선택 팝업이 세션 VO를 공유하던 동작을 없애고 excludeReportId를 쿼리 파라미터로 전달 |
| 팝업 → 부모 창 콜백 | opener.fn_setPlanDept (CPC_010303), 공통 팝업 콜백 fn_setChkDept / fn_setEdcDept / fn_setInsctrUserInfo → React 모달 + 상태 갱신 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 (공통) | context-security.xml:L28-99 |
| URL 권한 등록 | 등록됨: list, search, view, regist, modify, insert, update, delete, exceldown (CPS_010301_01~09 → 메뉴 CPS_010301), popup/list, popup/search (CPS_010301_10~11 → **메뉴 CPC_010303에만 매핑**). **미등록**: popup/view.do, popup/ajaxList.do, popup/ajaxSearch.do, 상속 ajax*·updateSttus·listAll·save 등 | 화면에서 쓰는 모든 API를 권한 자원으로 등록, 미등록 기본 거부 | INSERT_CPSOL_MENU.sql:L522-532, L1897-1905, L1925-1926 |
| 메뉴별 권한 | CPS_010301 자원 → CPS_ 메뉴 권한 전체(ADMIN, MANAGE, **STOPRT(집행부서)**, CNFIT, COACH, INFPT, AUDIT, MNGMT). CPC_010303에 매핑된 popup/list·search → CPC_ 권한(ADMIN, MANAGE, CNFIT, COACH)만 | TO-BE: 계획 편집 = CPS_010301 권한 + 보고부서 본인, 계획 선택 = CPC_010303 권한, 계획 조회 = 사무지도 10개 메뉴 권한 합집합 | INSERT_CPSOL_MENU.sql:L3134-L3159 / blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L21 |
| ROLE_COACH 존재 여부 | 기본 데이터 스크립트에서 TB_COSY_AUTH의 ROLE_COACH(사무지도)·CNFIT 등 INSERT가 **주석 처리**. sqlRolesAndUrl은 TB_COSY_AUTH(USE_AT='Y')와 INNER JOIN → 스크립트 기준으로는 CPC_ 자원이 ADMIN·MANAGE에만 열림 — 운영 DB 확인 필요 | 운영 권한 데이터 확인 후 TO-BE 권한 모델 확정 | INSERT_COMSOL_BASIS.sql:L22-27, context-security.xml:L120-121 |
| 미등록 URL 처리 | sqlRolesAndUrl에 패턴이 없으면 권한 속성이 없어 인증만으로 실행될 수 있음 — **확인 필요** (CpocResult 문서 8.1과 같은 공통 문제). popup/view.do는 부서 범위 없이 모든 계획 상세를 반환 | 기본 거부(denyAll) + 명시 허용 | context-security.xml:L106-134 |
| 데이터 범위 | list만 `REPRT_DEPT_ID = #{sdeptId}`. view/modify/update/delete/popup/view는 planId만으로 처리 → **다른 부서 계획 열람·수정·삭제 가능(IDOR)** | 서버에서 planId 소유 부서 확인 (조회는 사무지도 담당·관련 부서 허용 규칙 별도) | CpocPlanMapper.xml:L46, L105, L164, L169 |
| sdeptId·suserId 위조 | CommonVO 세터 public + DISALLOWED_FIELDS 빈 배열 → `sdeptId` 파라미터로 다른 부서 목록 조회, insert/update 시 `suserId`·`sdeptId`로 보고자·보고부서 위조 가능 (확인 필요: 바인딩 순서) | DTO에 두지 않고 인증 정보에서 주입 | CommonVO.java:L126-141, L582, CpocPlanController.java:L98-103, CpocPlanMapper.xml:L136-139, L156-159 |
| 상태 전이 검증 | 수정·삭제 가능 여부(calBtn: 001·006)는 **화면에서만** 판단. update.do·delete.do·updateSttus.do는 현재 상태와 무관하게 처리 → 승인 완료(008)·계획보고 포함 계획도 수정·삭제·상태 변경 가능 | 서버에서 현재 상태 조회 후 허용 전이만 처리 (작성자: 001→001/005, 006→001/005, 삭제는 001·006) | CpocPlanVO.java:L85-91, CpocPlanView.jsp:L156-159, CpocPlanServiceImpl.java:L50-74 |
| 비밀번호 | hash="plaintext" (시스템 공통) | 공통 문서 | context-security.xml:L94 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로는 확인 필요 (공통)
- [ ] IDOR: planId만으로 다른 부서 계획 조회·수정·삭제 (8.1)
- [ ] 파라미터 위조: sdeptId(데이터 범위·보고부서), suserId(보고자), sttusCdId(상태) (8.1)
- [ ] 미사용 상속 URL updateSttus.do/ajaxUpdateSttus.do/ajaxInsert·ajaxUpdate·ajaxDelete 동작 → 즉시 차단
- [ ] 미등록 조회 URL(popup/view.do, popup/ajaxList.do) 권한 확인
- [ ] CSRF: @RequestMapping 메서드 미지정(GET으로도 insert/update/delete 가능)
- [ ] XSS: 계획내용(4000byte)·교육내용 자유입력 — React 출력 이스케이프
- [ ] 첨부 파일 경로·확장자 검증 (공통 파일 모듈)
- [ ] 오류 메시지에 예외 문구 노출 (StringUtil.getExceptionMsg)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpoc/plan 패키지에 @Scheduled, Quartz, JobLauncher 없음. 시스템 Quartz(cocm/quartz)에도 cpoc 참조 0건. 계획 확정 알림은 요청 처리 중 스레드 생성 (10장) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/plan/, blueit/cpms/src/main/java/com/tyli/cpms/cocm/quartz/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 계획 확정 알림 (CPW_201 "사무지도점검 계획 등록 알림", 양식 CPW_201_001 → 링크 메뉴 CPS_010301) | 메일 등 알림 채널 (TrsmEmail, TB_COSY_TRSM_*) | 송신 | TrsmUtil(Thread) | `jobChrgService.trsmChrgUserArr("CGI_002")` → `new TrsmUtil(); setTrsm("CPW_201", "", rcverIdArr); start();` (insert·update 중복 코드) | 이벤트(확정 저장 시) | 공통 알림 서비스 + 커밋 후 비동기, 실패 재시도·로그. **임시저장→확정→(반려 후)재확정마다 재발송**되는 현행 동작 유지 여부 확인 | CpocPlanServiceImpl.java:L38-45, L58-65 / INSERT_CPSOL_BASIS.sql:L183, L308 |
| 결재 연동 | 사내 결재 모듈 com.tyli.cpms.cosy.sanctn | - | GenericServiceImpl.update/delete가 getSanctnId/comSanctn 호출, insert는 주석 | 이 프로그램 화면은 `sanctnVriablNm`을 보내지 않아 **실제 결재 처리 없음**. 결재는 다음 단계 CpocPlanRprt(CPC_010303, 결재종류 CPW_00201)에서 수행되고, 결재 완료 콜백(sanctnAfterCall)이 이 프로그램이 만든 계획·부서를 TB_CPOC_RESULT 계열로 복사 | - | 이 프로그램은 결재 호출 제거. 복사 로직은 CpocPlanRprt 전환 문서 소관이나 **계획 부서 테이블 구조 변경 시 복사 SQL도 함께 수정** | CpocPlanServiceImpl.java:L31, L34 / SanctnServiceImpl.java:L73-76, L104-117 / CpocPlanRprtRegist.jsp:L13-16 / CpocPlanRprtServiceImpl.java:L85-126 / CpocPlanRprtMapper.xml:L224-267 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (Controller 전역) | SLF4J + 공통 예외 처리 |
| 접속·감사 로그 | CustomInterceptor.postHandle이 URL 접미어별 SysLog 저장 | 감사 로그 AOP/Interceptor 이관 |
| 알림 이력 | TrsmLogService (TrsmUtil 내부) | 공통 알림 서비스 이력 유지 |
| 개인정보 접속기록 | 해당 없음 (보고자·점검자 이름 표시 수준) — 요건 확인 필요 | - |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR, 수동 배포 (공통 기준선) | 시스템 공통 문서 따름 | **배포 순서 제약**: 이 프로그램과 CpocPlanExmnt, CpocPlanRprt, CpocResult, CpocFlmg, CpocFlmgExmnt, CpocFlpmn, CpocFlpmnExmnt, CpocSttus를 같은 릴리스로 배포(서비스·VO·IncCpocPlanView 공유) |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 계획 목록·선택 API 응답 시간 (행마다 스칼라 서브쿼리 6개, XMLAGG) | AS-IS 이하 | API 비교·부하 테스트 |
| NF-002 | 성능 | 계획 선택 API는 서버 페이징으로 응답 건수를 제한 (현행은 전체 건 반환) | page size 이하 | 데이터 누적 시나리오 테스트 |
| NF-003 | 정합성 | 확정 알림은 DB 커밋 성공 시에만 발송 | 롤백 시 발송 0건 | 장애 주입 테스트 |
| NF-004 | 정합성 | 동시 등록 시 PLAN_ID 중복 없음 | 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | CpocPlan 도메인 서비스(저장·확정·상태 검증·알림 대상), Mapper(@MybatisTest) 13개 SQL | 주요 분기 100% |
| API 비교 테스트 | 계획 목록·상세·선택 목록을 AS-IS와 비교 (XMLAGG 집계 문자열 포함) | 데이터 일치 |
| 공유 회귀 테스트 | 사무지도 10개 메뉴 화면 상단 계획 영역(IncCpocPlanView 대체 컴포넌트), CPC_010302 검토·CPC_010303 계획보고 선택·결재 완료 후 결과 복사 | 시나리오 통과 |
| SQL 결과 비교 | XMLAGG→LISTAGG 등 변경 SQL | 100% 일치 |
| 보안 점검 | 8.2 (IDOR, 상태 위조, 미사용 URL) | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | CpocPlanController의 GenericController 상속을 제거하고 7.1(A)의 11개 URL 기능만 명시적 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | CpocPlanServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 첨부는 공통 파일 서비스 조합으로, 결재(sanctn) 호출은 제거한다 | 5.1, 5.2, 10 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap 반환·파라미터를 목록 DTO와 부서 행 DTO로 대체한다 | 5.1, 6.2 | TC-EGV-003 | |
| REQ-EGV-004 | 예외 삼킴을 없애고 업무 예외 + HTTP 상태 코드로 성공·실패를 구분한다 (PK 위반은 "중복 부서" 업무 오류로) | 5.1, 7.4, 6.3 | TC-EGV-004 | |
| REQ-EGV-005 | commons-validator 폼 cpocPlanVO(계획년월·기간 필수·날짜형식, 제목 500byte, 내용 4000byte)를 Bean Validation으로 옮기고 기간 시작≤종료 검증을 서버에 추가한다 | 3.1, validator/cpoc/plan/CpocPlan.xml | TC-EGV-005 | |
| REQ-DAT-001 | CpocPlanMapper.xml SQL 13개를 이관하고 결과가 AS-IS와 같아야 한다 (XMLAGG 문자열 집계 포함) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 계획 저장은 계획·점검대상부서·교육대상부서를 하나의 트랜잭션으로 처리하고, 병렬 배열 대신 행 단위 DTO 리스트로 받으며 부서 중복을 서버에서 검증한다 | 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | PLAN_ID MAX+1 채번을 동시성 안전 방식으로 바꾸되 'POI_'+숫자 형식은 유지한다 (하위 테이블 키 전파) | 6.4, 공유 현황 데이터 흐름 | TC-DAT-003 | |
| REQ-DAT-004 | 계획 수정 시 보고자·보고부서(REPRTER_ID, REPRT_DEPT_ID)를 수정자 값으로 덮어쓰지 않는다 (최초 작성자 유지, 수정자는 UPD_USER_ID에만) | 6.2 update | TC-DAT-004 | |
| REQ-DAT-005 | 계획 삭제는 상태 001·006이고 계획보고(TB_CPOC_PLAN_RPRT_CHKDEPT)·결과(TB_CPOC_RESULT)에 참조가 없을 때만 허용한다 (공유: 하위 단계 고아 데이터 방지) | 6.2 delete, 6.3 | TC-DAT-005 | |
| REQ-DAT-006 | 계획 선택 목록은 서버 페이징을 적용하고, 의미 없는 srchSttusCdId 조건을 제거한다 | 6.2 listPlanSelect, 5.1 PageBounds | TC-DAT-006 | |
| REQ-WEB-001 | 계획 목록 API는 로그인 사용자 부서(보고부서) 범위로 계획년월·기간·상태·제목/내용 검색과 페이징을 지원한다 | 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | **계획 조회 API(상세 + 점검·교육대상부서 + 검토정보)는 사무지도 10개 메뉴가 공통으로 쓰도록 하나로 설계**하고, 외부 7개 프로그램은 CpocPlanService 직접 호출 대신 이 API(또는 공개 도메인 서비스 인터페이스)를 쓴다 (공유) | 공유 현황, 7.1 view/popup/view | TC-WEB-002 | |
| REQ-WEB-003 | 계획 저장 API(임시저장)와 확정 API를 분리하고, 확정 시 상태 005 전환과 CGI_002 담당자 알림을 수행한다 | 7.1 insert/update, 10 | TC-WEB-003 | |
| REQ-WEB-004 | 계획보고(CPC_010303)용 선택 API는 상태 008이면서 다른 계획보고에 포함되지 않은 계획만 반환하고, 수정 중인 계획보고 ID는 제외 대상에서 뺀다 (공유) | 7.1 popup/list | TC-WEB-004 | |
| REQ-WEB-005 | 계획 삭제 API를 제공하고 첨부를 함께 삭제한다 | 7.1 delete, 7.5 | TC-WEB-005 | |
| REQ-WEB-006 | 상속으로 생긴 미사용 URL(updateSttus, ajaxUpdateSttus, ajaxInsert, ajaxUpdate, ajaxDelete, save, listAll, ajax*, exceldown*)은 만들지 않는다 | 7.1 (B) | TC-WEB-006 | |
| REQ-WEB-007 | 계획 첨부를 공통 파일 API와 연계한다 | 7.5 | TC-WEB-007 | |
| REQ-WEB-008 | IncCpocPlanView 공통 조각을 React 공통 컴포넌트로 만들고 외부 14개 화면은 계획 조회 API로 데이터를 받는다 (공유) | 7.1 하단, 공유 현황 | TC-WEB-008 | |
| REQ-SEC-001 | 메뉴별 권한을 분리한다: 계획 편집(등록·수정·확정·삭제)은 CPS_010301 권한 + 보고부서 본인, 계획 선택 API는 CPC_010303 권한, 계획 조회 API는 사무지도 10개 메뉴 권한 합집합 (공유) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | planId로 접근하는 편집 API에서 소유 부서를 서버에서 확인한다 (IDOR 차단) | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | suserId·sdeptId·sttusCdId는 요청 값으로 받지 않고 인증 정보·서버 상태 전이 규칙(001/006에서만 수정·확정·삭제)으로만 결정한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 화면에서 쓰는 모든 API(popup/view, popup/ajaxList 포함)를 권한 자원으로 등록하고 미등록 URL은 기본 거부한다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 상태 변경 API는 POST/PUT/DELETE로만 허용한다 | 8.2 | TC-SEC-005 | |
| REQ-SEC-006 | 운영 DB의 ROLE_COACH 등 사무지도 권한 존재 여부를 확인해 TO-BE 권한 매핑에 반영한다 | 8.1 ROLE_COACH | TC-SEC-006 | |
| REQ-INT-001 | 확정 알림(CPW_201)은 트랜잭션 커밋 후 비동기로 발송하고 실패를 기록한다 | 6.3, 10 | TC-INT-001 | |
| REQ-INT-002 | 계획 부서 테이블 구조를 바꿀 경우 CpocPlanRprt 결재 완료 복사(insertResultInfo)와 함께 검증한다 (공유) | 10, 공유 현황 데이터 흐름 | TC-INT-002 | |
| REQ-LOG-001 | 시스템 접속 로그를 TO-BE API에도 같은 처리코드로 남긴다 | 7.3, 11 | TC-LOG-001 | |
| REQ-BLD-001 | CpocPlan과 이를 참조하는 8개 프로그램(CpocPlanExmnt, CpocPlanRprt, CpocResult, CpocFlmg, CpocFlmgExmnt, CpocFlpmn, CpocFlpmnExmnt, CpocSttus)을 같은 릴리스로 전환·배포한다 (공유) | 12, 15.1 | TC-BLD-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — Java 참조**: CpocPlanService(view/listChkDept/listEdcDept)를 7개 Controller가 주입해 사용하고 CpocPlanVO를 CpocPlanExmntVO·CpocPlanRprtVO가 상속. CPS_010301 요구로 Service 시그니처·VO 필드·SQL 컬럼 별칭(CHK_DEPT_NM 등)을 바꾸면 CPC_010302~CPS_010310 전 화면의 계획 영역과 CPC_010302 검토 저장이 깨짐 | 상 | 상 | 계획 조회 API·도메인 서비스 인터페이스를 먼저 고정, VO 상속 대신 DTO 분리 (REQ-WEB-002, REQ-BLD-001) | |
| RSK-002 | **공유로 인한 변경 영향 — IncCpocPlanView.jsp**: 15개 JSP가 include하며 모델명 `pvo`, `chkdlist`, `edcdlist`에 의존. 이 프로그램 자체 View는 `cpocPlanVO`를 쓰므로 한쪽만 고치기 쉬움 | 중 | 중 | React 공통 컴포넌트로 대체 (REQ-WEB-008) | |
| RSK-003 | **공유로 인한 변경 영향 — 팝업 URL/선택 조건**: popup/list·ajaxList·view는 CPC_010303 계획보고 화면 전용인데 이 패키지에 있음. CPS_010301 요구로 VO 검색 필드(srchPlanYm 등)나 SQL 상태 조건을 바꾸면 계획보고 선택 목록이 바뀜. 또한 선택 목록의 "다른 계획보고 미포함" 조건이 TB_CPOC_PLAN_RPRT_CHKDEPT(CpocPlanRprt 소유 테이블)에 의존 | 상 | 중 | 선택 API 계약 문서화, CpocPlanRprt와 회귀 테스트 (REQ-WEB-004) | |
| RSK-004 | **공유로 인한 변경 영향 — 하위 데이터 복사·키 전파**: 결재 완료 시 CpocPlanRprt가 이 프로그램의 PLAN/CHKDEPT/EDUDEPT를 RESULT 계열로 복사하고 PLAN_ID가 결과·조치·사후관리 전 테이블 키가 됨. 계획 테이블 구조·PLAN_ID 형식 변경, 또는 승인 후 계획 수정·삭제(서버 상태 검증 없음)는 결과와 계획 불일치·고아 결과를 만듦 | 상 | 중 | 상태 검증·참조 확인 후 삭제 (REQ-DAT-005, REQ-SEC-003, REQ-INT-002) | |
| RSK-005 | **공유로 인한 변경 영향 — 권한**: popup/list 자원 ID는 CPS_010301_10인데 CPC_010303 메뉴에만 매핑, popup/view는 미등록. TO-BE에서 메뉴 단위 권한을 엄격히 적용하면 CPC_010303 화면의 계획 상세 팝업과 외부 화면의 계획 조회가 차단될 수 있음 | 상 | 중 | 조회/편집/선택 권한 분리 설계 (REQ-SEC-001, REQ-SEC-004) | |
| RSK-006 | 미사용 상속 URL(updateSttus.do 등)로 검토 없이 계획을 완료(008) 처리 → 계획보고 선택 목록에 노출 | 상 | 중 | 즉시 차단, TO-BE 미구현 (REQ-WEB-006) | |
| RSK-007 | 트랜잭션 안에서 알림 스레드 시작 → 롤백돼도 CPW_201 발송 | 중 | 중 | 커밋 후 발송 (REQ-INT-001) | |
| RSK-008 | 수정 시 보고자·보고부서가 수정자로 바뀌어 반려 알림·목록 범위가 달라짐 | 중 | 중 | REQ-DAT-004 | |
| RSK-009 | 화면 버그로 같은 점검대상부서 중복 선택 시 PK 위반, 사용자에게 원인 미표시 | 하 | 중 | 서버 중복 검증·업무 오류 메시지 (REQ-DAT-002) | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 미등록 URL(popup/view, popup/ajaxList)이 운영에서 인증 사용자 전체에 열려 있는지 | 8.1 | 개발팀 | | 미결 | |
| 3 | 운영 DB에 ROLE_COACH(사무지도) 권한이 존재하는지, CPC_ 메뉴 실제 사용자 | 8.1 | 운영팀 | | 미결 | |
| 4 | 계획 수정 시 보고자(REPRTER_ID)를 수정자로 바꾸는 현행 동작이 의도인지 | 6.2 | 업무 담당 | | 미결 | |
| 5 | 승인반려(006) 후 재확정 시 CGI_002 재알림, 계획보고 결재반려(004) 시 계획을 다시 선택 가능하게 할지(현행은 해당 계획보고를 수정·삭제해야 풀림) | 10, 6.2 listPlanSelect | 업무 담당 | | 미결 | |
| 6 | @SessionAttributes 공유 시 CPC_010303 팝업 요청이 같은 세션의 CPS_010301 화면 VO를 덮어쓰는지 | 2.2, 7.3 | 개발팀 | | 미결 | |
| 7 | 엑셀 다운로드(RSC CPS_010301_09 등록, 구현 없음) 요건 | 7.5 | 업무 담당 | | 미결 | |
| 8 | 라이브러리 버전 (WEB-INF/lib 저장소 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpocPlanController extends GenericController | CpocPlanQueryController(조회 — 10개 메뉴 공통, 선택 목록) + CpocPlanCommandController(편집 — CPS_010301 보고부서) |
| CpocPlanServiceImpl extends GenericServiceImpl | CpocPlanService (@Service, @Transactional) — 외부 프로그램은 조회 전용 인터페이스만 의존 |
| CpocPlanMapper (egov @Mapper) | MyBatis @Mapper |
| CpocPlanVO (CpocPlanExmntVO·CpocPlanRprtVO가 상속) | 계획 DTO, 부서 행 DTO, 저장 커맨드 DTO, 검색 조건 DTO (상속 해소) |
| 병렬 배열 chkDeptIdArr 외 13개 | chkDepts[] / edcDepts[] 리스트 |
| TrsmUtil.start() | 알림 이벤트 + AFTER_COMMIT 리스너 |
| IncCpocPlanView.jsp | React 계획 요약 공통 컴포넌트 |
| Tiles 뷰 / 팝업 opener 콜백 | 제거 (React 모달) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMap, EgovMessageSource, EgovUserDetailsHelper(간접), EgovIdGnrService(간접)
- [x] import javax.servlet, javax.annotation.Resource
- [x] `${` 검색: SQL 0건 (validator 메시지 인자 2건은 무관)
- [x] Oracle 종속: ROWNUM, XMLAGG/XMLELEMENT/EXTRACT, NVL, TO_CHAR/TO_DATE, SUBSTR/TO_NUMBER, REPLACE, SYSDATE
- [x] 뷰 반환: list/view/regist/modify + 팝업 2종
- [x] 외부 참조: Service 7곳, VO 상속 2곳, JSP include 14곳(외부), 팝업 호출 2곳(CpocPlanRprt), 테이블 참조 Mapper 9개
- [x] 배치 0건, 연계: 알림(TrsmUtil CPW_201), 결재 없음(다음 단계 CpocPlanRprt에서 결재·결과 복사)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 계획 조회 DTO·API 계약 확정 (10개 메뉴 공통, 선택 목록 포함)
2. 도메인 서비스 작성 (저장·확정·삭제 상태 검증, 알림 이벤트, PLAN_ID 채번)
3. Mapper XML 이관 (EgovMap 제거, 선택 목록 페이징, update 보고자 컬럼 정리)
4. REST Controller (조회/편집/선택 분리, 권한·소유 부서 검증)
5. 참조 프로그램(CpocPlanExmnt, CpocPlanRprt, CpocResult, CpocFlmg, CpocFlmgExmnt, CpocFlpmn, CpocFlpmnExmnt, CpocSttus)과 함께 회귀 테스트·배포
