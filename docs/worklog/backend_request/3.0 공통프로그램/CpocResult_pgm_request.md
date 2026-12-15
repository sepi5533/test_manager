# CpocResult 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 7개)

화면-프로그램 매핑서 3장 No.3. `CpocResultController`(`/cpoc/result/*`)는 사무지도점검 결과(점검결과·교육결과·조치요구·근무지원·사용경비) 데이터를 관리하는 프로그램이며, 아래 7개 메뉴가 **URL 호출**, **JSP include**, **Service/Mapper/VO 직접 참조**의 세 가지 방식으로 공유한다. 메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L156(CPS_010000 내부통제 점검), L167(CPS_010300 사무지도점검), L171-L177.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_010304 | 내부통제 점검 > 사무지도점검 > 사무점검 결과보고 (L171) | 현업 CPS (보고부서) | **진입** (메인 프로그램) + 팝업 + ajax | /cpoc/result/list.do, search.do, modify.do, view.do, update.do, popup/chkModify.do, popup/chkUpdate.do, popup/edcModify.do, popup/edcUpdate.do, popup/chkView.do, popup/edcView.do, popup/chkResultDeptList.do, popup/chkResultDeptSearch.do(확인 필요), popup/ajaxChkResultDeptList.do, ajaxChkDeptInsert.do, ajaxChkDeptDelete.do, ajaxEdcDeptInsert.do, ajaxEdcDeptDelete.do | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/result/CpocResultList.jsp:L40, L95, L97 / CpocResultRegist.jsp:L382, L521, L535, L585, L597, L645, L657, L668, L1095 / CpocResultView.jsp:L359, L361, L372, L379 / CpocResultChkRegistPopup.jsp:L151, L205 / CpocResultEdcRegistPopup.jsp:L100, L122 / CpocResultChkDeptListPopup.jsp:L133 |
| CPS_010305 | 내부통제 점검 > 사무지도점검 > 점검조치 보고 (L172) | 현업 CPS | **include**(IncCpocResultView.jsp) + 팝업 + **Service 직접 호출** | /cpoc/result/popup/chkView.do, popup/edcView.do / CpocFlmgController → CpocResultService.view·listChkDept·listEdcDept | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/flmg/CpocFlmgRegist.jsp:L38, L128, L135 / CpocFlmgView.jsp:L33, L146, L153 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flmg/CpocFlmgController.java:L28, L43-45 |
| CPS_010306 | 내부통제 점검 > 사무지도점검 > 점검조치 검토 (L173) | 현업 CPS | include + 팝업 + Service 직접 호출 | /cpoc/result/popup/chkView.do, popup/edcView.do / CpocFlmgExmntController → CpocResultService | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/flmgexmnt/CpocFlmgExmntRegist.jsp:L29, L127, L134 / CpocFlmgExmntView.jsp:L26, L99, L106 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flmgexmnt/CpocFlmgExmntController.java:L38, L53-55 |
| CPS_010307 | 내부통제 점검 > 사무지도점검 > 사후관리 등록 (L174) | 현업 CPS | include + 팝업 + Service 직접 호출 | /cpoc/result/popup/chkView.do, popup/edcView.do / CpocFlpmnController → CpocResultService | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/flpmn/CpocFlpmnRegist.jsp:L41, L152, L159 / CpocFlpmnView.jsp:L34, L173, L180 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flpmn/CpocFlpmnController.java:L30, L50-52 |
| CPS_010308 | 내부통제 점검 > 사무지도점검 > 사후관리 검토 (L175) | 현업 CPS | include + 팝업 + Service 직접 호출 | /cpoc/result/popup/chkView.do, popup/edcView.do / CpocFlpmnExmntController → CpocResultService | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntRegist.jsp:L30, L215, L222 / CpocFlpmnExmntView.jsp:L30, L187, L194 / CpocFlpmnExmntPopupView.jsp:L24, L176, L183 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flpmnexmnt/CpocFlpmnExmntController.java:L40, L57-59 |
| CPC_010309 | 내부통제 점검 > 사무지도점검 > 사무점검 결과 (L176) | 기타 (사무지도 담당 CPC_ 메뉴, ROLE_COACH 등) | **팝업** (결과보고에 넣을 점검결과 선택·조회) | /cpoc/result/popup/list.do, popup/search.do(확인 필요), popup/ajaxList.do, popup/view.do (+ PopupView 안에서 popup/chkView.do, popup/edcView.do) | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/resultrprt/CpocResultRprtRegist.jsp:L221, L259 / CpocResultRprtView.jsp:L154 / blueit/cpms/WebContent/WEB-INF/jsp/cpoc/result/CpocResultPopupList.jsp:L194 / CpocResultPopupView.jsp:L408, L415 |
| CPS_010310 | 내부통제 점검 > 사무지도점검 > 사무점검 현황 (L177) | 현업 CPS (조회) + 사무지도 담당(수정, CPC_010310_06/07) | include + 팝업 + ajax + Service·**Mapper 직접 호출** | 조회: popup/chkView.do, popup/edcView.do / 수정: popup/chkModify.do, popup/edcModify.do(→chkUpdate/edcUpdate), ajaxEdcDeptInsert.do, ajaxEdcDeptDelete.do / CpocSttusController → CpocResultService, CpocSttusServiceImpl → CpocResultMapper | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/sttus/CpocSttusView.jsp:L26, L354, L361 / CpocSttusRegist.jsp:L582, L596, L640, L652 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/sttus/CpocSttusController.java:L43, L66-71 / CpocSttusServiceImpl.java:L22, L40-41, L57, L72, L91, L108 |

**Java 수준 공유(화면 URL 외)** — 변경 시 반드시 함께 확인할 지점:

| 공유 대상 | 사용하는 쪽 | 사용 내용 | 출처 |
|---|---|---|---|
| CpocResultService.view / listChkDept / listEdcDept | CpocFlmgController, CpocFlmgExmntController, CpocFlpmnController, CpocFlpmnExmntController, CpocSttusController | 화면 상단 "점검결과" include(IncCpocResultView.jsp)용 모델 `rvo`, `resultChkdlist`, `resultEdcdlist` 생성 | 위 표의 Controller 출처 |
| CpocResultService.listWorkDept / listExpnDept | CpocSttusController | 근무지원·사용경비 목록 | CpocSttusController.java:L70-71 |
| CpocResultMapper (deleteWorkDept, deleteExpnDept, updateChkDeptResult, updateEdcDeptResult, insertWorkDept, insertExpnDept) | CpocSttusServiceImpl | 사무점검 현황 수정 시 결과 데이터를 **CpocResultMapper로 직접 갱신** (CpocResultServiceImpl.comSaveResult와 로직 중복) | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/sttus/CpocSttusServiceImpl.java:L22, L40-108 |
| CpocResultVO (상속) | CpocFlmgVO extends CpocResultVO, CpocFlmgExmntVO extends CpocFlmgVO, CpocSttusVO extends CpocResultVO | 필드·getter 변경 시 4개 프로그램의 바인딩·SQL 파라미터가 함께 바뀜 | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flmg/CpocFlmgVO.java:L5, blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flmgexmnt/CpocFlmgExmntVO.java:L5, blueit/cpms/src/main/java/com/tyli/cpms/cpoc/sttus/CpocSttusVO.java:L5 |
| IncCpocResultView.jsp | 9개 JSP (flmg 2, flmgexmnt 2, flpmn 2, flpmnexmnt 3) + CpocSttusView | 결과 요약 공통 조각 | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/result/IncCpocResultView.jsp |
| 데이터 생성 | CpocPlanRprt(계획보고 승인)가 TB_CPOC_RESULT 행을 INSERT | 이 프로그램은 INSERT/DELETE SQL이 없고 생성된 결과 행을 UPDATE만 함 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpoc/planrprt/CpocPlanRprtMapper.xml:L224-L227 |
| 의존 (이 프로그램이 호출) | CpocPlanService.view / listChkDept / listEdcDept | addViewReference에서 계획 정보 조회 | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/result/CpocResultController.java:L33-34, L43-47 |

- `cpoc/resultrprt`(CpocResultRprt, CPC_010309 진입 프로그램)는 별개 프로그램이며 이 프로그램의 팝업(`popup/list.do`, `popup/view.do`)만 호출한다.

### 메뉴·파라미터별 동작 분기

같은 URL이라도 호출 메뉴·파라미터에 따라 동작이 달라지는 지점이다. 서버는 "어느 메뉴에서 왔는지"를 구분하지 않으므로(selectedMenuId는 세션에 메뉴ID만 기록, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L207-210) 분기는 모두 파라미터·JSP 선택으로 이루어진다.

| URL | 분기 조건 | 메뉴별 동작 | 출처 |
|---|---|---|---|
| list.do / search.do | 세션 부서 `sdeptId` | 보고부서(TB_CPOC_PLAN.REPRT_DEPT_ID)가 로그인 사용자 부서인 결과만 조회 — CPS_010304 전용 | CpocResultMapper.xml:L48, blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L135 |
| 목록 행 클릭 | 상태코드(클라이언트 판단) | 상태 없음/CPW_212_001(작성) → modify.do, 그 외 → view.do. 서버 검증 없음 | CpocResultList.jsp:L90-98 |
| update.do | 요청 파라미터 `sttusCdId` (버튼) | 임시저장 CPW_212_001 / 확정 CPW_212_008. 확정 + 조치요구 있음(rprtAt=Y) → 서버가 CPW_212_007(이행조치)로 바꾸고 해당 부서 사용자에게 알림(CPW_204), 조치요구 없음 → 사무지도점검 검토 담당자(CGI_002)에게 알림(CPW_205) | CpocResultRegist.jsp:L383-384, L780-782 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/result/CpocResultServiceImpl.java:L35-70 |
| popup/chkModify.do vs popup/chkView.do | 호출 JSP가 선택 | 같은 SQL(chkResultView, listChkDeptChrg). CPS_010304 등록·CPS_010310 수정 화면은 Modify(편집), 나머지 5개 메뉴는 View(읽기). **서버는 편집 권한을 구분하지 않음** | CpocResultController.java:L58-93 |
| popup/chkUpdate.do, popup/edcUpdate.do | 검증 폼명 | 컨트롤러가 VO에 `validateFormNm`을 chkDeptResultVO / edcDeptResultVO로 강제 설정 후 검증 | CpocResultController.java:L101, L173 |
| popup/chkModify.do 등 planId 출처 | 호출 화면 VO | CPS_010304: `${cpocResultVO.planId}`, CPS_010310: `${cpocSttusVO.planId}`, CPS_010305: `${cpocFlmgVO.planId}` | CpocResultRegist.jsp:L522, CpocSttusRegist.jsp:L583, CpocFlmgRegist.jsp:L129 |
| popup/list.do / popup/ajaxList.do | `srchResultRprtId` | 상태 CPW_212_008(완료)인 결과 중, 다른 결과보고(TB_CPOC_RESULT_RPRT_CHKDEPT)에 이미 포함된 계획을 제외. 수정 중인 결과보고 ID는 제외 대상에서 뺌. **부서 범위 제한 없음** (CPC_010309 전용) | CpocResultController.java:L323-360, CpocResultMapper.xml:L712-720 |
| ajaxChkDeptInsert/Delete | 호출 메뉴 | CPS_010304 등록 화면에서만 호출. CPS_010310 수정 화면은 교육대상부서(ajaxEdcDept*)만 호출 | CpocResultRegist.jsp:L585, L597 / CpocSttusRegist.jsp:L640, L652 |
| URL 권한 (popup/chkModify·chkUpdate·chkView·edcModify·edcUpdate·edcView) | 메뉴별 권한 매핑 | CPS_010304 자원(CPS_010304_10~15)을 CPS_010310에도 매핑한 뒤, CPS_010310에서는 ROLE_ADMIN/MANAGE/COACH 외 권한을 삭제. 그러나 같은 URL이 CPS_010304 메뉴로 ROLE_STOPRT(전 직원)에 이미 열려 있어 **실효 없음** (8.1) | INSERT_CPSOL_MENU.sql:L563-568, L2004-2009, L3188-3192, L3116-3117 |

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpocResultController (사용 메뉴 7개) / 프로그램: CpocResult (CpocResultController, CpocResultService, CpocResultServiceImpl, CpocResultMapper, CpocResultVO, CpocResultMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 11개(이 패키지) + include하는 다른 프로그램 JSP 10개는 React로 별도 전환 (JSP→React 요구사항 정의서 참조) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpocResultController(389줄), CpocResultService(63줄), CpocResultServiceImpl(296줄), CpocResultMapper(102줄), CpocResultVO(1837줄), CpocResultMapper.xml(754줄, SQL 33개 + selectKey 2개), 검증 규칙 validator/cpoc/result/CpocResult.xml(폼 3개) |
| 제외 범위 | 공통 베이스(GenericController/GenericServiceImpl), 첨부파일(FileService), 알림(TrsmUtil), 업무담당자(JobChrgUserService), 계획(CpocPlanService), 결과를 참조하는 다른 프로그램(CpocFlmg/FlmgExmnt/Flpmn/FlpmnExmnt/Sttus/ResultRprt) 본체 — 의존 관계만 기술 |
| 전환 원칙 | 업무 로직(결과 저장·확정 시 상태 전환·알림, 부서별 결과 상세)은 유지. **7개 메뉴가 같은 데이터를 다른 권한으로 보므로 TO-BE API는 "조회 API(공통)"와 "편집 API(권한 제한)"로 나눔** |
| 전제 조건 | DB 스키마(TB_CPOC_RESULT 계열 9개 테이블) 변경 없음, 운영 Oracle DB 그대로 사용 |
| 제약 사항 | 다른 5개 프로그램이 CpocResultService/Mapper/VO를 직접 참조하므로, 이 프로그램을 먼저 전환하면 참조 프로그램 컴파일·동작이 깨짐 → 동시 전환 또는 서비스 인터페이스 유지 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 사무지도점검 결과(RESULT) | 사무점검 계획(TB_CPOC_PLAN) 1건당 1건(PK PLAN_ID). 계획보고 승인 시 생성 |
| 점검대상부서(CHKDEPT) / 교육대상부서(EDUDEPT) | 결과 하위의 부서별 점검결과·교육결과 |
| 조치요구(FLMG/FLMGDTL) | 점검 결과 지적사항을 부서에 요구. 있으면 rprtAt=Y, 확정 시 상태 '이행조치' |
| 근무지원(WORKSP) / 사용경비(EXPNS) | 결과 하위 부가 정보 |
| 상태코드 CPW_212 | 001 작성, 006 승인반려, 007 이행조치, 008 완료 (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 출처: blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1, javax.annotation.Resource | jakarta.servlet 6.x, jakarta.annotation | 변경 | CpocResultController.java:L5-6, CpocResultServiceImpl.java:L5-6 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ (mybatis-spring-boot-starter) | 변경 | |
| 뷰 | JSP + Tiles3 (tilessub, tilespopup) | 제거 (REST + React) | 제거 | |
| 비동기 | TrsmUtil extends Thread (알림 발송 스레드 직접 생성) | @Async / 이벤트 + 트랜잭션 커밋 후 발송 | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/TrsmUtil.java:L43 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 컨텍스트 경로 | 확인 필요 |
| 세션 방식 | WAS 세션 + Spring Security(egov-security), session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpocResultVO.class)` — 메인 화면과 팝업 4종이 **같은 세션 키(cpocResultVO)** 를 공유. CpocResultVO 타입 모델(chkDeptResultVO, edcDeptResultVO 포함)이 세션에 저장될 수 있음 (확인 필요) (CpocResultController.java:L30, L64, L138) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpoc.result | 사무지도점검 결과 | 5 (Controller, Service, ServiceImpl, Mapper, VO) | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/result/ |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | GenericController/GenericServiceImpl/GenericMapper | 상속 대상 |
| sqlmap/mappers/oracle/cpoc/result | MyBatis XML | 1 | CpocResultMapper.xml |
| 의존: com.tyli.cpms.cpoc.plan / cobz.jobchrg / cosy.util.TrsmUtil / cocm.file | 계획 조회, 알림 수신자, 알림 발송, 첨부 | - | CpocResultController.java:L22-23, CpocResultServiceImpl.java:L11-14 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 2,687줄 | VO가 1,837줄(필드 155개, 배열 필드 37개) |
| Controller 수 / URL 수 | 1 / 직접 선언 19개(@RequestMapping 15개, 복수 매핑 포함) + addViewReference 오버라이드 + 상속 URL 28개 | 화면 실사용 URL 20개 (7.1 A, 복수 매핑 제외) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 33 (select 13, insert 7, update 6, delete 7 → 표 6.2) + selectKey 2 | MyBatis, `${}` 0건 |
| Spring 설정 XML 수 | 0 (프로그램 전용 없음) | 공통 설정 사용 |
| JSP 수 | 11 (이 패키지) + 이 프로그램 URL/Include를 쓰는 외부 JSP 14개 | |
| 배치 Job 수 | 0 | |
| 외부 라이브러리 수 | 0 (프로그램 전용 없음) | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException, EgovAbstractServiceImpl(부모) | 자체 업무 예외, 일반 @Service | - | 대체 | CpocResultController.java:L25-26 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap(목록 결과·SQL 파라미터 맵) | org.apache.ibatis @Mapper, DTO | Boot 관리 | 대체 | CpocResultMapper.java, CpocResultServiceImpl.java:L17 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds 페이징 (list, chkResultDeptList, listResultSelect) | PageHelper 또는 OFFSET/FETCH | 최신 | 대체 | CpocResultService.java:L7 |
| 4 | Apache Tiles 3 | 미확인 | 뷰 레이아웃 | - | - | 제거 | |
| 5 | commons-validator (springmodules) | 미확인 | 입력 검증 (폼 3개) | Bean Validation (그룹 3개) | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpoc/result/CpocResult.xml |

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
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 (*.do) — 결과내용·지적사항 등 4000byte 자유입력에 적용 | 출력 이스케이프(React) 또는 필터 재등록 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do 매핑 | /api/** REST | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms) | CpocResultMapper 스캔·XML 로딩 | mybatis.mapper-locations + @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice(*, rollback-for=Exception), pointcut *Impl.* | CpocResultServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, CustomInterceptor | 뷰·로그·로그인 체크 | 제거 / HandlerInterceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L40, L96, L118 |
| context-security.xml | sqlRolesAndUrl (TB_COSY_RSC·MENU_RSC·AUTH_MENU_RSC) | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-135 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 (민감정보는 마스킹) | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cpoc.resultInfo | "점검결과" | 팝업 제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L2493 |
| message-common.properties | cpw.cpoc.chkDept / cpw.cpoc.edcResultCdId | "점검대상부서" / "교육결과" | 팝업 제목 | messages.properties | message-common.properties:L2456, L2508 |
| (코드 하드코딩) | CPW_212_001/006/007/008, CPW_204, CPW_205, CGI_002 | 상태·알림종류·업무담당 코드 | 상태 전환·알림 | enum/상수 클래스 | CpocResultServiceImpl.java:L35-63, CpocResultVO.java:L189-195 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile(prod/dev=JNDI, local=DBCP) | Spring Profile (application-{profile}.yml) |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpocResultVO, CpocResultService> (사내 공통, eGov 의존) | 상속 | CpocResultController.java:L31 | 상속으로 28개 URL 생성, addViewReference 오버라이드로 view/modify/popup/view에 하위 목록 7종 추가 | 상속 제거, 명시적 @RestController (조회 API·편집 API 분리) | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpocResultServiceImpl.java:L20 / GenericServiceImpl.java:L27 | update 오버라이드에서 super.update 호출(첨부 comFile + 결재 + mapper.update) | 상속 제거, 첨부 서비스 조합 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpocResultMapper.java:L1-12 | 스캔 대상, list/view/update/updateSttus 상속 | MyBatis @Mapper | 하 |
| EgovMap | 반환형·파라미터 | Mapper 인터페이스 13곳, ServiceImpl.comSaveResult/updateChkDept (EgovMap에 put 후 insert/update) | 목록 결과, 동적 파라미터 맵 | 목록 DTO + 저장용 커맨드 DTO | 중 |
| EgovMessageSource | 주입(부모) | CpocResultController.java:L72, L91, L145 등 | 메시지 | Spring MessageSource | 하 |
| BaseException / EgovBizException | throws / catch (삼킴) | Controller 전 메서드 | 예외 선언·삼킴. ajax 4종은 resultCd/message를 주석 처리해 **성공·실패 응답 구분 없음** (L218-219, L239-240, L260-261, L281-282) | 업무 예외 + @RestControllerAdvice, 상태 코드 응답 | 중 |
| EgovPropertyService | 주입(부모) | GenericController.java:L49-50 | 직접 사용 없음 | - | 하 |
| PageBounds / PageList | 사용 | CpocResultController.java:L294-295, L335-336, L351-352 | 팝업 페이징 | 페이징 DTO | 하 |
| EgovUserDetailsHelper (간접) | CommonVO 필드 초기값 | CommonVO.java:L126 (suserId), L135 (sdeptId) | 등록자·부서 범위 | SecurityContextHolder 기반 주입 | 중 |
| ComDefaultBeanValidator (싱글톤) | 부모에서 호출 + 폼명 변경 | CpocResultController.java:L101-102, L173-174 / GenericController.java:L997-1012 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ComDefaultBeanValidator.java:L34-57 | 싱글톤 빈의 validatorFormName을 요청마다 바꿈 → **동시 요청 시 다른 폼 규칙으로 검증될 수 있음** (시스템 공통 문제, 이 프로그램은 폼 3개를 번갈아 써서 영향 큼) | Bean Validation 그룹 | 중 |
| EgovIdGnrService (간접) | 첨부파일 UNITY_ID | FileServiceImpl (comFile/comFileArr) | 첨부 ID 채번 | 공통 파일 모듈 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일(단건) | com.tyli.cpms.cocm.file (comFile) | Y | 결과 첨부(UNITY_ID), 점검부서·교육부서 상세 첨부 | 공통 파일 API | GenericServiceImpl.java:L125, CpocResultServiceImpl.java:L253, L274 |
| 첨부파일(다건) | comFileArr | Y | 조치요구 행별 첨부(flmgUnityIdArr_{부서}_{순번}) | 공통 파일 API (행별 파일 ID) | CpocResultServiceImpl.java:L115, CpocResultRegist.jsp:L235-237, blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileServiceImpl.java:L334-374 |
| 알림 | com.tyli.cpms.cosy.util.TrsmUtil (Thread) + TrsmFormService/TrsmEmail | Y | 확정 시 알림 (CPW_204 이행조치 요청, CPW_205 결과 등록) | 알림 서비스 + 트랜잭션 커밋 후 비동기 발송 | CpocResultServiceImpl.java:L66-70, blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L186-187 |
| 업무담당자 | com.tyli.cpms.cobz.jobchrg.JobChrgUserService.trsmChrgUserArr("CGI_002") | Y | 알림 수신자 | 이관 | CpocResultServiceImpl.java:L62 |
| 결재 | com.tyli.cpms.cosy.sanctn.SanctnService | Y | GenericServiceImpl.update에서 호출되나 `sanctnVriablNm` 요청 파라미터가 없어 **실제 동작 없음** | 호출 제거 | GenericServiceImpl.java:L126, L130, blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L74-76, L108-110 |
| 공통코드 | ct:comm (CPW_212 상태, CPW_213 점검결과, CPW_214 교육결과) | Y | 검색·라디오 | 공통코드 API | CpocResultList.jsp:L24, CpocResultRegist.jsp:L564, L630 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (시스템 공통 결정 따름) | 발주 기관 표준프레임워크 적용 의무 확인 필요 |
| 공유 구조 | ① 현행처럼 5개 프로그램이 Service/Mapper/VO 직접 참조 ② CpocResult 조회 API·도메인 서비스로 단일화 | ② 권장 | CpocSttusServiceImpl이 Mapper로 직접 결과를 쓰는 중복 로직 제거(15.1 RSK-002), VO 상속 해소 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local commons-dbcp | 공통 기준선 참조 | Hikari | 이 프로그램 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpoc/result/CpocResultMapper.xml | MyBatis | CpocResultMapper | 33 (+selectKey 2) | ROWNUM, XMLAGG/XMLELEMENT/EXTRACT 문자열 집계, NVL, TO_CHAR/TO_DATE, SYSDATE, REPLACE, SUM() OVER(PARTITION BY), `\|\|` | EgovMap→DTO, XMLAGG→LISTAGG 검토, MAX+1 채번 변경 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpoc/result/CpocResultMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (공유 메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPOC_RESULT, TB_CPOC_PLAN, PSN_USER_HIST, PSN_DEPT_HIST, COSY_CODE + 스칼라 서브쿼리 6개(CHKDEPT, EDUDEPT, PSN_DEPT) | list.do/search.do (CPS_010304) | ROWNUM=1, XMLAGG(XMLELEMENT).EXTRACT('//text()'), NVL, TO_CHAR(TO_DATE()), REPLACE | 없음 | `WHERE B.REPRT_DEPT_ID = #{sdeptId}` 부서 범위. 행마다 서브쿼리 6개 | XML:L5-70 |
| view | select (CpocResultVO) | TB_CPOC_RESULT, TB_CPOC_PLAN, HIST, CODE | view.do, modify.do, popup/view.do / **CpocFlmg·FlmgExmnt·Flpmn·FlpmnExmnt·Sttus Controller** | NVL, TO_CHAR | 없음 | 부서·권한 조건 없음 (planId만) | XML:L72-102 |
| update | update | TB_CPOC_RESULT | update.do, ajaxUpdate.do(상속) | SYSDATE, REPLACE | 없음 | STTUS_CD_ID·RPRT_AT·UNITY_ID 일괄 갱신 | XML:L104-117 |
| updateSttus | update | TB_CPOC_RESULT | updateSttus.do, ajaxUpdateSttus.do (상속, 화면 미사용) | - | 없음 | **화면에서 쓰지 않지만 SQL이 있어 호출 시 임의 상태로 변경됨** (8.2) | XML:L120-124 |
| listChkDept | select | RESULT, RESULT_CHKDEPT, PLAN_CHKDEPT, HIST | addViewReference / **5개 외부 Controller** | TO_CHAR(TO_DATE) | 없음 | 계획 부서와 결과 부서 비교 표시 | XML:L127-172 |
| chkResultView | select (VO) | RESULT, RESULT_CHKDEPT, HIST | popup/chkView, chkModify, chkUpdate | TO_CHAR | 없음 | | XML:L174-204 |
| insertChkDept | insert | TB_CPOC_RESULT_CHKDEPT | ajaxChkDeptInsert.do (CPS_010304) | SYSDATE | 없음 | 상태 확인 없이 즉시 INSERT | XML:L206-224 |
| deleteChkDept | delete | TB_CPOC_RESULT_CHKDEPT | ajaxChkDeptDelete.do | - | 없음 | **하위 CHKDEPT_CHRG(담당자) 미삭제 → 고아 행** | XML:L226-230 |
| updateChkDept | update | TB_CPOC_RESULT_CHKDEPT | popup/chkUpdate.do (CPS_010304, CPS_010310) | REPLACE, SYSDATE | 없음 | | XML:L233-250 |
| updateChkDeptResult | update | TB_CPOC_RESULT_CHKDEPT | update.do(comSaveResult) / **CpocSttusServiceImpl** | - | 없음 | 파라미터 EgovMap, 결과코드는 `request.getParameter("chkResultCdIdArr_"+부서ID)` | XML:L253-259, CpocResultServiceImpl.java:L81-89 |
| listChkDeptChrg | select | RESULT, CHKDEPT, CHKDEPT_CHRG, USER_HIST | popup/chk* | - | 없음 | | XML:L262-283 |
| insertChkDeptChrg / deleteChkDeptChrg | insert / delete | TB_CPOC_RESULT_CHKDEPT_CHRG | popup/chkUpdate.do (삭제 후 재입력) | - | 없음 | | XML:L285-303 |
| listEdcDept | select | RESULT, EDUDEPT, PLAN_EDUDEPT, HIST | addViewReference / **5개 외부 Controller** | TO_CHAR | 없음 | | XML:L306-345 |
| edcResultView | select (VO) | RESULT, EDUDEPT, HIST | popup/edcView, edcModify, edcUpdate | TO_CHAR | 없음 | | XML:L347-376 |
| insertEdcDept / deleteEdcDept | insert / delete | TB_CPOC_RESULT_EDUDEPT | ajaxEdcDeptInsert/Delete.do (CPS_010304, **CPS_010310**) | SYSDATE | 없음 | 상태 확인 없음 | XML:L378-402 |
| updateEdcDept | update | TB_CPOC_RESULT_EDUDEPT | popup/edcUpdate.do | REPLACE, SYSDATE | 없음 | | XML:L405-421 |
| updateEdcDeptResult | update | TB_CPOC_RESULT_EDUDEPT | update.do / **CpocSttusServiceImpl** | - | 없음 | | XML:L424-429 |
| listFlmgDept | select | RESULT, RESULT_FLMG, RESULT_FLMGDTL, HIST, CODE | addViewReference | TO_CHAR | 없음 | CpocSttus는 이 SQL 대신 CpocFlmgExmntService.listFlmgDtlDeptAll 사용 | XML:L432-479, CpocSttusController.java:L69 |
| insertFlmgDept | insert-select | TB_CPOC_RESULT_FLMG ← FLMGDTL GROUP BY | update.do | SYSDATE | 없음 | 상세 입력 후 부서 단위 집계 | XML:L481-500 |
| insertFlmgDeptDtl (+selectKey) | insert | TB_CPOC_RESULT_FLMGDTL | update.do | `NVL(MAX(SEQ_NO),0)+1` | 없음 | MAX+1 채번 (6.4) | XML:L502-522 |
| deleteFlmgDept / deleteFlmgDeptDtl | delete | FLMG / FLMGDTL (PLAN_ID 전체) | update.do (comDeleteResult) | - | 없음 | **저장할 때마다 조치요구 전체 삭제 후 재입력** — 조치 진행 데이터(MANER, RESULT_CD 등) 유실 위험 | XML:L524-532, CpocResultServiceImpl.java:L175-180 |
| listWorkDept | select | RESULT, WORKSP, HIST | addViewReference / **CpocSttusController** | TO_CHAR | 없음 | | XML:L535-559 |
| insertWorkDept (+selectKey) | insert | TB_CPOC_RESULT_WORKSP | update.do / **CpocSttusServiceImpl** | MAX+1, REPLACE(',' 제거) | 없음 | Service가 workSeqNo를 i+1로 넣지만 selectKey(BEFORE)가 덮어씀 | XML:L561-588, CpocResultServiceImpl.java:L146 |
| deleteWorkDept | delete | TB_CPOC_RESULT_WORKSP | update.do / **CpocSttusServiceImpl** | - | 없음 | 파라미터 String planId | XML:L590-593 |
| listExpnDept | select | RESULT, EXPNS, HIST | addViewReference / **CpocSttusController** | NVL, SUM() OVER(PARTITION BY) | 없음 | SUM_AM은 NULL 금액이 있으면 NULL (NVL이 합산 밖) | XML:L596-616 |
| insertExpnDept / deleteExpnDept | insert / delete | TB_CPOC_RESULT_EXPNS | update.do / **CpocSttusServiceImpl** | REPLACE | 없음 | 일련번호는 Service의 i+1 | XML:L618-645 |
| chkResultDeptList | select (PageBounds) | RESULT, PLAN, RESULT_CHKDEPT, HIST | popup/chkResultDeptList, ajaxChkResultDeptList (CPS_010304 조치요구 부서 선택) | TO_CHAR | 없음 | srch 조건 없음 (planId만) | XML:L648-666 |
| listResultSelect | select (PageBounds) | RESULT, PLAN, HIST, CODE, RPRT_CHKDEPT + 서브쿼리 6개 | popup/list, popup/ajaxList (CPC_010309) | ROWNUM, XMLAGG, NOT IN 서브쿼리 | 없음 | `NOT IN` 서브쿼리에 NULL PLAN_ID가 있으면 결과 0건 (확인 필요) | XML:L669-740 |
| trsmTargetList | select | RESULT, RESULT_FLMG, PSN_USER | update.do (확정 알림) | DISTINCT | 없음 | 조치요구 부서 재직자 전원 | XML:L743-752 |

- GenericMapper에 선언됐지만 XML에 없는 id: `save`, `insert`, `delete`, `duplchk` (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java). 따라서 상속 URL save.do / ajaxSave.do / **insert.do** / ajaxInsert.do / **delete.do** / ajaxDelete.do / ajaxDuplChk.do는 호출 시 MyBatis BindingException → Controller가 삼키고 실패 메시지. 그런데 insert.do, delete.do는 TB_COSY_RSC에 권한 자원으로 등록돼 있음(INSERT_CPSOL_MENU.sql:L559, L561) — 등록만 되고 동작하지 않는 URL.
- **SQL Injection 위험 (`${}`)**: 전수 검색 결과 0건.
- **잠재 위험 (확인 필요)**: 정렬 파라미터 `orderSegment/orderExpr`(CommonVO)가 PageBounds를 통해 페이징 플러그인 ORDER BY에 들어감. 목록 헤더 `orderNm`(CpocResultList.jsp:L68 등) — 플러그인 소스 부재로 이스케이프 여부 확인 불가 (공통).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut execution(* com.tyli.cpms..*Impl.*(..)) | CpocResultServiceImpl 전 메서드 | @Transactional, 조회 readOnly | context-transaction.xml |
| 어노테이션 | GenericServiceImpl 클래스 레벨 @Transactional | 동일 (중복) | 하나로 통일 | GenericServiceImpl.java:L26 |
| update.do 트랜잭션 경계 | comDeleteResult(4개 DELETE) → comSaveResult(부서 결과 UPDATE, 조치요구 첨부 저장 + INSERT, 근무지원·경비 INSERT) → super.update(첨부 + UPDATE) → **알림 스레드 start()** | 한 트랜잭션 | 알림은 커밋 후(@TransactionalEventListener AFTER_COMMIT) 발송 | CpocResultServiceImpl.java:L30-74 |
| 알림 스레드 | `new TrsmUtil().start()`가 트랜잭션 안에서 별도 스레드 실행 → DB 롤백돼도 알림 발송, 발송 실패는 사용자에게 안 보임 | 확정 시 | 이벤트 기반 비동기 + 실패 로그 | CpocResultServiceImpl.java:L66-70, TrsmUtil.java:L43, L68 |
| 배열 인덱스 의존 | flmgDeptIdArr[i]와 flmgDeptBgndeArr·requstCnArr·unityIdArr, work*/expn* 배열을 같은 인덱스로 사용 → 길이가 다르면 ArrayIndexOutOfBounds로 전체 롤백 | update.do | 행 단위 DTO 리스트(@RequestBody) | CpocResultServiceImpl.java:L119-171 |
| 즉시 반영 ajax | ajaxChkDeptInsert/Delete, ajaxEdcDeptInsert/Delete는 저장 버튼과 무관하게 즉시 커밋 → 화면에서 "임시저장" 없이 나가도 부서 추가·삭제가 남음 | CPS_010304, CPS_010310 | 결과 저장 API 하나로 부서 목록 포함 저장 또는 명시적 하위 리소스 API | CpocResultRegist.jsp:L585, L597 |
| 파일·DB 정합성 | 첨부 디스크 저장 후 DB 롤백 시 파일 잔존 | update, chkUpdate, edcUpdate | 보상 정리 | |
| 공유 영향 | CpocSttusServiceImpl이 같은 테이블을 자체 트랜잭션에서 CpocResultMapper로 갱신 | CPS_010310 | 도메인 서비스 단일화 | CpocSttusServiceImpl.java:L40-108 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 결과 PK (PLAN_ID) | 이 프로그램은 생성하지 않음. CpocPlanRprt가 계획 승인 시 INSERT | TB_CPOC_RESULT | 유지 (CpocPlanRprtMapper.xml:L224-227) |
| 조치요구 상세 SEQ_NO | selectKey `NVL(MAX(SEQ_NO),0)+1` (PLAN_ID, DEPT_ID 단위) | TB_CPOC_RESULT_FLMGDTL | 저장 시 전체 삭제 후 재입력 구조라 충돌 가능성은 낮으나 동시 저장 시 중복 가능 → 서비스에서 순번 부여 또는 시퀀스 (XML:L503-505) |
| 근무지원 SEQ_NO | selectKey MAX+1 (Service의 i+1 값은 무시됨) | TB_CPOC_RESULT_WORKSP | 동일 (XML:L562-564) |
| 사용경비 SEQ_NO | Service에서 i+1 | TB_CPOC_RESULT_EXPNS | 유지 (CpocResultServiceImpl.java:L164) |
| 첨부 UNITY_ID | unityIdGnrService + EgovFileScrty | 확인 필요 (context-idgen.xml) | 공통 파일 모듈 결정 따름 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpoc/result/*")` (CpocResultController.java:L29). 뷰 규칙: `tilessub/cpoc/result/CpocResult{List|View|Regist}`, 팝업은 `tilespopup/cpoc/result/CpocResult*Popup*` (L73, L92, L146, L164, L304, L345, L379).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| (상속 list) | /cpoc/result/list.do | GET/POST | String (뷰) | CpocResultList (list, cpocResultVO, ivo) | 메뉴 진입 (CPS_010304), Regist/View 목록 버튼 | GET /api/cpoc/results?scope=my-dept&chkYm&from&to&status&srchTy&srchWrd&page&size | 변경 | GenericController.java:L143-164 |
| (상속 search) | /cpoc/result/search.do | GET/POST | String (뷰) | 동일 | CpocResultList.jsp:L40 | 위와 동일 | 변경 | GenericController.java:L143 |
| (상속 view + addViewReference) | /cpoc/result/view.do | GET/POST | String (뷰) | CpocResultView (+ pvo, chkdlist, edcdlist, resultChkdlist, resultEdcdlist, flmgdlist, workdlist, expndlist) | CpocResultList.jsp:L97, update 후 리다이렉트 | GET /api/cpoc/results/{planId} (계획·하위 7종 포함, `include=` 파라미터로 선택) | 변경 | GenericController.java:L203-218, CpocResultController.java:L40-55 |
| (상속 modify + addViewReference) | /cpoc/result/modify.do | GET/POST | String (뷰) | CpocResultRegist | CpocResultList.jsp:L95, CpocResultView.jsp:L361 (calBtn: 작성·승인반려일 때만 표시) | GET /api/cpoc/results/{planId} 재사용 + 편집 가능 여부 `editable` 서버 계산 | 제거 | GenericController.java:L246-261, CpocResultVO.java:L189-195 |
| (상속 update, ServiceImpl 오버라이드) | /cpoc/result/update.do | POST | ModelAndView (RedirectView) | 검증 실패 → Regist 뷰, 그 외 → redirect view.do + Flash(resultCd, message) | CpocResultRegist.jsp:L1095 (임시저장/확정) | PUT /api/cpoc/results/{planId} (본문: 결과·부서결과·조치요구·근무지원·경비 리스트) + POST /api/cpoc/results/{planId}/confirm (상태 전환·알림 분리) | 변경 | GenericController.java:L343-367, CpocResultServiceImpl.java:L29-74 |
| 추가 | /cpoc/result/popup/chkView.do | GET/POST | String (팝업 뷰) | CpocResultChkViewPopup (chkDeptResultVO, chrglist) | **CPS_010304, 05, 06, 07, 08, 09, 10** (7개 메뉴 모두) | GET /api/cpoc/results/{planId}/chk-depts/{deptId} | 변경 | CpocResultController.java:L58-74 |
| 추가 | /cpoc/result/popup/chkModify.do | GET/POST | String (팝업 뷰) | CpocResultChkRegistPopup | CPS_010304(CpocResultRegist.jsp:L521), CPS_010310(CpocSttusRegist.jsp:L582) | 위 GET 재사용 | 제거 | L77-93 |
| 추가 | /cpoc/result/popup/chkUpdate.do | POST (multipart) | String (팝업 뷰, 결과 resultCd 포함) | 같은 팝업 재표시, 성공 시 opener.fn_setChkResultDept 호출 | CpocResultChkRegistPopup.jsp:L205 | PUT /api/cpoc/results/{planId}/chk-depts/{deptId} (담당자 목록 포함) | 변경 | L96-129 |
| 추가 | /cpoc/result/popup/edcView.do | GET/POST | String (팝업 뷰) | CpocResultEdcViewPopup | 7개 메뉴 모두 | GET /api/cpoc/results/{planId}/edc-depts/{deptId} | 변경 | L132-147 |
| 추가 | /cpoc/result/popup/edcModify.do | GET/POST | String (팝업 뷰) | CpocResultEdcRegistPopup | CPS_010304(CpocResultRegist.jsp:L535), CPS_010310(CpocSttusRegist.jsp:L596) | 위 GET 재사용 | 제거 | L150-165 |
| 추가 | /cpoc/result/popup/edcUpdate.do | POST (multipart) | String (팝업 뷰) | 같은 팝업, 성공 시 opener.fn_setEdcResultDept | CpocResultEdcRegistPopup.jsp:L122 | PUT /api/cpoc/results/{planId}/edc-depts/{deptId} | 변경 | L168-200 |
| 추가 | /cpoc/result/ajaxChkDeptInsert.do | POST | JsonView | 빈 모델 (성공/실패 구분 없음) | CpocResultRegist.jsp:L585 | POST /api/cpoc/results/{planId}/chk-depts (201/4xx) | 변경 | L203-221 |
| 추가 | /cpoc/result/ajaxChkDeptDelete.do | POST | JsonView | 동일 | CpocResultRegist.jsp:L597 | DELETE /api/cpoc/results/{planId}/chk-depts/{deptId} (담당자 하위 행 함께 삭제) | 변경 | L224-242 |
| 추가 | /cpoc/result/ajaxEdcDeptInsert.do | POST | JsonView | 동일 | CpocResultRegist.jsp:L645, **CpocSttusRegist.jsp:L640** | POST /api/cpoc/results/{planId}/edc-depts | 변경 | L245-263 |
| 추가 | /cpoc/result/ajaxEdcDeptDelete.do | POST | JsonView | 동일 | CpocResultRegist.jsp:L657, **CpocSttusRegist.jsp:L652** | DELETE /api/cpoc/results/{planId}/edc-depts/{deptId} | 변경 | L266-284 |
| 추가 | /cpoc/result/popup/chkResultDeptList.do (/chkResultDeptSearch.do) | GET/POST | String (팝업 뷰) | CpocResultChkDeptListPopup (pageUnit 10) | CpocResultRegist.jsp:L668 (조치요구 부서 선택) | GET /api/cpoc/results/{planId}/chk-depts?page&size | 변경 | L287-305 |
| 추가 | /cpoc/result/popup/ajaxChkResultDeptList.do (/ajaxChkResultDeptSearch.do) | POST | JsonView (list, cpocResultVO.pageTotalCnt) | | CpocResultChkDeptListPopup.jsp:L133 | 위와 동일 | 변경 | L308-320 |
| 추가 | /cpoc/result/popup/list.do (/popup/search.do) | GET/POST | String (팝업 뷰) | CpocResultPopupList | CPC_010309 CpocResultRprtRegist.jsp:L221 | GET /api/cpoc/results/selectable?excludeReportId=&chkYm&...&page&size (완료 상태만) | 변경 | L323-346 |
| 추가 | /cpoc/result/popup/ajaxList.do (/popup/ajaxSearch.do) | POST | JsonView | | CpocResultPopupList.jsp:L194 | 위와 동일 | 변경 | L348-360 |
| 추가 | /cpoc/result/popup/view.do | GET/POST | String (팝업 뷰) | CpocResultPopupView (view + addViewReference) | CPC_010309 CpocResultRprtRegist.jsp:L259, CpocResultRprtView.jsp:L154 | GET /api/cpoc/results/{planId} 재사용 | 변경 | L363-380 |

- 화면 공통 include: `/goPagination.do`, `/file/fileUpload.do`, `/file/fileUploadArr.do`, `/file/fileList.do`, IncCpocPlanView.jsp(계획 정보) — 공통/CpocPlan 소관.
- 이 프로그램 JSP를 include하는 외부 화면: IncCpocResultView.jsp (공유 현황 표). 이 조각이 쓰는 모델 `rvo`, `resultChkdlist`, `resultEdcdlist`는 **각 외부 Controller가 CpocResultService로 채움** → TO-BE에서 React 공통 컴포넌트 + `GET /api/cpoc/results/{planId}` 하나로 통일.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cpoc/result/listAll.do, searchAll.do | 전체 목록 | 동작함 (부서 범위 조건은 SQL에 있음) | 제거 |
| /cpoc/result/regist.do | 등록 화면 | RSC 등록(L557), 빈 VO로 Regist 뷰 표시 | 제거 |
| /cpoc/result/insert.do, ajaxInsert.do | insert | XML에 `insert` 없음 → 실패. insert.do는 RSC 등록(L559) | 제거 |
| /cpoc/result/save.do, ajaxSave.do | save | XML에 `save` 없음 | 제거 |
| /cpoc/result/delete.do, ajaxDelete.do | delete | XML에 `delete` 없음. delete.do는 RSC 등록(L561) | 제거 |
| /cpoc/result/ajaxDuplChk.do | 중복 체크 | XML에 `duplchk` 없음 | 제거 |
| /cpoc/result/updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | **SQL 존재 → 동작함. 상태 전이 검증·알림 없이 임의 STTUS_CD_ID로 변경 가능** | 제거. **즉시 차단 권장** |
| /cpoc/result/ajaxUpdate.do | JSON 수정 | 동작함 (update 오버라이드 전체 수행 — 알림 포함) | 제거 |
| /cpoc/result/ajaxList.do, ajaxListAll.do, ajaxView.do | JSON 조회 | ajaxView는 부서 범위 없이 planId로 조회 | 제거 (A의 API로 대체) |
| /cpoc/result/exceldown.do | 엑셀 | 부모 구현 비어 있음. RSC 등록(L562) | 제거 (요건 확인) |
| /cpoc/result/exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpoc/result/{동작}.do, /popup/* | /api/cpoc/results REST, 하위 리소스 chk-depts / edc-depts / flmg / worksp / expns |
| 공유 설계 | 메뉴마다 같은 URL을 다른 JSP에서 호출, 편집/조회 구분은 JSP 선택 | **조회 API는 7개 메뉴 공통**, 편집 API는 권한(보고부서·사무지도 담당)·상태 조건을 서버에서 검증 |
| 요청 파라미터 | @ModelAttribute VO + 동적 파라미터명(`chkResultCdIdArr_{부서ID}`, `comptAtArr_{부서ID}`, `edcResultCdIdArr_{부서ID}`, `flmgUnityIdArr_{부서}_{순번}`) | JSON @RequestBody, 행 단위 리스트 DTO |
| 응답 형식 | Tiles JSP, RedirectView+Flash, 팝업 재표시, ajax 빈 JSON | 공통 응답 { code, message, data } |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds + pageTotalCnt | page, size, totalCount |
| 날짜·숫자 | SQL에서 'YYYY-MM-DD'/'YYYY-MM' 변환, 저장 시 REPLACE로 '-'·',' 제거 | ISO-8601 + 숫자 타입 |
| API 문서화 | 없음 | springdoc-openapi |
| 기존 URL 호환 | | 7개 메뉴 동시 전환이 어려우면 병행 기간 .do 유지 (미결) |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 요청 로깅, 미인증 시 /login.do forward(**forward 후에도 true 반환 → 핸들러 계속 실행, 확인 필요**), selectedMenuId 세션 저장, 시스템 로그 | *.do | Spring Security 인증 + 감사 로그 | CustomInterceptor.java:L169-216 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 바인딩 금지 필드 없음 → suserId, **sdeptId**, sttusCdId 등 모두 요청으로 덮어쓰기 가능 | 이 Controller | DTO로 바인딩 제한 | CpocResultController.java:L382-387 |
| @SessionAttributes | Session | 메인·팝업이 같은 세션 VO 공유 | 전체 | 제거 (무상태 API) | L30 |
| request.getParameter 직접 사용 | Service | 동적 파라미터명 읽기 → Service가 HttpServletRequest에 의존 | update | DTO 리스트 | CpocResultServiceImpl.java:L81-82, L98 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| Controller try/catch 삼킴 | 조회 실패 시 빈 화면, 팝업 저장 실패 시 resultCd=F로 재표시 후 클라이언트가 chkModify로 다시 이동 (CpocResultChkRegistPopup.jsp:L150-151) | 예외 전파 + 오류 응답 |
| ajax 응답 | resultCd/message 주석 처리 → 클라이언트는 실패를 알 수 없음 | HTTP 상태 코드로 구분 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 결과 첨부 | Regist 화면 `/file/fileUpload.do` import, update 시 super.update → fileService.comFile(.., "S") | 공통 파일 모듈 설정 (확인 필요) | 공통 파일 API 선업로드 후 unityId 전달 (CpocResultRegist.jsp:L191, GenericServiceImpl.java:L125) |
| 조치요구 행별 첨부 | `/file/fileUploadArr.do` (pfileVriablNm=flmgUnityIdArr_{부서}_{순번}), ajax로 행 추가 시 `goAjaxHtml('/file/fileUploadArr.do')`, 저장 시 comFileArr가 fileVriablNmArr 순서로 unityIdArr 생성 | 동일 | 행 DTO에 fileId 포함 (CpocResultRegist.jsp:L235-237, L694-697, CpocResultServiceImpl.java:L115, L125) |
| 점검부서·교육부서 상세 첨부 | 팝업 multipart form, comFile | 동일 | 하위 리소스 API + 공통 파일 (CpocResultChkRegistPopup.jsp:L7, L107, CpocResultServiceImpl.java:L253, L274) |
| 첨부 조회 | `/file/fileList.do` import (View, 팝업 View, IncCpocResultView) | - | GET /api/files?unityId= |
| 엑셀 | 해당 없음 — exceldown.do 상속(빈 구현), 화면 호출 없음. RSC는 등록됨 | - | 요건 확인 후 미제공 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. 팝업(별도 창)과 메인 화면이 세션 VO를 공유하던 동작을 없애고 planId·deptId를 경로 변수로 전달 |
| 팝업 → 부모 창 콜백 | opener.fn_setChkResultDept / fn_setEdcResultDept / fn_setFlmgDept / fn_setChkDept → React 모달 + 상태 갱신 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 (공통) | context-security.xml:L28-99 |
| URL 권한 등록 | 등록됨: list, search, view, regist, modify, insert, update, delete, exceldown, popup/chkModify, chkUpdate, chkView, edcModify, edcUpdate, edcView, chkResultDeptList, chkResultDeptSearch (CPS_010304_01~17). **미등록**: popup/list.do, popup/search.do, popup/ajaxList.do, popup/view.do, popup/ajaxChkResultDeptList.do, ajaxChkDeptInsert/Delete, ajaxEdcDeptInsert/Delete, 상속 ajax* | 화면에서 쓰는 모든 API를 권한 자원으로 등록 | INSERT_CPSOL_MENU.sql:L554-570 |
| 미등록 URL 처리 | sqlRolesAndUrl에 패턴이 없으면 권한 속성이 없어 인증만으로(또는 CustomInterceptor 동작에 따라 미인증으로도) 실행될 수 있음 — **확인 필요**. 특히 ajaxEdcDeptInsert/Delete·ajaxChkDept*는 데이터 변경 URL | 기본 거부(denyAll) + 명시 허용 | context-security.xml:L106-134, CustomInterceptor.java:L196-198, L216 |
| 메뉴별 매핑 | CPS_010304_01~17 → CPS_010304. CPS_010304_10~15 → CPS_010310에도 매핑 후 ADMIN/MANAGE/COACH 외 삭제. 나머지 5개 메뉴(05~09)에는 이 프로그램 자원 매핑 없음 → chkView/edcView는 CPS_010304 권한으로 열림 | TO-BE 권한을 "결과 조회(7개 메뉴 공통)"와 "결과 편집(CPS_010304 보고부서, CPS_010310 사무지도 담당)"으로 분리 | L1929-1945, L2004-2009, L3188-3192 |
| 권한 축소 무력화 | sqlRolesAndUrl은 URL별로 모든 메뉴의 권한을 합침 → CPS_010310에서 STOPRT를 빼도 CPS_010304 메뉴를 통해 ROLE_STOPRT가 popup/chkModify·chkUpdate·edcModify·edcUpdate에 접근 가능 | 메서드 수준 권한 검사 (@PreAuthorize + 업무 조건) | L3116-3117(ROLE_STOPRT 전 CPS_ 메뉴), context-security.xml:L113-132 |
| 데이터 범위 | list만 `REPRT_DEPT_ID = #{sdeptId}`. view/modify/update/popup/* 는 planId만으로 조회·수정 → 다른 부서 결과 열람·수정 가능(IDOR) | 서버에서 planId 소유 부서·담당 권한 확인 | XML:L48, L101 |
| **sdeptId·suserId 위조** | CommonVO.setSdeptId/setSuserId public + DISALLOWED_FIELDS 빈 배열 → `sdeptId` 파라미터로 다른 부서 목록 조회, `suserId`로 수정자 ID 위조 가능 (확인 필요: 바인딩 순서) | DTO에 두지 않고 인증 정보에서 주입 | CommonVO.java:L126, L135, L613-614, CpocResultController.java:L382-387 |
| 상태 전이 검증 | 수정 가능 여부(calBtn: 작성·승인반려)와 목록의 modify/view 분기는 **화면에서만** 판단. update.do·updateSttus.do는 현재 상태와 무관하게 요청 sttusCdId를 저장 | 서버에서 현재 상태 조회 후 허용 전이만 처리 | CpocResultVO.java:L189-195, CpocResultList.jsp:L94-97, CpocResultServiceImpl.java:L35-39 |
| 비밀번호 | hash="plaintext" (시스템 공통) | 공통 문서 | context-security.xml:L94 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로는 확인 필요 (공통)
- [ ] IDOR: planId만으로 다른 부서 결과 조회·수정 (8.1)
- [ ] 파라미터 위조: sdeptId(데이터 범위), suserId(수정자), sttusCdId(상태) (8.1)
- [ ] 미사용 상속 URL updateSttus.do/ajaxUpdateSttus.do/ajaxUpdate.do 동작 → 즉시 차단
- [ ] 미등록 데이터 변경 URL(ajax*Dept*) 권한 확인
- [ ] CSRF: @RequestMapping 메서드 미지정(GET으로도 변경 가능)
- [ ] XSS: 4000byte 자유입력(결과내용, 지적사항, 조치내용, 건의사항) — React 출력 이스케이프
- [ ] 첨부 파일 경로·확장자 검증 (공통 파일 모듈)
- [ ] 오류 메시지에 예외 문구 노출 (StringUtil.getExceptionMsg)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpoc/result 패키지에 @Scheduled, Quartz, JobLauncher 없음 (검색 결과 0건). 알림은 요청 처리 중 스레드 생성 (10장) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/result/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 확정 알림 (CPW_204 이행조치 요청 / CPW_205 결과 등록) | 메일 등 알림 채널 (TrsmEmail, 알림 양식 TB_COSY_TRSM_*) | 송신 | TrsmUtil(Thread) → TrsmFormService/TrsmLogService/TrsmEmail | `new TrsmUtil(); setTrsm(trsmType, "", rcverIdArr); start();` | 이벤트(확정 저장 시) | 공통 알림 서비스 + 커밋 후 비동기(@Async/이벤트), 실패 재시도·로그 | CpocResultServiceImpl.java:L44-70, TrsmUtil.java:L43-68, L92-123 |
| 결재 연동 | 사내 결재 모듈 com.tyli.cpms.cosy.sanctn | - | GenericServiceImpl.update가 getSanctnId/comSanctn 호출 | 이 프로그램 화면은 `sanctnVriablNm` 파라미터를 보내지 않아 **실제 결재 처리 없음** (JSP 검색 결과 sanctn 0건) | - | 결재 호출 제거. 상태(승인요청·승인반려 CPW_212_005/006)는 다른 프로그램이 변경하는지 확인 필요 | SanctnServiceImpl.java:L73-76, L104-117 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (Controller 전역) | SLF4J + 공통 예외 처리 |
| 접속·감사 로그 | CustomInterceptor.postHandle이 URL 접미어별 SysLog 저장 | 감사 로그 AOP/Interceptor 이관 |
| 알림 이력 | TrsmLogService (TrsmUtil 내부) | 공통 알림 서비스 이력 유지 |
| 개인정보 접속기록 | 해당 없음 (점검 결과는 부서 단위, 담당자 이름 표시) — 요건 확인 필요 | - |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR, 수동 배포 (공통 기준선) | 시스템 공통 문서 따름 | **배포 순서 제약**: 이 프로그램과 CpocFlmg/FlmgExmnt/Flpmn/FlpmnExmnt/Sttus/ResultRprt를 같은 릴리스로 배포 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 결과 목록·선택 팝업 응답 시간 (행마다 스칼라 서브쿼리 6개, XMLAGG) | AS-IS 이하 | API 비교·부하 테스트 |
| NF-002 | 성능 | 결과 상세 API (하위 목록 7종 + 계획 3종 = SQL 10회) | AS-IS 이하 | 부하 테스트 |
| NF-003 | 정합성 | 확정 알림은 DB 커밋 성공 시에만 발송 | 롤백 시 발송 0건 | 장애 주입 테스트 |
| NF-004 | 정합성 | 동시 저장 시 SEQ_NO 중복 없음 | 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | CpocResult 도메인 서비스(저장·확정·상태 전환·알림 대상 결정), Mapper(@MybatisTest) 33개 SQL | 주요 분기 100% |
| API 비교 테스트 | 7개 메뉴 화면에서 쓰는 조회(결과 상세·부서별 상세·선택 팝업)를 AS-IS와 비교 | 데이터 일치 |
| 공유 회귀 테스트 | CpocFlmg/FlmgExmnt/Flpmn/FlpmnExmnt/Sttus/ResultRprt 화면의 결과 영역(IncCpocResultView 대체 컴포넌트) | 7개 메뉴 시나리오 통과 |
| SQL 결과 비교 | XMLAGG→LISTAGG 등 변경 SQL | 100% 일치 |
| 보안 점검 | 8.2 (IDOR, 상태 위조, 미사용 URL) | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | CpocResultController의 GenericController 상속을 제거하고 7.1(A)의 20개 URL 기능만 명시적 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | CpocResultServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고, 첨부는 공통 파일 서비스 조합으로, 결재(sanctn) 호출은 제거한다 | 5.1, 5.2, 10 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap 반환·파라미터를 목록 DTO와 저장 커맨드 DTO로 대체한다 | 5.1, 6.2 | TC-EGV-003 | |
| REQ-EGV-004 | 예외 삼킴과 ajax 빈 응답을 없애고 업무 예외 + HTTP 상태 코드로 성공·실패를 구분한다 | 5.1, 7.4 | TC-EGV-004 | |
| REQ-EGV-005 | commons-validator 폼 3개(cpocResultVO, chkDeptResultVO, edcDeptResultVO)를 Bean Validation 그룹으로 옮기고 싱글톤 검증기 폼명 변경을 없앤다 | 5.1, validator/cpoc/result/CpocResult.xml | TC-EGV-005 | |
| REQ-DAT-001 | CpocResultMapper.xml SQL 33개를 이관하고 결과가 AS-IS와 같아야 한다 (XMLAGG 문자열 집계 결과 포함) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 결과 저장은 부서 결과·조치요구·근무지원·사용경비를 하나의 트랜잭션으로 처리하고, 배열 인덱스 대신 행 단위 DTO 리스트로 받는다 | 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | 저장 시 조치요구 전체 삭제 후 재입력 방식이 진행 중 조치 데이터를 지우지 않도록 상태 조건(작성·승인반려일 때만 저장)을 서버에서 강제한다 | 6.2 deleteFlmgDept, 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 조치요구·근무지원 SEQ_NO MAX+1 채번을 동시성 안전 방식으로 바꾼다 | 6.4 | TC-DAT-004 | |
| REQ-DAT-005 | 점검대상부서 삭제 시 하위 담당자(TB_CPOC_RESULT_CHKDEPT_CHRG)도 함께 삭제한다 | 6.2 deleteChkDept | TC-DAT-005 | |
| REQ-DAT-006 | CpocSttusServiceImpl이 CpocResultMapper로 직접 갱신하던 로직을 CpocResult 도메인 서비스 호출로 통합한다 (공유) | 공유 현황, 6.3 | TC-DAT-006 | |
| REQ-WEB-001 | 결과 목록 API는 로그인 사용자 부서(보고부서) 범위로 점검년월·기간·상태·제목/내용 검색과 페이징을 지원한다 | 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | **결과 조회 API(상세, 부서별 점검결과·교육결과 상세)는 7개 메뉴가 공통으로 쓰도록 하나로 설계**하고, 계획 정보·하위 목록 포함 여부를 파라미터로 선택한다 | 공유 현황, 7.1 view/popup/chkView/edcView | TC-WEB-002 | |
| REQ-WEB-003 | 결과 저장 API(임시저장)와 확정 API를 분리하고, 확정 시 조치요구 유무에 따라 상태(완료/이행조치)와 알림 대상(부서 재직자/CGI_002 담당자)을 결정한다 | 7.1 update, 10 | TC-WEB-003 | |
| REQ-WEB-004 | 점검대상부서 결과 수정 API(담당자 목록·첨부 포함)와 교육대상부서 결과 수정 API를 제공한다 (CPS_010304, CPS_010310 공용) | 7.1 chkUpdate/edcUpdate | TC-WEB-004 | |
| REQ-WEB-005 | 점검·교육 대상부서 추가·삭제 API를 제공하고 결과 상태가 편집 가능일 때만 허용한다 | 7.1 ajax*Dept*, 6.3 | TC-WEB-005 | |
| REQ-WEB-006 | 결과보고(CPC_010309)용 선택 API는 완료 상태이면서 다른 결과보고에 포함되지 않은 결과만 반환한다 (수정 중 결과보고 ID 제외) | 7.1 popup/list | TC-WEB-006 | |
| REQ-WEB-007 | 조치요구 부서 선택용 점검대상부서 목록 API를 제공한다 | 7.1 chkResultDeptList | TC-WEB-007 | |
| REQ-WEB-008 | 상속으로 생긴 미사용 URL(updateSttus, ajaxUpdateSttus, ajaxUpdate, insert, delete, save, regist, listAll, ajax*, exceldown*)은 만들지 않는다 | 7.1 (B) | TC-WEB-008 | |
| REQ-WEB-009 | 결과·조치요구 행별·부서 상세 첨부를 공통 파일 API와 연계한다 | 7.5 | TC-WEB-009 | |
| REQ-WEB-010 | IncCpocResultView 공통 조각을 React 공통 컴포넌트로 만들고, 외부 5개 프로그램은 결과 조회 API로 데이터를 받는다 (공유) | 공유 현황, 7.1 | TC-WEB-010 | |
| REQ-SEC-001 | 결과 편집 API(저장·확정·부서 결과·부서 추가/삭제)는 메뉴별 권한을 분리해 보고부서 사용자(CPS_010304)와 사무지도 담당(CPS_010310 CPC_010310_06/07 권한)만 허용하고, 조회 API는 7개 메뉴 권한 모두에 허용한다 (공유) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | planId로 접근하는 모든 API에서 소유 부서·담당 권한을 서버에서 확인한다 (IDOR 차단) | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | sdeptId·suserId·sttusCdId는 요청 값으로 받지 않고 인증 정보·서버 상태 전이 규칙으로만 결정한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 화면에서 쓰는 모든 API를 권한 자원으로 등록하고 미등록 URL은 기본 거부한다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 상태 변경 API는 POST/PUT/DELETE로만 허용한다 | 8.2 | TC-SEC-005 | |
| REQ-INT-001 | 확정 알림은 트랜잭션 커밋 후 비동기로 발송하고 실패를 기록한다 | 6.3, 10 | TC-INT-001 | |
| REQ-LOG-001 | 시스템 접속 로그를 TO-BE API에도 같은 처리코드로 남긴다 | 7.3, 11 | TC-LOG-001 | |
| REQ-BLD-001 | CpocResult와 이를 참조하는 6개 프로그램을 같은 릴리스로 전환·배포한다 (공유) | 12, 15.1 | TC-BLD-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — Java 참조**: CpocResultService(view/listChkDept/listEdcDept/listWorkDept/listExpnDept)와 CpocResultVO(상속 3개)를 5개 프로그램이 직접 참조. 시그니처·VO 필드 변경 시 CpocFlmg, CpocFlmgExmnt, CpocFlpmn, CpocFlpmnExmnt, CpocSttus가 컴파일·바인딩 오류 | 상 | 상 | 조회 API·도메인 서비스 인터페이스를 먼저 고정, VO 상속 대신 DTO 분리 (REQ-WEB-010, REQ-BLD-001) | |
| RSK-002 | **공유로 인한 변경 영향 — 중복 로직**: CpocSttusServiceImpl이 comSaveResult와 같은 갱신을 CpocResultMapper로 직접 수행. 한쪽만 고치면(예: 근무지원 SEQ 규칙, 금액 포맷) CPS_010304와 CPS_010310 결과가 달라짐 | 상 | 중 | 도메인 서비스 단일화 (REQ-DAT-006) | |
| RSK-003 | **공유로 인한 변경 영향 — 팝업 URL**: popup/chkView·edcView는 7개 메뉴, chkModify·edcModify·ajaxEdcDept*는 CPS_010304와 CPS_010310이 함께 사용. 한 메뉴 요구로 파라미터(planId 출처 VO, chkDeptId/edcDeptId)나 응답 모델명(chkDeptResultVO, chrglist)을 바꾸면 다른 메뉴 팝업이 깨짐 | 상 | 중 | 공통 API 계약 문서화, 7개 메뉴 회귀 테스트 | |
| RSK-004 | **공유로 인한 변경 영향 — IncCpocResultView.jsp**: 10개 JSP가 include하며 모델명 `rvo`, `resultChkdlist`, `resultEdcdlist`에 의존 | 중 | 중 | React 공통 컴포넌트로 대체 | |
| RSK-005 | **공유로 인한 변경 영향 — 권한**: URL 권한이 메뉴별 합집합이라 한 메뉴에서 권한을 줄여도 다른 메뉴로 열림(CPS_010310 권한 삭제가 무력화된 상태). TO-BE에서 메뉴별 권한을 엄격히 적용하면 CPS_010305~09에서 chkView/edcView가 차단될 수 있음 | 상 | 중 | 조회/편집 권한 분리 설계 (REQ-SEC-001) | |
| RSK-006 | 미사용 상속 URL(updateSttus.do 등)과 미등록 ajax URL로 상태·부서 데이터 임의 변경 | 상 | 중 | 즉시 차단, TO-BE 미구현 | |
| RSK-007 | 저장 시 조치요구 전체 삭제·재입력으로 진행 중 조치 데이터 유실 (상태 검증이 화면에만 있음) | 상 | 하 | 서버 상태 검증 (REQ-DAT-003) | |
| RSK-008 | 트랜잭션 안에서 알림 스레드 시작 → 롤백돼도 알림 발송 | 중 | 중 | 커밋 후 발송 (REQ-INT-001) | |
| RSK-009 | 싱글톤 beanValidator 폼명 변경으로 동시 요청 시 잘못된 검증 | 중 | 하 | Bean Validation 그룹 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 미등록 URL(popup/list·view, ajax*Dept*)이 운영에서 인증 사용자 전체에 열려 있는지, 미인증 접근 가능 여부(CustomInterceptor forward 후 true 반환) | 8.1 | 개발팀 | | 미결 | |
| 3 | 결과 상태 CPW_212_005(승인요청)·006(승인반려)을 변경하는 주체(다른 프로그램)와 이 프로그램 편집 허용 상태 규칙 | 8.1, 10 | 업무 담당 | | 미결 | |
| 4 | CPS_010310에서 STOPRT 권한을 삭제한 의도(사무지도 담당만 부서 결과 수정)와 TO-BE 권한 모델 | 8.1 | 업무 담당 | | 미결 | |
| 5 | @SessionAttributes 공유 시 팝업 요청이 메인 화면 세션 VO를 덮어쓰는지 (Spring 3.2 ModelFactory 동작) | 2.2, 7.3 | 개발팀 | | 미결 | |
| 6 | 엑셀 다운로드(RSC CPS_010304_09 등록, 구현 없음) 요건 | 7.5 | 업무 담당 | | 미결 | |
| 7 | 라이브러리 버전 (WEB-INF/lib 저장소 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpocResultController extends GenericController | CpocResultQueryController(조회, 7개 메뉴 공통) + CpocResultCommandController(편집, 권한 제한) |
| CpocResultServiceImpl extends GenericServiceImpl | CpocResultService (@Service, @Transactional) — CpocSttus 결과 갱신도 이 서비스로 |
| CpocResultMapper (egov @Mapper) | MyBatis @Mapper |
| CpocResultVO(155필드, 3개 VO가 상속) | 결과 DTO, 부서결과 DTO, 저장 커맨드 DTO(행 리스트), 검색 조건 DTO |
| request.getParameter("chkResultCdIdArr_"+id) | 부서 결과 DTO 리스트 필드 |
| TrsmUtil.start() | 알림 이벤트 + AFTER_COMMIT 리스너 |
| IncCpocResultView.jsp | React 결과 요약 공통 컴포넌트 |
| Tiles 뷰 / 팝업 opener 콜백 | 제거 (React 모달) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMap, EgovMessageSource, EgovUserDetailsHelper(간접), EgovIdGnrService(간접)
- [x] import javax.servlet, javax.annotation.Resource
- [x] `${` 검색: 0건
- [x] Oracle 종속: ROWNUM, XMLAGG/XMLELEMENT/EXTRACT, NVL, TO_CHAR/TO_DATE, SUM() OVER, REPLACE, SYSDATE
- [x] 뷰 반환: list/view/modify + 팝업 8종
- [x] 외부 참조: Service 5곳, Mapper 1곳, VO 상속 3곳, JSP include 10곳
- [x] 배치 0건, 연계: 알림(TrsmUtil)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 결과 조회 DTO·API 계약 확정 (7개 메뉴 공통)
2. 도메인 서비스 작성 (저장·확정·알림 이벤트, CpocSttus 갱신 통합)
3. Mapper XML 이관 (EgovMap 제거, 채번·삭제 규칙 보완)
4. REST Controller (조회/편집 분리, 권한·상태 검증)
5. 참조 프로그램(Flmg, FlmgExmnt, Flpmn, FlpmnExmnt, Sttus, ResultRprt)과 함께 회귀 테스트·배포
