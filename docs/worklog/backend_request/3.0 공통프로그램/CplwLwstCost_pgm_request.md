# CplwLwstCost 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.48. 소송 상세 화면의 **소송비용** 탭(TB_CPLW_LWST_COST: 1·2·3심 착수금·성공보수금, 첨부)을 담당하는 Controller(`/cplw/lwstcost/*`)입니다. 소송 마스터(CplwLwst) 상세 화면에 include되어 마스터와 같은 두 메뉴에서 쓰입니다. 하위 탭 5개는 복제 구조이며 **공통 구조는 CplwLwst_pgm_request.md 부록 D 참조**. 이 문서는 소송비용 고유 사항만 상세히 적습니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_040101 | 법무지원 > 소송관리 > 소송 관리현황 | 관리부서 CPW (COM_005_002) | include(상세 탭) + 팝업 | `/cplw/lwstcost/listAll.do`(c:import, plwstId), view.do, regist.do, modify.do, insert.do, update.do, ajaxDelete.do, ajaxListAll.do | CplwLwstView.jsp:L107-114, L146-168 / CplwLwstCostList.jsp:L8, L45 / CplwLwstCostView.jsp:L53-56, L70, L76 / CplwLwstCostRegist.jsp:L69 |
| CPS_040101 | 법무지원(현업) > 소송관리 > 소송 현황 | 현업 CPS (COM_005_003) | include(상세 탭) + 팝업(조회) | listAll.do, view.do (+ ajaxListAll.do) | 동일 (버튼은 calBtn=false로 숨김) |

출처(메뉴·자원): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L85, L222, L1150-1156(자원 CPW_040101_21 list, _23 view, _24 regist, _25 modify, _26 insert, _27 update, _28 delete), L2527-2533(CPW 매핑), L2561-2562(CPS: _21, _23만).

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 항목 | CPW_040101 (관리부서) | CPS_040101 (현업) | 근거 |
|---|---|---|---|
| 탭 목록 조회 범위 | 해당 소송의 비용 전부 | 동일 (부서·사용자 조건 없음) — 변호사 보수 금액이 현업에 노출 | CplwLwstCostMapper.xml:L22-28 |
| 행 추가·수정·삭제 버튼 | 세션 menuMngrAt='Y'일 때만 | 항상 숨김 | CplwLwstCostList.jsp:L5-10, CplwLwstCostView.jsp:L53-57, CplwLwstCostRegist.jsp:L54 |
| URL 권한 | 7개 자원 전부 | list/view만 | INSERT_CPSOL_MENU.sql:L2527-2533, L2561-2562 |
| 삭제 URL | 미등록 ajaxDelete.do 사용 | 직접 호출 시 삭제 가능한 것으로 보임(확인 필요) | CplwLwstCostView.jsp:L74-82 |
| 화면 파라미터 | plwstId / lwstId, costSn / 저장: lwstId(세션 cplwLwstVO), costSn, firInstDepst, firInstRwmny, seInstDepst, seInstRwmny, thrInstDepst, thrInstRwmny, unityId | 동일 | CplwLwstCostRegist.jsp:L9-46 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

표기 규칙은 CplwLwst_pgm_request.md 0장과 같습니다. 출처 약어:

| 약어(파일명) | 전체 경로 |
|---|---|
| CplwLwstCostController.java 외 Java | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwstcost/ |
| CplwLwstCostMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lwstcost/CplwLwstCostMapper.xml |
| CplwLwstCost.xml (validator) | blueit/cpms/src/main/resources/validator/cplw/lwstcost/CplwLwstCost.xml |
| CplwLwstCost{List,View,Regist}.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwstcost/ |
| CplwLwstView.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwst/CplwLwstView.jsp |
| INSERT_CPSOL_MENU.sql / CREATE_TB_CPSOL.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/, 10.CREATE_ORACLE/ |
| GenericController.java / GenericServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CplwLwstCostController (사용 메뉴 2개) / 소송비용 탭 |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열 / Spring 3.2 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 3개를 소송 상세 React 화면의 탭·모달로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CplwLwstCostController(114줄), Service(8), ServiceImpl(17), Mapper(14), VO(85), CplwLwstCostMapper.xml(85줄, SQL 6개), validator(58줄), JSP 3개(220줄) |
| 제외 범위 | 소송 마스터, 공통 파일 — 의존 관계만 |
| 전환 원칙 | `/api/lawsuits/{lwstId}/costs` 하위 리소스로 통합 |
| 전제 조건 | TB_CPLW_LWST_COST 스키마 변경 없음 |
| 제약 사항 | 변호사 보수 금액은 계약·재무 민감 정보 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 소송비용(COST) | TB_CPLW_LWST_COST. PK (LWST_ID, COST_SN NUMBER(10)) |
| 착수금(DEPST) / 성공보수금(RWMNY) | FIR_/SE_/THR_INST_ 접두 = 1·2·3심. 모두 VARCHAR2(30) 문자열 (CREATE_TB_CPSOL.sql:L3225-3239) |

## 2. AS-IS 시스템 현황

공통 기준선과 CplwLwst 2장을 따릅니다.

| 항목 | 내용 | 출처 |
|---|---|---|
| 세션 사용 | `@SessionAttributes(types=CplwLwstCostVO.class)` + 마스터 세션 속성 cplwLwstVO 참조 (부록 D.4) | CplwLwstCostController.java:L25 |
| 소스 규모 | Java 5개 238줄 / 오버라이드 4개(listAll, view, regist, modify) / XML SQL 6개 / JSP 3개 | |
| 모듈 | com.tyli.cpms.cplw.lwstcost. CplwLwstServiceImpl이 Mapper 주입·deleteAll 호출 | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwst/CplwLwstServiceImpl.java:L11, L25-26, L49 |

## 3. 의존성·라이브러리 분석

공통 구조와 같음 (CplwLwst 3장). 엑셀 없음. 비공개 라이브러리 해당 없음.

## 4. 설정 분석

CplwLwst 4장과 같음. 고유: validator form `cplwLwstCostVO` (CplwLwstCost.xml:L8-57), 메시지 cpw.lw.lwstCost.* (blueit/cpms/src/main/resources/message/message-common.properties:L2025-2035).

## 5. eGov 프레임워크 의존 코드 분석

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController | 상속 | CplwLwstCostController.java:L26 | 상속 URL + 오버라이드 4개 | 제거 (부록 D.2) | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CplwLwstCostServiceImpl.java:L10 | 기본 CRUD | 일반 @Service | 하 |
| @Mapper / EgovMap | 어노테이션·반환 | CplwLwstCostMapper.java, CplwLwstCostMapper.xml:L22 | list | DTO | 하 |
| BaseException / EgovBizException | throws/catch | Controller 전반 | 예외 삼킴 | 업무 예외 | 하 |

공통컴포넌트: 첨부파일(부록 D.5), 결재 연동 없음.

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 dataSource 1개.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cplw/lwstcost/CplwLwstCostMapper.xml | MyBatis | CplwLwstCostMapper | 6 (+sql 조각 1) | NVL, SUBSTR/TO_NUMBER, SYSDATE | 이관, 금액 타입 결정 | 하 | L1-85 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| lwstCostColumns | sql 조각 | TB_CPLW_LWST_COST | list, view | - | - | 없음 | 조인 없음 | L4-20 |
| list | select (EgovMap) | 동일 | listAll.do(두 메뉴), ajaxListAll.do(미등록) | lwstId | - | 없음 | ORDER BY RGS_DT DESC | L22-28 |
| view | select (VO) | 동일 | view.do, modify.do | lwstId, costSn | - | 없음 | | L30-36 |
| insert | insert (+selectKey) | 동일 | insert.do (CPW) | lwstId(세션 마스터 값), 금액 6개, unityId, suserId | NVL(MAX(TO_NUMBER(SUBSTR(COST_SN,0))))+1, SYSDATE | 없음 | 금액은 화면 setNumComma가 넣은 **쉼표 포함 문자열** 그대로 저장 | L38-57 |
| update | update | 동일 | update.do (CPW) | 금액 6개, unityId, suserId, lwstId, costSn | SYSDATE | 없음 | PK 컬럼(LWST_ID, COST_SN) 같은 값으로 SET. UPD_USER_ID=#{suserId} | L59-74 |
| delete | delete | 동일 | ajaxDelete.do (미등록), delete.do(미사용) | lwstId, costSn(세션 VO) | - | 없음 | | L76-80 |
| deleteAll | delete | 동일 | CplwLwstServiceImpl.delete | lwstId | - | 없음 | | L82-85 |

- `${}` 0건. XML에 없는 상속 id: save, duplchk, updateSttus.
- 구조 특이점: 1행에 1·2·3심 금액 6개를 모두 담는데 소송별로 여러 행을 허용(COST_SN). 심급별 행인지 변경 이력인지 소스로 판단 불가(확인 필요). 합계 계산 기능 없음.

### 6.3 트랜잭션

공통(GenericServiceImpl @Transactional, 첨부 저장과 DML 한 트랜잭션). 마스터 삭제 시 deleteAll 포함.

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| COST_SN | selectKey MAX+1 (lwstId별) | TB_CPLW_LWST_COST | 동시성 보장 채번 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cplw/lwstcost/*")` (CplwLwstCostController.java:L24). 공통 메서드 구조는 CplwLwst 부록 D.2와 줄 단위로 같음(diff 결과 공백 차이만).

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| **오버라이드** listAll | /cplw/lwstcost/listAll.do | GET(c:import) | String(JSP 조각) | CplwLwstCostList, 모델 list | CplwLwstView.jsp:L110-112 (두 메뉴) | GET /api/lawsuits/{lwstId}/costs | 변경 | CplwLwstCostController.java:L32-57 |
| 상속 ajaxListAll | /cplw/lwstcost/ajaxListAll.do | POST(goAjax, 파라미터 없음) | jsonView | {list} | CplwLwstCostList.jsp:L45 | 위와 동일 | 변경 | GenericController.java:L494-505 |
| **오버라이드** view | /cplw/lwstcost/view.do | POST(goPopupPost) | String(뷰) | tilespopup CplwLwstCostView (POPUP_TITLE 소송비용 정보, 첨부 목록) | CplwLwstCostList.jsp:L31 행 클릭 → CplwLwstView.jsp:L151-158 | GET /api/lawsuits/{lwstId}/costs/{costSn} | 변경 | CplwLwstCostController.java:L59-76 |
| **오버라이드** regist / modify | /cplw/lwstcost/regist.do, modify.do | POST | String(뷰) | tilespopup CplwLwstCostRegist | CplwLwstCostList.jsp:L8, CplwLwstCostView.jsp:L54-55 (calBtn) | (React 모달) | 제거 | CplwLwstCostController.java:L78-105 |
| 상속 insert / update | insert.do, update.do | POST(multipart) | RedirectView → view.do | 검증 → comFile("S") → DML | CplwLwstCostRegist.jsp:L64-71 | POST /costs, PUT /costs/{costSn} | 변경 | GenericController.java:L308-367 |
| 상속 ajaxDelete | ajaxDelete.do | POST(goAjax, 파라미터 없음) | jsonView | 세션 VO 기준 삭제, 첨부 미삭제 | CplwLwstCostView.jsp:L74-82 | DELETE /costs/{costSn} | 변경 | GenericController.java:L669-687 |

(B) 추가 매핑 없음. (C) 상속 URL 문제는 CplwLwst 부록 D.7.

### 7.2 API 설계 원칙

CplwLwst 7.2와 같음. 고유: 금액 6개는 API에서 숫자(Long/BigDecimal)로 주고받고 저장 형식은 미결 1에 따름.

### 7.3 Interceptor·Filter·ArgumentResolver

공통. DISALLOWED_FIELDS 빈 배열 (CplwLwstCostController.java:L107-112) → suserId 위조 시 UPD_USER_ID·RGS_USER_ID 임의 기록.

### 7.4 예외 처리

공통. 저장 실패 시 regist.do로 재이동(입력 유실) (CplwLwstCostView.jsp:L69-71).

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | CplwLwstCostRegist.jsp:L46 `/file/fileUpload.do` | 확장자 제한 없음 | 공통 파일 API |
| 첨부 목록 | CplwLwstCostView.jsp:L45 `/file/fileList.do` | - | |
| 첨부 삭제 | 행·마스터 삭제 시 미삭제 (부록 D.5) | - | 함께 삭제 |
| 엑셀 | 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

팝업 + `eval("opener.fn_ajaxCostList()")` (CplwLwstCostView.jsp:L65-68, L77-80) → React 모달. 세션 VO 제거.

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 자원 | CPW_040101_21, _23~_28 | 사용 API만 | INSERT_CPSOL_MENU.sql:L1150-1156 |
| 메뉴별 | CPW_040101 전부 / CPS_040101 _21, _23 | REQ-SEC-001 | L2527-2533, L2561-2562 |
| 미등록 URL | listAll.do, ajaxListAll.do, **ajaxDelete.do**, ajaxInsert/ajaxUpdate/ajaxView 등 | 전부 권한 등록 또는 제거 | DATABASE grep 0건 |
| 민감 정보 접근 통제 | 비용 조회에 부서·사용자 검사 없음 → 현업 메뉴 권한자 전원이 모든 소송의 변호사 보수 열람 | 현업 조회 허용 여부 결정(미결 2) | CplwLwstCostMapper.xml:L22-36 |
| 쓰기 서버 검증 | 버튼 숨김만 | 마스터 쓰기 권한자만 | CplwLwstCostView.jsp:L53-57 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] 접근 통제: 비용 정보 조회 범위 무제한, ajax URL 미등록
- [ ] 권한 우회: 현업의 ajaxDelete 직접 호출 (부록 D.7)
- [ ] 세션 의존 오기록 (부록 D.4)
- [ ] 금액 서버 검증 없음: validator는 maxlength 30만 (CplwLwstCost.xml:L9-56) → 숫자 아닌 값 저장 가능

## 9. 배치·스케줄러

해당 없음 (lwstcost 패키지 org.quartz/@Scheduled 0건).

## 10. 외부 연계

해당 없음 (결재 무동작, 외부 호출 0건).

## 11. 로깅·예외·모니터링

공통 시스템 로그(CustomInterceptor). 비용 열람 감사 필요 여부는 마스터 REQ-LOG-001과 함께 결정.

## 12. 빌드·배포·운영 환경

공통 기준선. 전용 사항 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 정합성 | 쉼표 포함 기존 금액 데이터의 숫자 변환 | 변환 실패 0건 | 데이터 이관 검증 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | list/view/insert/update/delete/deleteAll | 일치 |
| 메뉴별 | CPW 메뉴관리자 쓰기 / CPS 조회만(또는 비공개) | 권한 매트릭스 |
| 데이터 | 금액 문자열→숫자 이관 | 실패 0 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 소송비용 목록·상세·등록·수정·삭제를 `/api/lawsuits/{lwstId}/costs`로 구현하고 두 메뉴가 같은 API를 쓴다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | lwstId는 경로 파라미터로만 받는다 (세션 마스터 VO 의존 제거) | 부록 D.4 | TC-WEB-002 | |
| REQ-DAT-001 | CplwLwstCostMapper.xml SQL 6개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 1·2·3심 착수금·성공보수금을 숫자로 검증·저장(또는 기존 문자열 유지 시 서버에서 숫자 형식 검증)한다 | 6.2, 8.2 | TC-DAT-002 | |
| REQ-DAT-003 | COST_SN 채번 동시성을 보장하고 행 단위 의미(심급별/이력)를 확정한다 | 6.2, 6.4 | TC-DAT-003 | |
| REQ-DAT-004 | 행 삭제 시 첨부를 함께 삭제한다 | 7.5 | TC-DAT-004 | |
| REQ-SEC-001 | 비용 쓰기는 CPW_040101 메뉴관리자만, 조회는 정책(현업 공개 여부)에 따라 허용한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 미등록 상속 URL(ajaxDelete/ajaxListAll 등)을 두지 않고 모든 API를 권한 등록한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 입력 검증(1심 착수금·성공보수금 필수, 길이 30)을 서버 Bean Validation으로 수행한다 | CplwLwstCost.xml:L9-56 | TC-SEC-003 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 마스터 의존**: 등록 lwstId·버튼 조건이 마스터 세션 VO(cplwLwstVO)에 묶임. 마스터 Controller 변경 시 두 메뉴의 비용 탭이 깨짐. 마스터 삭제가 deleteAll 직접 호출 | 상 | 중 | 마스터와 동시 전환 | |
| RSK-002 | **공유로 인한 변경 영향 — 권한**: 현업 메뉴에서 비용 탭을 숨기기로 결정하면 같은 상세 화면(공통 JSP/React 컴포넌트)에서 메뉴별 탭 노출 분기가 필요. 한쪽만 고치면 다른 메뉴 화면이 바뀜 | 중 | 중 | 상세 API의 탭별 권한 플래그 | |
| RSK-003 | 금액 문자열 데이터 이관 실패 | 중 | 중 | 사전 데이터 프로파일링 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 금액 저장 형식 (CplwLwst 미결 4와 함께) | 6.2 | 업무 담당 | | 미결 | |
| 2 | 현업 메뉴에 소송비용 탭 공개 여부 | 8.1 | 법무 업무 담당 | | 미결 | |
| 3 | 비용 행(COST_SN) 다건 허용 의미 | 6.2 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑

| AS-IS | TO-BE |
|---|---|
| listAll.do / ajaxListAll.do | GET /api/lawsuits/{lwstId}/costs |
| view.do / modify.do | GET /api/lawsuits/{lwstId}/costs/{costSn} |
| insert.do / update.do / ajaxDelete.do | POST / PUT / DELETE |
| 쉼표 문자열 금액 | 숫자 필드 |

## 부록 B. 소스 분석 체크리스트

- [x] eGov 상속: GenericController/GenericServiceImpl, @Mapper, EgovMap
- [x] `${}` 0건 / Oracle: NVL, SUBSTR, SYSDATE
- [x] SQL 없는 상속 Mapper id: save, duplchk, updateSttus
- [x] 화면 제어만: 추가·수정·삭제 버튼, 삭제는 미등록 ajaxDelete
- [x] DISALLOWED_FIELDS 빈 배열
- [x] 배치·외부 연계·결재: 없음

## 부록 C. 전환 작업 단계

CplwLwst_pgm_request.md 부록 C와 함께 진행. 고유: 금액 데이터 형식 이관.
