# CpocFlpmnExmnt 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.53. `CpocFlpmnExmntController`(`/cpoc/flpmnexmnt/*`)는 사무지도점검 **사후관리 검토**(TB_CPOC_RESULT_FLPMN 행별 승인·반려, 전체 완료 시 TB_CPOC_RESULT.FLPMN_COMPT_AT='Y')를 담당하는 프로그램이다. 진입 메뉴는 CPS_010308이고, CPC_010309(사무점검 결과보고)가 결과보고서에 넣을 **사후관리 완료 건 선택·조회 팝업**으로 이 프로그램을 쓴다. 또 CpocSttusController(CPS_010310)가 이 프로그램의 Service를 직접 호출한다. 메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L156(CPS_010000 내부통제 점검), L167(CPS_010300 사무지도점검), L175-L177.

메뉴ID 접두사(INSERT_CPSOL_MENU.sql:L3): `CPW_` 준법 관리부서, `CPS_` 준법 현업, **`CPC_` 사무지도 현업**, `CPM_` 경영기획 현업. CPC_ 메뉴는 권한 ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT·ROLE_COACH에만 매핑된다(INSERT_CPSOL_MENU.sql:L3134-L3150).

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_010308 | 내부통제 점검 > 사무지도점검 > 사후관리 검토 (L175) | 현업 CPS (계획 보고부서 = 점검 수행 부서가 검토) | **진입** (메인 프로그램) + ajax | /cpoc/flpmnexmnt/list.do, search.do, view.do, modify.do, update.do, ajaxTrsmSend.do (+ 화면 안에서 /cpoc/result/popup/chkView.do, popup/edcView.do) | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntList.jsp:L45, L112, L114 / CpocFlpmnExmntRegist.jsp:L206, L215, L222, L241, L278 / CpocFlpmnExmntView.jsp:L178, L187, L194 |
| CPC_010309 | 내부통제 점검 > 사무지도점검 > 사무점검 결과 (L176) | 기타 — 사무지도 현업(CPC_, 사무지도 담당) | **팝업** (결과보고에 넣을 사후관리 완료 건 선택·조회) | /cpoc/flpmnexmnt/popup/list.do, popup/ajaxList.do, popup/view.do (+ PopupView 안에서 /cpoc/result/popup/chkView.do, edcView.do). popup/search.do·popup/ajaxSearch.do는 매핑만 있고 화면 호출 없음 | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/resultrprt/CpocResultRprtRegist.jsp:L266, L299 / CpocResultRprtView.jsp:L161 / blueit/cpms/WebContent/WEB-INF/jsp/cpoc/flpmnexmnt/CpocFlpmnExmntPopupList.jsp:L188 / CpocFlpmnExmntPopupView.jsp:L176, L183 |

**Java·JSP 수준 공유(화면 URL 외)** — 변경 시 반드시 함께 확인할 지점:

| 공유 대상 | 방향 | 사용 내용 | 출처 |
|---|---|---|---|
| CpocFlpmnExmntService.listFlpmnDept + CpocFlpmnExmntVO | **다른 프로그램이 이 프로그램을 호출** — CpocSttusController (CPS_010310 사무점검 현황) | 현황 상세의 사후관리 목록 `flpmndlist`를 이 프로그램 SQL(listFlpmnDept)로 생성. 컬럼 별칭·VO 변경 시 CPS_010310 화면이 깨짐 | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/sttus/CpocSttusController.java:L25-26, L49, L73-75 |
| CpocFlpmnExmntVO extends **CpocFlpmnVO** (cpoc/flpmn, CPS_010307 사후관리 등록) | 이 프로그램이 상속 | 사후관리 필드(flpmnDeptId, flpmnSeqNo, flpmnSttusCdId, exmntCn, flpmnDeptIdArr, srchFlpmnComptAt 등)를 CpocFlpmnVO에서 받음. getCalBtn은 재정의(005만 true). **CpocResultVO 상속 계열(CpocFlmgVO·CpocFlmgExmntVO·CpocSttusVO)과는 별개 계열** — CpocFlpmnVO는 CommonVO 직속 | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flpmnexmnt/CpocFlpmnExmntVO.java:L5, L14-20 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flpmn/CpocFlpmnVO.java:L5, L37-58, L68-74 |
| CpocPlanService.view / listChkDept / listEdcDept | 이 프로그램이 호출 | addViewReference에서 계획 정보 `pvo`, `chkdlist`, `edcdlist` (IncCpocPlanView.jsp) | CpocFlpmnExmntController.java:L24-25, L36-37, L49-53 |
| CpocResultService.view / listChkDept / listEdcDept (CpocFlmgVO 사용) | 이 프로그램이 호출 | 결과 정보 `rvo`, `resultChkdlist`, `resultEdcdlist` (IncCpocResultView.jsp). CpocResult 문서 공유 현황 CPS_010308 행과 동일 | CpocFlpmnExmntController.java:L23, L26, L39-40, L55-59 / CpocResult_pgm_request.md(같은 폴더) L13 |
| IncCpocPlanView.jsp / IncCpocResultView.jsp include | 이 프로그램 JSP 3개가 include | Regist·View·PopupView 상단 계획·결과 영역 | CpocFlpmnExmntRegist.jsp:L21, L30 / CpocFlpmnExmntView.jsp:L21, L30 / CpocFlpmnExmntPopupView.jsp:L15, L24 |
| 테이블 TB_CPOC_RESULT_FLPMN (공동 쓰기) | CpocFlmgExmnt가 **INSERT**(조치 승인 완료 시 '완료예정' 조치를 사후관리 대상으로 등록) → CpocFlpmn이 조치내용·결재·상태 UPDATE(결재 완료 시 005) → **이 프로그램이 검토 UPDATE(008/006)** | 같은 행의 STTUS_CD_ID를 3개 프로그램이 번갈아 기록. 상태 의미 변경 시 3개 프로그램 동시 수정 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpoc/flmgexmnt/CpocFlmgExmntMapper.xml:L263-289 / cpoc/flpmn/CpocFlpmnMapper.xml:L140-161 / cpoc/flpmn/CpocFlpmnServiceImpl.java:L36-81 / cpoc/flpmnexmnt/CpocFlpmnExmntMapper.xml:L186-196 |
| 테이블 TB_CPOC_RESULT.FLPMN_AT / FLPMN_COMPT_AT | FLPMN_AT은 CpocFlmgExmnt가 'Y'로, **FLPMN_COMPT_AT은 이 프로그램이 'Y'로** 기록 → CpocSttus(검색 조건), CpocResultRprt·이 프로그램 선택 팝업(FLPMN_COMPT_AT='Y' 조건)이 읽음 | 사후관리 완료 판정의 단일 출처 | CpocFlmgExmntMapper.xml:L291-296 / CpocFlpmnExmntMapper.xml:L208-212, L287 / cpoc/sttus/CpocSttusMapper.xml:L21, L133 |
| 테이블 TB_CPOC_RESULT_RPRT_CHKDEPT (읽기) | CpocResultRprt 소유 | 선택 팝업이 "다른 결과보고에 이미 포함된 계획" 제외에 사용 (6.2 listFlpmnSelect 결함 의심) | CpocFlpmnExmntMapper.xml:L288-295 |

- `cpoc/flpmn`(CpocFlpmn, CPS_010307)과 `cpoc/resultrprt`(CpocResultRprt, CPC_010309 진입 프로그램)는 별개 프로그램이다. CpocResultRprt는 이 프로그램의 팝업만 호출하고, 선택 결과는 자기 테이블 TB_CPOC_RESULT_FLPMNDEPT에 저장한다(blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpoc/resultrprt/CpocResultRprtMapper.xml:L292-306).

### 사무지도점검 데이터 흐름 (계획 → 결과 → 후속조치 검토)

| 단계 | 메뉴 / 프로그램 | 처리 | 상태 / 플래그 | 알림 | 출처 |
|---|---|---|---|---|---|
| 1~3 계획·검토·계획보고 | CPS_010301 / CPC_010302 / CPC_010303 | 계획 승인 후 계획보고 결재 완료 시 TB_CPOC_RESULT(_CHKDEPT·_EDUDEPT) 생성 | - | CPW_201~203 | CpocPlan_pgm_request.md (같은 폴더) |
| 4 결과 보고 | CPS_010304 / CpocResult | 결과·조치요구(FLMG/FLMGDTL) 저장, 확정 | 조치요구 있으면 결과 007(이행조치) | CPW_204·205 | CpocResult_pgm_request.md |
| 5 조치 보고·검토 | CPS_010305·06 / CpocFlmg, CpocFlmgExmnt | 부서별 조치 승인 완료 시 **조치결과코드 CPW_215_002(완료예정)인 조치상세를 TB_CPOC_RESULT_FLPMN으로 INSERT-SELECT 복사**, RESULT.FLPMN_AT='Y' | 결과 008(완료) | CPW_205 등 | CpocFlmgExmntServiceImpl.java:L58-80 / CpocFlmgExmntMapper.xml:L263-296 / blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L1080 |
| 6 사후관리 등록 | CPS_010307 / CpocFlpmn | 행별 조치내용 입력 + 사내 결재(결재종류 CPW_00204). 결재 완료 콜백이 행 상태를 **005(승인요청)** 로 변경 | FLPMN 행 001~004 → 005 | 결재 완료 시 CPW_209 → 계획 보고자(REPRTER_ID) | blueit/cpms/WebContent/WEB-INF/jsp/cpoc/flpmn/CpocFlpmnRegist.jsp:L16-18 / CpocFlpmnServiceImpl.java:L36-74 / CpocFlpmnMapper.xml:L164-176 |
| **7 사후관리 검토** | **CPS_010308 / CpocFlpmnExmnt (이 프로그램)** | 005 행만 화면에서 승인(008)/반려(006) 버튼 표시 → 행 UPDATE. 반려 시 알림, 모든 행이 008이면 RESULT.FLPMN_COMPT_AT='Y' + 담당자 알림. 미제출 부서 독촉 알림 | 행 008/006, RESULT.FLPMN_COMPT_AT='Y' | 반려 CPW_210, 완료 CPW_211(CGI_002), 독촉 CPW_212 | CpocFlpmnExmntRegist.jsp:L185-191 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flpmnexmnt/CpocFlpmnExmntServiceImpl.java:L42-68 / blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L192-194, L330 |
| 8 결과보고(결재) | CPC_010309 / CpocResultRprt | **이 프로그램 팝업으로 FLPMN_COMPT_AT='Y'인 결과 선택** → TB_CPOC_RESULT_FLPMNDEPT 저장 | - | - | CpocResultRprtRegist.jsp:L266 / CpocFlpmnExmntMapper.xml:L286-287 |

- 결재: 이 프로그램은 사내 결재 모듈을 쓰지 않는다(화면 sanctn 검색 0건, GenericServiceImpl.update의 결재 호출은 `sanctnVriablNm` 파라미터가 없어 no-op). 결재는 6단계 CpocFlpmn에서 일어나고, 그 결과(005)가 이 프로그램의 입력이다(10장).
- 배치: 사후관리 검토·독촉과 관련된 스케줄 작업 없음. 독촉 알림은 사용자가 버튼으로 수동 발송(ajaxTrsmSend.do)한다(9장).

### 메뉴·파라미터별 동작 분기

서버는 호출 메뉴를 구분하지 않는다(selectedMenuId는 세션 기록용, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L207-210 — CpocResult 문서와 동일).

| URL | 분기 조건 | 메뉴별 동작 | 출처 |
|---|---|---|---|
| list.do / search.do | 세션 부서 `sdeptId` + 고정 조건 | 결과 상태 008 **이고** FLPMN_AT='Y' **이고** 계획 보고부서(TB_CPOC_PLAN.REPRT_DEPT_ID)가 로그인 사용자 부서인 결과만 — CPS_010308 전용 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpoc/flpmnexmnt/CpocFlpmnExmntMapper.xml:L72-74 |
| 목록 행 클릭 | FLPMN_COMPT_AT(클라이언트 판단) | 'Y' → view.do(읽기), 그 외 → modify.do(검토 화면). 서버 검증 없음 | CpocFlpmnExmntList.jsp:L107-116 |
| update.do (검토) | 요청 파라미터 `flpmnSttusCdId`(버튼) | 승인 CPW_212_008 / 반려 CPW_212_006. 반려 → CPW_210 알림. 저장 후 미처리 건수 0 → FLPMN_COMPT_AT='Y' + CPW_211 → **view.do로 리다이렉트**, 남아 있으면 **modify.do로 리다이렉트** | CpocFlpmnExmntRegist.jsp:L185-187, L247-278 / CpocFlpmnExmntServiceImpl.java:L42-68 / CpocFlpmnExmntController.java:L66-94 |
| ajaxTrsmSend.do (독촉) | 체크한 부서 `flpmnDeptIdArr` | 알림종류를 컨트롤러가 **CPW_212(사후관리 제출 독촉)** 로 고정. 체크박스는 상태 005·008이 아닌 행만 활성 | CpocFlpmnExmntController.java:L97-117 / CpocFlpmnExmntRegist.jsp:L145-152, L228-245 |
| update.do 반려 알림 대상 | `flpmnDeptIdArr` 존재 여부 | update 요청에는 flpmnDeptIdArr가 없으므로 trsmTargetList가 **해당 계획의 사후관리 부서 전체** 재직자에게 CPW_210 발송 (반려된 부서만이 아님). 같은 세션에서 독촉을 먼저 보냈다면 @SessionAttributes VO에 남은 flpmnDeptIdArr가 쓰일 수 있음 — 확인 필요 | CpocFlpmnExmntServiceImpl.java:L46-49, L78-90 / CpocFlpmnExmntMapper.xml:L318-336 |
| popup/list.do / popup/ajaxList.do | 고정 조건 + `srchResultRprtId` | 결과 상태 008 **이고** FLPMN_COMPT_AT='Y' 이면서 TB_CPOC_RESULT_RPRT_CHKDEPT(결과보고의 **점검결과** 선택 테이블)에 없는 계획. 수정 중 결과보고 ID는 제외 대상에서 뺌. **부서 범위 제한 없음** (CPC_010309 전용) | CpocFlpmnExmntMapper.xml:L286-295 / CpocFlpmnExmntController.java:L120-157 |
| view.do (CPS_010308) vs popup/view.do (CPC_010309) | 호출 JSP | 같은 SQL(view + addViewReference 7종). popup/view.do는 조회 후 마지막에 모델 `cpocFlpmnExmntVO`를 **요청 VO로 다시 덮어씀**(planId만 남음) — PopupView JSP가 planId만 쓰므로 현재는 증상 없음 | CpocFlpmnExmntController.java:L160-178 (L168 vs L175) |
| URL 권한 | 메뉴별 권한 매핑 | CPS_010308_01~07 → CPS_010308. popup/view.do는 CPS_010308_07로 등록(CPS_ 권한). CPC_010309에는 **/cpoc/resultrprt/popup/flpmnList.do·flpmnSearch.do**(존재하지 않는 URL)가 등록되어 있고 실제 호출 URL /cpoc/flpmnexmnt/popup/list.do·ajaxList.do는 미등록 | INSERT_CPSOL_MENU.sql:L598-604, L618-619, L1973-1979, L1993-1994 / blueit/cpms/src/main/java/com/tyli/cpms/cpoc/resultrprt/CpocResultRprtController.java:L15 |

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpocFlpmnExmntController (사용 메뉴 2개) / 프로그램: CpocFlpmnExmnt (CpocFlpmnExmntController, CpocFlpmnExmntService, CpocFlpmnExmntServiceImpl, CpocFlpmnExmntMapper, CpocFlpmnExmntVO, CpocFlpmnExmntMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 이 패키지 JSP 5개는 React로 별도 전환 (JSP→React 요구사항 정의서 참조). CPC_010309 결과보고 화면(CpocResultRprtRegist·View)의 팝업 호출부 포함 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpocFlpmnExmntController(187줄), CpocFlpmnExmntService(27줄), CpocFlpmnExmntServiceImpl(105줄), CpocFlpmnExmntMapper(29줄), CpocFlpmnExmntVO(38줄, 부모 CpocFlpmnVO 476줄의 필드 사용), CpocFlpmnExmntMapper.xml(338줄, SQL 8개) |
| 제외 범위 | 공통 베이스(GenericController/GenericServiceImpl), 부모 VO 소유 프로그램 CpocFlpmn, 계획(CpocPlanService)·결과(CpocResultService), 알림(TrsmUtil), 업무담당자(JobChrgUserService), 첨부(FileService), 이 프로그램을 참조하는 CpocSttus·CpocResultRprt 본체 — 의존 관계만 기술. 검증 규칙 파일 없음(validator/cpoc 아래 flpmnexmnt 폴더 없음) |
| 전환 원칙 | 업무 로직(행별 승인·반려, 반려·완료·독촉 알림, 전체 완료 판정)은 유지. **사후관리 목록 조회는 CPS_010308·CPS_010310이, 완료 건 선택은 CPC_010309가 쓰므로 조회 API를 메뉴 공통으로 설계**하고 검토(승인·반려) API는 보고부서·상태 조건을 서버에서 검증 |
| 전제 조건 | DB 스키마(TB_CPOC_RESULT, TB_CPOC_RESULT_FLPMN 등) 변경 없음, 운영 Oracle DB 그대로 사용 |
| 제약 사항 | CpocSttusController가 이 프로그램의 Service·VO를 직접 참조하고, 이 프로그램은 CpocFlpmnVO를 상속하며 CpocPlanService·CpocResultService에 의존 → 단독 전환 시 컴파일·화면 깨짐. 동시 전환 또는 서비스 인터페이스 유지 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 사후관리(FLPMN) | 조치요구 중 결과가 "완료예정"(CPW_215_002)인 조치상세를 이후에 이행 확인하는 절차. TB_CPOC_RESULT_FLPMN PK(PLAN_ID, DEPT_ID, SEQ_NO) — 조치요구상세 TB_CPOC_RESULT_FLMGDTL과 같은 키 (blueit/cpms/DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql:L7434-7459) |
| 사후관리 검토 | 보고부서(점검 수행 부서)가 사후관리 행별 조치내용을 승인(008)·반려(006) |
| FLPMN_AT / FLPMN_COMPT_AT | TB_CPOC_RESULT의 사후관리 대상 여부 / 사후관리 처리 완료 여부 |
| 상태코드 CPW_212 | 001 작성, 002 회수, 003 결재진행, 004 결재반려, 005 승인요청, 006 승인반려, 007 이행조치, 008 완료 (INSERT_CPSOL_CODE.sql:L1059-1066) |
| 알림종류 | CPW_210 사후관리 반려, CPW_211 사후관리 완료, CPW_212 사후관리 제출 독촉 (INSERT_CPSOL_BASIS.sql:L192-194). **알림종류 ID CPW_212와 상태코드 그룹 CPW_212는 이름만 같고 다른 체계** |
| CGI_002 | 업무담당자 코드 "사무지도 검토 담당자" (INSERT_CPSOL_BASIS.sql:L420) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 출처: blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1, javax.annotation.Resource | jakarta.servlet 6.x, jakarta.annotation | 변경 | CpocFlpmnExmntController.java:L5-6, CpocFlpmnExmntServiceImpl.java:L5-6 |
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
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpocFlpmnExmntVO.class)` — 검토 화면, ajaxTrsmSend, 선택 팝업(CPC_010309)이 **같은 세션 키(cpocFlpmnExmntVO)** 를 공유. ajax 독촉 요청이 바인딩한 flpmnDeptIdArr·trsmType이 세션 VO에 남아 이후 update.do에 영향을 줄 수 있음 (확인 필요) (CpocFlpmnExmntController.java:L33, L84, L98, L103) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpoc.flpmnexmnt | 사무지도점검 사후관리 검토 | 5 (Controller, Service, ServiceImpl, Mapper, VO) | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flpmnexmnt/ |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | GenericController/GenericServiceImpl/GenericMapper | 상속 대상 |
| sqlmap/mappers/oracle/cpoc/flpmnexmnt | MyBatis XML | 1 | CpocFlpmnExmntMapper.xml |
| 의존: cpoc.flpmn.CpocFlpmnVO(부모) / cpoc.plan / cpoc.result / cpoc.flmg.CpocFlmgVO / cobz.jobchrg / cosy.util.TrsmUtil | 필드 상속, 계획·결과 조회, 알림 수신자·발송 | - | CpocFlpmnExmntController.java:L23-26, CpocFlpmnExmntServiceImpl.java:L11-14, CpocFlpmnExmntVO.java:L3 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 386줄 | VO 자체 필드 2개(trsmType, srchResultRprtId) + 부모 CpocFlpmnVO 필드 |
| Controller 수 / URL 수 | 1 / 직접 선언 5개 메서드(update 오버라이드 포함, 복수 매핑 포함 URL 8개) + addViewReference 오버라이드 + 상속 URL 28개(update.do는 재정의) | 화면 실사용 URL 9개 (7.1 A) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 8 (select 6, update 2) | MyBatis, `${}` 0건 |
| Spring 설정 XML 수 | 0 (프로그램 전용 없음) | 공통 설정 사용 |
| JSP 수 | 5 (이 패키지) + 팝업을 호출하는 외부 JSP 2개(CpocResultRprtRegist·View) | |
| 배치 Job 수 | 0 | |
| 외부 라이브러리 수 | 0 (프로그램 전용 없음) | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException, EgovAbstractServiceImpl(부모) | 자체 업무 예외, 일반 @Service | - | 대체 | CpocFlpmnExmntController.java:L28-29 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap(목록 결과·알림 대상) | org.apache.ibatis @Mapper, DTO | Boot 관리 | 대체 | CpocFlpmnExmntMapper.java:L8-10 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds 페이징 (list, listFlpmnSelect) | PageHelper 또는 OFFSET/FETCH | 최신 | 대체 | CpocFlpmnExmntMapper.java:L25, CpocFlpmnExmntServiceImpl.java:L37-40 |
| 4 | Apache Tiles 3 | 미확인 | 뷰 레이아웃 | - | - | 제거 | |
| 5 | commons-validator | 해당 없음 | 이 프로그램 전용 검증 규칙 없음 (update 오버라이드는 validateCheck 미호출) | Bean Validation 신규 (검토의견 필수·4000byte) | Boot 관리 | 신규 | CpocFlpmnExmntController.java:L66-94, CpocFlpmnExmntRegist.jsp:L256-264(클라이언트만 검증) |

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
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 (*.do) — 검토의견 4000byte 자유입력에 적용 | 출력 이스케이프(React) 또는 필터 재등록 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do 매핑 | /api/** REST | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer(basePackage com.tyli.cpms), mapUnderscoreToCamelCase=true | CpocFlpmnExmntMapper 스캔·XML 로딩 | mybatis.mapper-locations + @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml, sqlmap/config/sql-mapper-config.xml:L7 |
| context-transaction.xml | tx:advice(*, rollback-for=Exception), pointcut *Impl.* | CpocFlpmnExmntServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, CustomInterceptor | 뷰·로그·로그인 체크 | 제거 / HandlerInterceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L40, L96, L118 |
| context-security.xml | sqlRolesAndUrl (TB_COSY_RSC·MENU_RSC·AUTH_MENU_RSC) | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-134 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 (민감정보는 마스킹) | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cpoc.flpmnInfo | "사후관리" | 팝업 제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L2541 |
| message-common.properties | common.msg.trsm.success / fail | "정상적으로 전송되었습니다." / "전송중 실패하였습니다." | 독촉 결과 | messages.properties | message-common.properties:L332-333 |
| (코드 하드코딩) | CPW_212_005/006/008(상태), CPW_210/211/212(알림종류), CGI_002, COM_003_001(재직), 'Y' | 상태·알림·담당·재직 코드 | 상태 판단·알림 | enum/상수 클래스 | CpocFlpmnExmntServiceImpl.java:L46-62, CpocFlpmnExmntController.java:L103, CpocFlpmnExmntVO.java:L15, CpocFlpmnExmntMapper.xml:L51-61, L327 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile(prod/dev=JNDI, local=DBCP) | Spring Profile (application-{profile}.yml) |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpocFlpmnExmntVO, CpocFlpmnExmntService> (사내 공통, eGov 의존) | 상속 | CpocFlpmnExmntController.java:L34 | 상속 28개 URL 생성, update.do 재정의(검증 없음·완료 여부에 따라 view/modify 리다이렉트), addViewReference 오버라이드로 계획 3종·결과 3종·사후관리 1종 모델 추가 | 상속 제거, 명시적 @RestController | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpocFlpmnExmntServiceImpl.java:L20 / GenericServiceImpl.java:L27 | update 오버라이드에서 super.update(첨부 comFile + 결재 no-op + mapper.update) 호출 | 상속 제거. 검토 화면은 첨부를 올리지 않으므로 comFile 호출 불필요 (확인 필요) | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpocFlpmnExmntMapper.java:L12-13 | list/view/update 상속 사용 | MyBatis @Mapper | 하 |
| EgovMap | 반환형 | Mapper 인터페이스 L16, L25, L28 / ServiceImpl.trsmTargetArr | 목록 결과, 알림 대상 | DTO | 하 |
| EgovMessageSource | 주입(부모) | CpocFlpmnExmntController.java:L69, L78, L100, L107, L141, L176 | 메시지 | Spring MessageSource | 하 |
| BaseException / EgovBizException | throws / catch | Controller 전 메서드 | update·ajaxTrsmSend는 resultCd/message로 실패 전달, 조회·팝업은 삼킴 | 업무 예외 + @RestControllerAdvice | 중 |
| EgovPropertyService | 주입(부모) | GenericController.java:L49-50 | 직접 사용 없음 | - | 하 |
| PageBounds / PageList | 사용 | CpocFlpmnExmntController.java:L132, L148 / ServiceImpl.java:L37-40 | 팝업 페이징 (실제 Mapper에 전달됨) | 페이징 DTO | 하 |
| EgovUserDetailsHelper (간접) | CommonVO 필드 초기값 | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126(suserId), L129(suserBgnde), L135(sdeptId) | 검토자 ID·목록 부서 범위 | SecurityContextHolder 기반 주입 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 알림 | com.tyli.cpms.cosy.util.TrsmUtil (Thread) | Y | 반려 CPW_210, 완료 CPW_211, 독촉 CPW_212(양식 링크 메뉴 CPS_010307) | 알림 서비스 + 커밋 후 비동기 | CpocFlpmnExmntServiceImpl.java:L46-63, L78-88 / INSERT_CPSOL_BASIS.sql:L192-194, L330 |
| 업무담당자 | JobChrgUserService.trsmChrgUserArr("CGI_002") | Y | 완료 알림 수신자 | 이관 | CpocFlpmnExmntServiceImpl.java:L22-23, L59 |
| 첨부파일 | com.tyli.cpms.cocm.file (comFile 간접, fileList 조회) | Y | 검토 화면은 조치요구·조치결과·사후관리 첨부를 **조회만** (fileList.do). update는 super.update로 comFile 호출(업로드 필드 없음) | 공통 파일 조회 API | CpocFlpmnExmntRegist.jsp:L74, L91, L171 / GenericServiceImpl.java:L125 |
| 결재 | com.tyli.cpms.cosy.sanctn.SanctnService | Y | GenericServiceImpl.update에서 호출되나 `sanctnVriablNm` 없음 → **동작 없음**. 결재는 CpocFlpmn(CPW_00204)에서 수행 | 호출 제거 | GenericServiceImpl.java:L126, L130 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L74-76, L108-110 |
| 공통코드 | 상태명(TB_COSY_CODE 조인) | Y | 목록·상세 상태명 | 공통코드 API | CpocFlpmnExmntMapper.xml:L70-71, L178-181 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (시스템 공통 결정 따름) | 발주 기관 표준프레임워크 적용 의무 확인 필요 |
| 공유 구조 | ① 현행처럼 CpocSttus가 Service·VO 직접 참조, VO는 CpocFlpmnVO 상속 ② 사후관리 조회 API(`GET /api/cpoc/results/{planId}/flpmns`)와 사후관리 도메인 서비스로 단일화(등록 CpocFlpmn·검토 CpocFlpmnExmnt가 같은 서비스 사용) | ② 권장 | 같은 TB_CPOC_RESULT_FLPMN 행 상태를 CpocFlmgExmnt·CpocFlpmn·CpocFlpmnExmnt 3곳이 기록 → 상태 전이 규칙을 한 곳으로 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local commons-dbcp | 공통 기준선 참조 | Hikari | 이 프로그램 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpoc/flpmnexmnt/CpocFlpmnExmntMapper.xml | MyBatis | CpocFlpmnExmntMapper | 8 | ROWNUM, XMLAGG/XMLELEMENT/EXTRACT, NVL, TO_CHAR/TO_DATE, CASE, SYSDATE, REPLACE, `(1, col) IN ((1,v),…)` 다중값 IN(1000개 제한 회피), `\|\|` | EgovMap→DTO, XMLAGG→LISTAGG 검토, 다중값 IN을 MyBatis foreach IN으로 단순화 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpoc/flpmnexmnt/CpocFlpmnExmntMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (공유 메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPOC_RESULT, TB_CPOC_PLAN, COSY_CODE + 서브쿼리 7개(FLPMN 부서 대표명·부서수·집계명, 완료·승인요청·미요청·전체 건수) | list.do/search.do (CPS_010308) | ROWNUM=1, XMLAGG, NVL, CASE, TO_CHAR(TO_DATE) | 없음 | `A.STTUS_CD_ID='CPW_212_008' AND A.FLPMN_AT='Y' AND B.REPRT_DEPT_ID=#{sdeptId}`. 행마다 TB_CPOC_RESULT_FLPMN 서브쿼리 7회 | XML:L5-95 |
| view | select (CpocFlpmnExmntVO) | RESULT, PLAN, CODE | view.do, modify.do, popup/view.do | TO_CHAR | 없음 | 부서 조건 없음(planId만). `REPRT_DEPT_ID AS CHK_DEPT_ID`, `REPRT_DEPT_BGNDE`는 VO에 대응 속성이 없어 매핑되지 않음(무시) | XML:L97-118 |
| listFlpmnDept | select (EgovMap) | RESULT, RESULT_FLPMN, RESULT_FLMGDTL, DEPT_HIST ×2, USER_HIST ×2, CODE ×2 | addViewReference (CPS_010308, CPC_010309 팝업) / **CpocSttusController (CPS_010310)** | TO_CHAR(TO_DATE) | 없음 | 조치요구상세와 사후관리를 (PLAN_ID, DEPT_ID, SEQ_NO)로 1:1 조인. 모델명 flpmndlist | XML:L121-184 |
| update | update | TB_CPOC_RESULT_FLPMN | update.do (CPS_010308), ajaxUpdate.do(상속, 화면 미사용) | SYSDATE | 없음 | 검토자=suserId, 상태=요청 flpmnSttusCdId. **현재 상태 조건 없음**(005가 아닌 행도 승인·반려 가능) | XML:L186-196 |
| selectFlpmnCompCnt | select (Integer) | RESULT, RESULT_FLPMN | update.do (Service 내부 + Controller에서 한 번 더) | NVL, `<>` | 없음 | NVL(STTUS,'001')≠'008' 건수. **사후관리 행이 0건이면 0 → 완료 처리**(FLPMN_AT='Y' 결과만 목록에 나오므로 실제 발생은 낮음) | XML:L199-206 |
| updateResultFlpmn | update | TB_CPOC_RESULT | update.do (전체 완료 시) | - | 없음 | FLPMN_COMPT_AT만 갱신. 'N'으로 되돌리는 경로 없음 | XML:L208-212 |
| listFlpmnSelect | select (EgovMap, PageBounds) | RESULT, PLAN, CODE, DEPT_HIST, RESULT_RPRT_CHKDEPT + 서브쿼리 7개 | popup/list.do, popup/ajaxList.do (**CPC_010309**) | ROWNUM, XMLAGG, NVL, NOT IN 서브쿼리 | 없음 | `FLPMN_COMPT_AT='Y'` + **TB_CPOC_RESULT_RPRT_CHKDEPT 기준 제외** — 결과보고의 사후관리 선택은 TB_CPOC_RESULT_FLPMNDEPT에 저장되므로(CpocResultRprtMapper.xml:L292-300) **이미 다른 결과보고에 사후관리로 포함된 계획이 다시 선택될 수 있고**, 반대로 점검결과로 포함된 계획은 사후관리로 선택 불가 — 결함 의심(확인 필요) | XML:L215-315 |
| trsmTargetList | select (EgovMap) | RESULT, RESULT_FLPMN, PSN_DEPT, PSN_USER | update.do(반려 CPW_210), ajaxTrsmSend.do(독촉 CPW_212) | `(1, B.DEPT_ID) IN ((1,#{item}),…)` foreach | 없음 | 사후관리 부서의 **재직자 전원**(COM_003_001). flpmnDeptIdArr 없으면 계획의 사후관리 부서 전체 | XML:L318-336 |

- GenericMapper에 선언됐지만 XML에 없는 id: `insert`, `save`, `delete`, `duplchk`, **`updateSttus`** (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java:L17-27). 따라서 상속 URL insert.do / ajaxInsert.do / save.do / ajaxSave.do / delete.do / ajaxDelete.do / ajaxDuplChk.do / updateSttus.do / ajaxUpdateSttus.do는 호출 시 MyBatis BindingException → 실패 메시지. 이 중 RSC 등록된 것은 없음(CPS_010308_01~07, INSERT_CPSOL_MENU.sql:L598-604).
- `list` SQL은 PageBounds를 받는 GenericMapper.list(entity, pageBounds)로 호출되어 페이징 동작.
- **SQL Injection 위험 (`${}`)**: 전수 검색 결과 0건.
- **잠재 위험 (확인 필요)**: 정렬 파라미터(CommonVO sortString)가 PageBounds를 통해 페이징 플러그인 ORDER BY에 들어감 — 플러그인 소스 부재로 확인 불가 (시스템 공통).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut execution(* com.tyli.cpms..*Impl.*(..)) | CpocFlpmnExmntServiceImpl 전 메서드 | @Transactional, 조회 readOnly | context-transaction.xml |
| 어노테이션 | GenericServiceImpl 클래스 레벨 @Transactional | 동일 (중복) | 하나로 통일 | GenericServiceImpl.java:L26 |
| update.do 경계 | super.update(comFile + FLPMN 행 UPDATE) → 반려면 trsmSend(CPW_210 스레드 start) → selectFlpmnCompCnt → 0이면 updateResultFlpmn('Y') + CPW_211 스레드 start | 한 트랜잭션 | 행 검토와 완료 판정을 한 트랜잭션으로 유지, 알림은 커밋 후 | CpocFlpmnExmntServiceImpl.java:L42-68 |
| Controller 이중 조회 | Service.update 커밋 후 Controller가 selectFlpmnCompCnt를 **별도 트랜잭션으로 다시 호출**해 리다이렉트 대상 결정 | update.do | Service가 완료 여부를 반환 | CpocFlpmnExmntController.java:L73-75, L89-93 |
| 동시 검토 | 두 검토자가 마지막 2행을 동시에 승인하면 각 트랜잭션이 상대 행을 미완료로 읽어 FLPMN_COMPT_AT가 'Y'로 바뀌지 않을 수 있음 (READ COMMITTED) | update.do | 결과 행 잠금(SELECT … FOR UPDATE) 후 판정 또는 판정 재시도 | XML:L199-212 |
| 알림 스레드 | `new TrsmUtil().start()`가 트랜잭션 안에서 실행 → 롤백돼도 알림 발송, 실패는 사용자에게 안 보임 | 반려·완료·독촉 | 이벤트 기반 비동기 + 실패 로그 | CpocFlpmnExmntServiceImpl.java:L48, L60-63, L84-87 / TrsmUtil.java:L43, L68 |
| 독촉 결과 판정 | ajaxTrsmSend 성공 여부 = 수신자 수 > 0 (실제 발송 결과 아님) | ajaxTrsmSend.do | 발송 요청 접수와 결과 구분 | CpocFlpmnExmntServiceImpl.java:L78-89, CpocFlpmnExmntController.java:L104-108 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 채번 | 해당 없음 — 이 프로그램은 INSERT가 없음. 사후관리 행 키(PLAN_ID, DEPT_ID, SEQ_NO)는 CpocFlmgExmnt가 조치요구상세에서 복사 | TB_CPOC_RESULT_FLPMN | 유지 (CpocFlmgExmntMapper.xml:L263-289) |
| 검토 행 식별 | hidden flpmnDeptId·flpmnSeqNo + planId(세션 VO)로 행 지정 | - | 경로 변수 /flpmns/{deptId}/{seqNo} |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpoc/flpmnexmnt/*")` (CpocFlpmnExmntController.java:L32). 뷰 규칙: `tilessub/cpoc/flpmnexmnt/CpocFlpmnExmnt{List|View|Regist}`, 팝업은 `tilespopup/cpoc/flpmnexmnt/CpocFlpmnExmntPopup{List|View}` (L142, L177).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| (상속 list) | /cpoc/flpmnexmnt/list.do | GET/POST | String (뷰) | CpocFlpmnExmntList (list, cpocFlpmnExmntVO, ivo) | 메뉴 진입 (CPS_010308), Regist/View 목록 버튼 | GET /api/cpoc/flpmn-reviews?scope=my-dept&chkYm&from&to&comptAt&srchTy&srchWrd&page&size | 변경 | GenericController.java:L143-164 |
| (상속 search) | /cpoc/flpmnexmnt/search.do | GET/POST | String (뷰) | 동일 | CpocFlpmnExmntList.jsp:L45 | 위와 동일 | 변경 | GenericController.java:L143 |
| (상속 view + addViewReference) | /cpoc/flpmnexmnt/view.do | GET/POST | String (뷰) | CpocFlpmnExmntView (cpocFlpmnExmntVO + pvo, chkdlist, edcdlist, rvo, resultChkdlist, resultEdcdlist, flpmndlist) | CpocFlpmnExmntList.jsp:L112 (완료 Y), update 후 전체 완료 시 리다이렉트 | GET /api/cpoc/results/{planId}/flpmns (사후관리 목록) + 계획·결과는 각 공통 조회 API 재사용 | 변경 | GenericController.java:L203-218, CpocFlpmnExmntController.java:L46-64 |
| (상속 modify + addViewReference) | /cpoc/flpmnexmnt/modify.do | GET/POST | String (뷰) | CpocFlpmnExmntRegist (검토 화면) | CpocFlpmnExmntList.jsp:L114 (완료 아님), update 후 미완료 시 리다이렉트 | 위 GET 재사용 + 행별 `reviewable`(상태 005) 서버 계산 | 제거 | GenericController.java:L246-261 |
| 재정의 | /cpoc/flpmnexmnt/update.do | POST | ModelAndView (RedirectView) | 미처리 0 → redirect view.do, 그 외 → redirect modify.do + Flash(cpocFlpmnExmntVO, resultCd, message) | CpocFlpmnExmntRegist.jsp:L278 (행별 승인/반려 버튼 L186-187) | POST /api/cpoc/results/{planId}/flpmns/{deptId}/{seqNo}/review (본문: decision=APPROVE\|REJECT, exmntCn) → 응답에 allCompleted | 변경 | CpocFlpmnExmntController.java:L66-94, CpocFlpmnExmntServiceImpl.java:L42-68 |
| 추가 | /cpoc/flpmnexmnt/ajaxTrsmSend.do | POST | JsonView (resultCd, message) | 독촉 결과 | CpocFlpmnExmntRegist.jsp:L241 (params planId, flpmnDeptIdArr) | POST /api/cpoc/results/{planId}/flpmns/reminders (본문: deptIds[]) | 변경 | CpocFlpmnExmntController.java:L97-117 |
| 추가 | /cpoc/flpmnexmnt/popup/list.do (/popup/search.do) | GET/POST | String (팝업 뷰) | CpocFlpmnExmntPopupList | **CPC_010309** CpocResultRprtRegist.jsp:L266 (파라미터 srchResultRprtId) | GET /api/cpoc/flpmn-reviews/selectable?excludeReportId=&chkYm&...&page&size (사후관리 완료 결과) | 변경 | CpocFlpmnExmntController.java:L120-143 |
| 추가 | /cpoc/flpmnexmnt/popup/ajaxList.do (/popup/ajaxSearch.do) | POST | JsonView (list, cpocFlpmnExmntVO.pageTotalCnt) | | CpocFlpmnExmntPopupList.jsp:L188 | 위와 동일 | 변경 | CpocFlpmnExmntController.java:L145-157 |
| 추가 | /cpoc/flpmnexmnt/popup/view.do | GET/POST | String (팝업 뷰) | CpocFlpmnExmntPopupView (view + addViewReference 7종) | **CPC_010309** CpocResultRprtRegist.jsp:L299, CpocResultRprtView.jsp:L161 | GET /api/cpoc/results/{planId}/flpmns 재사용 | 변경 | CpocFlpmnExmntController.java:L160-178 |

- 화면 안에서 호출하는 다른 프로그램 URL: `/cpoc/result/popup/chkView.do`, `/cpoc/result/popup/edcView.do` (CpocResult 소관, CpocFlpmnExmntRegist.jsp:L214-224, View.jsp:L186-196, PopupView.jsp:L175-185), `/goPagination.do`, `/file/fileList.do`.
- 선택 결과 전달: 팝업이 `opener.fn_setFlpmnDept(arr)`로 결과보고 화면에 선택 결과를 넘김 (CpocFlpmnExmntPopupList.jsp:L266-267, CpocResultRprtRegist.jsp:L273) → React 모달 + 상태 갱신.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cpoc/flpmnexmnt/listAll.do, searchAll.do | 전체 목록 | 동작함 (부서 조건은 SQL에 있음) | 제거 |
| /cpoc/flpmnexmnt/regist.do | 등록 화면 | 빈 VO로 Regist 뷰 표시(계획·결과 영역 비어 있음) | 제거 |
| /cpoc/flpmnexmnt/insert.do, ajaxInsert.do, save.do, ajaxSave.do | 입력·저장 | XML에 `insert`·`save` 없음 → 실패 | 제거 |
| /cpoc/flpmnexmnt/delete.do, ajaxDelete.do | 삭제 | XML에 `delete` 없음 → 실패 (단, GenericServiceImpl.delete가 먼저 comFile "D"를 호출 — 확인 필요) | 제거 |
| /cpoc/flpmnexmnt/updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | XML에 `updateSttus` 없음 → 실패 | 제거 |
| /cpoc/flpmnexmnt/ajaxDuplChk.do | 중복 체크 | XML에 `duplchk` 없음 | 제거 |
| /cpoc/flpmnexmnt/ajaxUpdate.do | JSON 수정 | **동작함** — 오버라이드된 Service.update 전체 수행(승인·반려·완료 판정·알림) | 제거. **즉시 차단 권장** |
| /cpoc/flpmnexmnt/ajaxList.do, ajaxListAll.do, ajaxView.do | JSON 조회 | ajaxView는 부서 범위 없이 planId로 조회 | 제거 |
| /cpoc/flpmnexmnt/exceldown.do | 엑셀 | 부모 구현 비어 있음(GenericController.java:L697-701). RSC 등록(CPS_010308_06, INSERT_CPSOL_MENU.sql:L603) | 제거 (요건 확인) |
| /cpoc/flpmnexmnt/exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpoc/flpmnexmnt/{동작}.do, /popup/* | 결과 하위 리소스 /api/cpoc/results/{planId}/flpmns, 검토는 행 단위 /review, 목록·선택은 /api/cpoc/flpmn-reviews |
| 공유 설계 | CPS_010308 화면, CPC_010309 팝업, CPS_010310(Java 호출)이 같은 listFlpmnDept 사용 | **사후관리 목록 조회 API를 3개 메뉴 공통**으로, 검토·독촉 API는 CPS_010308 보고부서 권한만, 선택 API는 CPC_010309 권한만 |
| 요청 파라미터 | @ModelAttribute VO(세션 공유) + hidden 행 키 | JSON @RequestBody + 경로 변수 |
| 응답 형식 | Tiles JSP, RedirectView+Flash, ajax resultCd/message | 공통 응답 { code, message, data } |
| 오류 응답 | update·ajax는 resultCd, 조회는 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds + pageTotalCnt | page, size, totalCount |
| 날짜·숫자 | SQL에서 'YYYY-MM'/'YYYY-MM-DD' 변환 | ISO-8601 |
| API 문서화 | 없음 | springdoc-openapi |
| 기존 URL 호환 | | CPC_010309 결과보고 화면과 동시 전환이 어려우면 popup URL 병행 유지 (미결) |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 요청 로깅, 미인증 시 /login.do forward, selectedMenuId 세션 저장, 시스템 로그 | *.do | Spring Security 인증 + 감사 로그 | CustomInterceptor.java:L169-216 (CpocResult 문서 7.3과 동일) |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 바인딩 금지 필드 없음 → suserId·suserBgnde(검토자), **sdeptId**(목록 범위), flpmnSttusCdId(임의 상태), trsmType, flpmnComptAt 모두 요청으로 덮어쓰기 가능 | 이 Controller | DTO로 바인딩 제한 | CpocFlpmnExmntController.java:L180-185 |
| @SessionAttributes | Session | 검토 화면·ajax·선택 팝업이 같은 세션 VO 공유 | 전체 | 제거 (무상태 API) | L33 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| update.do | 실패 시 Flash 실패 메시지 + noCompCnt 초기값 0 → **실패해도 view.do로 리다이렉트**(검토 화면을 벗어남) | 실패는 오류 응답, 화면 유지 (CpocFlpmnExmntController.java:L70, L79-83, L89-90) |
| 조회·팝업 | 예외 삼킴 → 빈 화면 | 예외 전파 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 조회 | `/file/fileList.do` import — 조치요구 첨부(FLMG_UNITY_ID), 조치결과 첨부(FLMG_RESULT_UNITY_ID), 사후관리 첨부(UNITY_ID) | - | GET /api/files?unityId= (CpocFlpmnExmntRegist.jsp:L74, L91, L171) |
| 업로드 | 해당 없음 — 검토 화면에 업로드 없음. update는 super.update로 comFile 호출(효과 없음, 확인 필요) | - | 검토 API에서 파일 처리 제거 |
| 엑셀 | 해당 없음 — exceldown.do 상속(빈 구현), 화면 호출 없음. RSC는 등록됨 | - | 요건 확인 후 미제공 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. 독촉 대상 부서·알림종류가 세션 VO에 남지 않도록 요청 단위 DTO 사용 |
| 팝업 → 부모 창 콜백 | opener.fn_setFlpmnDept (CPC_010309) → React 모달 + 상태 갱신 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 (공통) | context-security.xml:L28-99 |
| URL 권한 등록 | 등록됨: list, search, view, modify, update, exceldown, popup/view (CPS_010308_01~07 → 메뉴 CPS_010308). **미등록**: ajaxTrsmSend.do, popup/list.do, popup/search.do, popup/ajaxList.do, popup/ajaxSearch.do, 상속 ajax* | 화면에서 쓰는 모든 API를 권한 자원으로 등록, 미등록 기본 거부 | INSERT_CPSOL_MENU.sql:L598-604, L1973-1979 |
| 잘못 등록된 자원 | CPC_010309_12/13이 `/cpoc/resultrprt/popup/flpmnList.do`·`flpmnSearch.do`로 등록 — CpocResultRprtController에 해당 매핑 없음(클래스 매핑만) → **실제 호출되는 /cpoc/flpmnexmnt/popup/list.do는 보호되지 않음** (CPC_010309_10/11 planList·planSearch도 같은 문제) | 실제 URL로 자원 재등록 | INSERT_CPSOL_MENU.sql:L616-619, CpocResultRprtController.java:L15 |
| 메뉴별 권한 | CPS_010308 → CPS_ 메뉴 권한 전체(ADMIN, MANAGE, **STOPRT(집행부서)**, CNFIT, COACH, INFPT, AUDIT, MNGMT). CPC_010309 화면 사용자가 popup/view.do를 열 수 있는 것은 같은 사용자가 CPS_010308 권한도 가지기 때문(ROLE_COACH 등) | TO-BE: 검토·독촉 = CPS_010308 권한 + 보고부서 본인, 선택 = CPC_010309 권한, 사후관리 조회 = CPS_010308·CPS_010310·CPC_010309 합집합 | INSERT_CPSOL_MENU.sql:L3134-L3159 / blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_BASIS.sql:L21 |
| ROLE_COACH 존재 여부 | 기본 데이터 스크립트에서 TB_COSY_AUTH의 ROLE_COACH(사무지도) INSERT가 주석 처리 → 스크립트 기준 CPC_ 자원은 ADMIN·MANAGE에만 열림 — 운영 DB 확인 필요 | 운영 권한 데이터 확인 후 확정 | INSERT_COMSOL_BASIS.sql:L23, context-security.xml:L120-121 |
| 데이터 범위 | list만 `B.REPRT_DEPT_ID = #{sdeptId}`. view/modify/update/ajaxTrsmSend/popup/* 는 planId만으로 처리 → **다른 부서 사후관리를 조회·승인·반려·독촉 가능(IDOR)**. CPS_010308은 ROLE_STOPRT(집행부서) 전체에 열려 있음 | 서버에서 계획 보고부서 = 사용자 부서 확인 | CpocFlpmnExmntMapper.xml:L74, L117, L193-195, L328 |
| sdeptId·suserId 위조 | CommonVO 세터 public + DISALLOWED_FIELDS 빈 배열 → `sdeptId`로 다른 부서 목록 조회, `suserId`로 검토자 위조 (확인 필요: 바인딩 순서) | 인증 정보에서 주입 | CommonVO.java:L126-135, L582, CpocFlpmnExmntController.java:L180-185, CpocFlpmnExmntMapper.xml:L188-189 |
| 상태 전이 검증 | 승인·반려 버튼은 행 상태 005일 때만 **화면에 표시**, 독촉 체크박스는 005·008이 아닐 때만 활성. 서버 update는 현재 상태 무관하게 요청 flpmnSttusCdId 저장 → 미제출(001) 행 승인, 완료(008) 행 반려, 임의 코드 저장 가능 | 서버에서 현재 상태 005일 때만 008/006 허용, 그 외 거부 | CpocFlpmnExmntRegist.jsp:L145-152, L181, L184-192 / CpocFlpmnExmntVO.java:L14-20 / XML:L186-196 |
| 비밀번호 | hash="plaintext" (시스템 공통) | 공통 문서 | context-security.xml:L94 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로는 확인 필요 (공통)
- [ ] IDOR: planId·deptId·seqNo만으로 다른 부서 사후관리 승인·반려·독촉 (8.1)
- [ ] 파라미터 위조: sdeptId(목록 범위), suserId(검토자), flpmnSttusCdId(임의 상태) (8.1)
- [ ] 동작하는 미사용 상속 URL ajaxUpdate.do → 즉시 차단
- [ ] 미등록·잘못 등록된 URL(ajaxTrsmSend, popup/list·ajaxList) 권한 확인 — 독촉 알림 남발(스팸) 가능
- [ ] CSRF: @RequestMapping 메서드 미지정(GET으로도 update·독촉 가능)
- [ ] XSS: 검토의견(4000byte) — React 출력 이스케이프
- [ ] 서버 입력 검증 부재: 검토의견 필수·길이는 클라이언트만 확인 (CpocFlpmnExmntRegist.jsp:L256-264), 서버 validator 없음
- [ ] 오류 메시지에 예외 문구 노출 (StringUtil.getExceptionMsg)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpoc/flpmnexmnt 패키지에 @Scheduled, Quartz, JobLauncher 없음. 시스템 Quartz(cocm/quartz)에도 cpoc 참조 0건. 사후관리 제출 독촉(CPW_212)은 검토자가 버튼으로 수동 발송 | - | - | 자동 독촉 요건이 있으면 신규 스케줄로 검토 (미결) | blueit/cpms/src/main/java/com/tyli/cpms/cpoc/flpmnexmnt/, blueit/cpms/src/main/java/com/tyli/cpms/cocm/quartz/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 사후관리 반려 알림 (CPW_210) | 메일 등 알림 채널 (TrsmEmail, TB_COSY_TRSM_*) | 송신 | TrsmUtil(Thread) | `setTrsmType("CPW_210"); trsmSend()` → trsmTargetList(사후관리 부서 재직자). **반려된 행의 부서만이 아니라 계획의 사후관리 부서 전체에 발송** — 같은 구조의 CpocFlmgExmnt는 반려 부서만 지정함(CpocFlmgExmntServiceImpl.java:L51-56) | 이벤트(반려 시) | 반려 행의 부서로 한정, 커밋 후 비동기 | CpocFlpmnExmntServiceImpl.java:L46-49, L78-90 / INSERT_CPSOL_BASIS.sql:L192 |
| 사후관리 완료 알림 (CPW_211) | 동일 | 송신 | TrsmUtil(Thread) | 모든 행 008 → `trsmChrgUserArr("CGI_002")` → CPW_211 | 이벤트(마지막 승인 시) | 커밋 후 비동기 | CpocFlpmnExmntServiceImpl.java:L52-64 / INSERT_CPSOL_BASIS.sql:L193 |
| 사후관리 제출 독촉 (CPW_212, 양식 CPW_212_001 → 링크 CPS_010307) | 동일 | 송신 | TrsmUtil(Thread) | ajaxTrsmSend.do → trsmType 고정 "CPW_212" → 체크한 부서(flpmnDeptIdArr)의 재직자 | 수동(버튼) | 알림 API + 발송 이력·중복 발송 제한 | CpocFlpmnExmntController.java:L97-117 / INSERT_CPSOL_BASIS.sql:L194, L330 |
| 결재 연동 | 사내 결재 모듈 com.tyli.cpms.cosy.sanctn | - | GenericServiceImpl.update가 getSanctnId/comSanctn 호출 | 이 프로그램 화면은 `sanctnVriablNm`을 보내지 않아 **실제 결재 처리 없음**. 사후관리 결재는 이전 단계 CpocFlpmn(결재종류 CPW_00204)의 sanctnAfterCall이 행 상태를 005로 바꾸며, 이 프로그램은 그 005 행을 검토 | - | 결재 호출 제거. CpocFlpmn 결재 상태 매핑(COM_011_005 → CPW_212_005)과 이 프로그램 검토 조건(005)을 같은 상태 규칙으로 관리 | SanctnServiceImpl.java:L73-76, L104-117 / CpocFlpmnServiceImpl.java:L36-64 / CpocFlpmnRegist.jsp:L16-18 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg / getExceptionMsg | SLF4J + 공통 예외 처리 |
| 접속·감사 로그 | CustomInterceptor.postHandle이 URL 접미어별 SysLog 저장 | 감사 로그 AOP/Interceptor 이관. **검토(승인·반려) 이력은 행에 마지막 값만 남음**(EXMNT_ID·EXMNT_DT·EXMNT_CN 덮어쓰기) — 이력 보존 요건 확인 |
| 알림 이력 | TrsmLogService (TrsmUtil 내부) | 공통 알림 서비스 이력 유지 |
| 개인정보 접속기록 | 해당 없음 — 요건 확인 필요 | - |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR, 수동 배포 (공통 기준선) | 시스템 공통 문서 따름 | **배포 순서 제약**: 이 프로그램과 CpocFlpmn(부모 VO), CpocSttus(Service 참조), CpocResultRprt(팝업 호출), CpocPlan·CpocResult(조회 의존), CpocFlmgExmnt(FLPMN 행 생성)를 같은 릴리스로 배포 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 검토 목록·선택 API 응답 시간 (행마다 TB_CPOC_RESULT_FLPMN 서브쿼리 7개, XMLAGG) | AS-IS 이하 | API 비교·부하 테스트 |
| NF-002 | 성능 | 검토 상세(계획 3 + 결과 3 + 사후관리 1 = SQL 8회) | AS-IS 이하 | 부하 테스트 |
| NF-003 | 정합성 | 알림(반려·완료·독촉)은 DB 커밋 성공 시에만 발송 | 롤백 시 발송 0건 | 장애 주입 테스트 |
| NF-004 | 정합성 | 마지막 행 동시 승인 시에도 FLPMN_COMPT_AT가 'Y'로 확정 | 누락 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 사후관리 검토 도메인 서비스(승인·반려·완료 판정·알림 대상 결정), Mapper(@MybatisTest) 8개 SQL | 주요 분기 100% |
| API 비교 테스트 | 검토 목록·사후관리 목록·선택 목록을 AS-IS와 비교 | 데이터 일치 |
| 공유 회귀 테스트 | CPS_010308 검토, CPS_010310 현황 상세의 사후관리 목록, CPC_010309 결과보고 사후관리 선택·조회, CPS_010307 등록 → 결재 완료(005) → 검토 연계 | 시나리오 통과 |
| SQL 결과 비교 | XMLAGG→LISTAGG, 다중값 IN 변경 SQL | 100% 일치 |
| 보안 점검 | 8.2 (IDOR, 상태 위조, 미등록 URL) | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | CpocFlpmnExmntController의 GenericController 상속을 제거하고 7.1(A)의 9개 URL 기능만 명시적 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | CpocFlpmnExmntServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 불필요한 첨부(comFile)·결재(sanctn) 호출을 없앤다 | 5.1, 5.2, 10 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap 반환을 DTO로, CpocFlpmnVO 상속을 검토 요청 DTO·사후관리 행 DTO·검색 조건 DTO로 대체한다 | 5.1, 공유 현황 | TC-EGV-003 | |
| REQ-EGV-004 | 예외 삼킴을 없애고, 검토 실패 시 화면을 벗어나는 리다이렉트 대신 오류 응답을 반환한다 | 7.4 | TC-EGV-004 | |
| REQ-DAT-001 | CpocFlpmnExmntMapper.xml SQL 8개를 이관하고 결과가 AS-IS와 같아야 한다 (XMLAGG 집계, 다중값 IN 포함) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 행 검토와 전체 완료 판정(FLPMN_COMPT_AT)을 한 트랜잭션에서 동시성 안전하게 처리하고, 완료 여부를 Service가 반환한다 (Controller 재조회 제거) | 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | 결과보고 선택 목록의 제외 기준 테이블(TB_CPOC_RESULT_RPRT_CHKDEPT vs TB_CPOC_RESULT_FLPMNDEPT)을 업무 확인 후 바로잡는다 (공유: CPC_010309) | 6.2 listFlpmnSelect | TC-DAT-003 | |
| REQ-DAT-004 | 사후관리 행이 0건인 결과를 완료로 판정하지 않도록 조건을 보완한다 | 6.2 selectFlpmnCompCnt | TC-DAT-004 | |
| REQ-WEB-001 | 검토 목록 API는 로그인 사용자 부서(계획 보고부서) 범위로 결과 완료·사후관리 대상 건을 점검년월·기간·완료여부·제목/내용 검색과 페이징으로 제공한다 | 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | **사후관리 목록 조회 API는 CPS_010308 검토 화면, CPS_010310 현황, CPC_010309 결과보고 조회 팝업이 공통으로 쓰도록 하나로 설계**하고, CpocSttus는 Service 직접 호출 대신 이 API(또는 공개 조회 인터페이스)를 쓴다 (공유) | 공유 현황, 7.1 view/popup/view | TC-WEB-002 | |
| REQ-WEB-003 | 행별 검토 API(승인/반려 + 검토의견)를 제공하고 응답에 전체 완료 여부를 포함한다 | 7.1 update | TC-WEB-003 | |
| REQ-WEB-004 | 미제출 부서 독촉 API를 제공하고 대상 부서를 요청 본문으로만 받는다 (세션 잔존 금지) | 7.1 ajaxTrsmSend, 2.2 | TC-WEB-004 | |
| REQ-WEB-005 | 결과보고(CPC_010309)용 선택 API는 결과 완료·사후관리 완료이면서 다른 결과보고에 포함되지 않은 결과만 반환하고, 수정 중 결과보고 ID는 제외 대상에서 뺀다 (공유) | 7.1 popup/list | TC-WEB-005 | |
| REQ-WEB-006 | 상속으로 생긴 미사용 URL(ajaxUpdate, insert, save, delete, updateSttus, regist, listAll, ajax*, exceldown*)은 만들지 않는다 | 7.1 (B) | TC-WEB-006 | |
| REQ-WEB-007 | 검토 의견은 서버에서 필수·4000byte 이하로 검증한다 | 3.1, 8.2 | TC-WEB-007 | |
| REQ-SEC-001 | 메뉴별 권한을 분리한다: 검토·독촉 API는 CPS_010308 권한 + 계획 보고부서 본인, 선택 API는 CPC_010309 권한, 사후관리 조회 API는 CPS_010308·CPS_010310·CPC_010309 권한 합집합 (공유) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | planId·deptId·seqNo로 접근하는 검토·독촉 API에서 계획 보고부서 소유를 서버에서 확인한다 (IDOR 차단) | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 검토는 행 상태가 005일 때만 008/006으로 전이를 허용하고, suserId·sdeptId·상태값은 요청이 아닌 인증 정보·서버 규칙으로 결정한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 실제 호출 URL(ajaxTrsmSend, popup/list·ajaxList)을 권한 자원으로 등록하고, 존재하지 않는 URL로 등록된 CPC_010309_10~13을 정리하며 미등록 URL은 기본 거부한다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 상태 변경·알림 발송 API는 POST로만 허용한다 | 8.2 | TC-SEC-005 | |
| REQ-INT-001 | 반려(CPW_210)·완료(CPW_211)·독촉(CPW_212) 알림은 트랜잭션 커밋 후 비동기로 발송하고 실패를 기록한다 | 6.3, 10 | TC-INT-001 | |
| REQ-INT-002 | 반려 알림은 반려된 행의 부서 재직자에게만 발송한다 (CpocFlmgExmnt와 동일 규칙) | 10 | TC-INT-002 | |
| REQ-INT-003 | 사후관리 행 상태 규칙(CpocFlmgExmnt 생성 → CpocFlpmn 결재 완료 005 → 이 프로그램 008/006)을 하나의 도메인 상태 규칙으로 관리한다 (공유) | 공유 현황, 10 | TC-INT-003 | |
| REQ-LOG-001 | 시스템 접속 로그를 TO-BE API에도 같은 처리코드로 남기고, 검토 이력 보존 요건을 확인해 반영한다 | 11 | TC-LOG-001 | |
| REQ-BLD-001 | CpocFlpmnExmnt와 연관 프로그램(CpocFlpmn, CpocSttus, CpocResultRprt, CpocPlan, CpocResult, CpocFlmgExmnt)을 같은 릴리스로 전환·배포한다 (공유) | 12, 15.1 | TC-BLD-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — Java 참조**: CpocSttusController(CPS_010310)가 CpocFlpmnExmntService.listFlpmnDept와 CpocFlpmnExmntVO를 직접 사용. CPS_010308 요구로 SQL 컬럼 별칭(FLPMN_STTUS_CD_ID 등)·VO를 바꾸면 사무점검 현황 상세가 깨짐 | 상 | 중 | 사후관리 조회 API·DTO 계약 고정 (REQ-WEB-002, REQ-BLD-001) | |
| RSK-002 | **공유로 인한 변경 영향 — VO 상속**: CpocFlpmnExmntVO가 CpocFlpmnVO(CPS_010307 소유)를 상속. CpocFlpmn 쪽 필드·getCalBtn 변경이 이 프로그램 바인딩·버튼 표시에 그대로 전파 | 중 | 중 | 상속 해소, 프로그램별 DTO (REQ-EGV-003) | |
| RSK-003 | **공유로 인한 변경 영향 — 팝업 URL/선택 조건**: popup/list·ajaxList·view는 CPC_010309 결과보고 전용인데 이 패키지에 있고, 선택 조건이 CpocResultRprt 테이블(TB_CPOC_RESULT_RPRT_CHKDEPT)에 의존. CPS_010308 요구로 VO 검색 필드나 SQL 조건을 바꾸면 결과보고 선택 목록이 바뀜. 제외 기준 테이블 결함 의심(REQ-DAT-003) | 상 | 중 | 선택 API 계약 문서화, CpocResultRprt와 회귀 테스트 | |
| RSK-004 | **공유로 인한 변경 영향 — 공동 쓰기 테이블**: TB_CPOC_RESULT_FLPMN 상태를 CpocFlmgExmnt·CpocFlpmn·이 프로그램이, TB_CPOC_RESULT.FLPMN_AT/FLPMN_COMPT_AT를 CpocFlmgExmnt·이 프로그램이 기록하고 CpocSttus·CpocResultRprt가 읽음. 한 프로그램만 상태 규칙을 바꾸면 검토 대상 누락·완료 오판정 | 상 | 중 | 도메인 상태 규칙 단일화 (REQ-INT-003) | |
| RSK-005 | **공유로 인한 변경 영향 — 권한**: popup/view는 CPS_010308 자원으로만 등록, popup/list·ajaxList는 미등록, CPC_010309에는 존재하지 않는 URL이 등록. TO-BE에서 메뉴 단위 권한을 엄격히 적용하면 CPC_010309 화면의 사후관리 선택·조회가 차단될 수 있음 | 상 | 중 | 조회/검토/선택 권한 분리 설계 (REQ-SEC-001, REQ-SEC-004) | |
| RSK-006 | 서버 상태 검증·소유 부서 확인 없음 → 다른 부서 사후관리 임의 승인·반려, ajaxUpdate.do로도 동일 | 상 | 중 | REQ-SEC-002, REQ-SEC-003, ajaxUpdate 차단 | |
| RSK-007 | 반려 알림이 사후관리 부서 전체에 발송되어 업무 혼선 | 중 | 상 | REQ-INT-002 | |
| RSK-008 | 트랜잭션 안에서 알림 스레드 시작 → 롤백돼도 알림 발송, 동시 승인 시 완료 플래그 누락 | 중 | 하 | REQ-INT-001, REQ-DAT-002 | |
| RSK-009 | @SessionAttributes VO에 독촉 대상 부서가 남아 이후 반려 알림 대상이 달라짐 (확인 필요) | 중 | 하 | 무상태 API (REQ-WEB-004) | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 선택 팝업 제외 기준을 TB_CPOC_RESULT_FLPMNDEPT로 바꿔야 하는지(현행 TB_CPOC_RESULT_RPRT_CHKDEPT) — 운영 데이터로 중복 포함 사례 확인 | 6.2 | 업무 담당·개발팀 | | 미결 | |
| 3 | 반려 알림 대상(부서 전체 vs 반려 부서)의 업무 의도 | 10 | 업무 담당 | | 미결 | |
| 4 | 미등록 URL(ajaxTrsmSend, popup/list·ajaxList)이 운영에서 인증 사용자 전체에 열려 있는지, CPC_010309_10~13 자원 오등록 정리 | 8.1 | 개발팀·운영팀 | | 미결 | |
| 5 | 운영 DB에 ROLE_COACH(사무지도) 권한이 존재하는지 | 8.1 | 운영팀 | | 미결 | |
| 6 | goAjax로 보낸 배열 파라미터 flpmnDeptIdArr의 바인딩 형식(flpmnDeptIdArr vs flpmnDeptIdArr[])과 세션 VO 잔존 여부 | 2.2, 7.3 | 개발팀 | | 미결 | |
| 7 | 반려된 행(006)이 CpocFlpmn에서 재작성·재결재되어 다시 005로 오는 흐름 확인(CpocFlpmnVO.getCalBtn에 006 포함) | 10 | 업무 담당 | | 미결 | |
| 8 | 자동 독촉 스케줄 요건, 엑셀 다운로드(RSC CPS_010308_06 등록, 구현 없음) 요건 | 9, 7.5 | 업무 담당 | | 미결 | |
| 9 | 라이브러리 버전 (WEB-INF/lib 저장소 없음) | 3.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpocFlpmnExmntController extends GenericController | CpocFlpmnReviewController(검토·독촉 — CPS_010308) + 사후관리 조회·선택 API(3개 메뉴 공통 / CPC_010309) |
| CpocFlpmnExmntServiceImpl extends GenericServiceImpl | 사후관리 도메인 서비스(@Service, @Transactional) — CpocFlpmn 등록과 상태 규칙 공유 |
| CpocFlpmnExmntMapper (egov @Mapper) | MyBatis @Mapper |
| CpocFlpmnExmntVO extends CpocFlpmnVO | 검토 요청 DTO, 사후관리 행 DTO, 검색 조건 DTO |
| hidden flpmnDeptId·flpmnSeqNo + 세션 planId | 경로 변수 {planId}/{deptId}/{seqNo} |
| TrsmUtil.start() | 알림 이벤트 + AFTER_COMMIT 리스너 |
| Tiles 뷰 / 팝업 opener 콜백 | 제거 (React 모달) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMap, EgovMessageSource, EgovUserDetailsHelper(간접)
- [x] import javax.servlet, javax.annotation.Resource
- [x] `${` 검색: 0건
- [x] Oracle 종속: ROWNUM, XMLAGG/XMLELEMENT/EXTRACT, NVL, CASE, TO_CHAR/TO_DATE, SYSDATE, REPLACE, 다중값 IN
- [x] 뷰 반환: list/view/modify + 팝업 2종, update 재정의
- [x] 외부 참조: 피참조 Service 1곳(CpocSttus), 팝업 호출 2곳(CpocResultRprt), 의존 Service 2개(CpocPlan, CpocResult), 부모 VO CpocFlpmnVO, include 2종
- [x] 배치 0건, 연계: 알림(TrsmUtil CPW_210/211/212), 결재 없음(이전 단계 CpocFlpmn에서 결재)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 사후관리 조회 DTO·API 계약 확정 (CPS_010308·CPS_010310·CPC_010309 공통, 선택 목록 포함)
2. 사후관리 도메인 서비스 작성 (상태 전이 규칙 단일화, 완료 판정 동시성, 알림 이벤트)
3. Mapper XML 이관 (EgovMap 제거, 선택 제외 기준 확정, 완료 판정 보완)
4. REST Controller (검토/독촉/조회/선택 분리, 권한·소유 부서·상태 검증)
5. 연관 프로그램(CpocFlpmn, CpocSttus, CpocResultRprt, CpocPlan, CpocResult, CpocFlmgExmnt)과 함께 회귀 테스트·배포
