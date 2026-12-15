# CplwLwstStrwt 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.51. 소송 상세 화면의 **승소율(당사분담금액)** 탭(TB_CPLW_LWST_STRWT: 심급별 소가·승소가·패소가·승소율, 첨부)을 담당하는 Controller(`/cplw/lwststrwt/*`)입니다. 이름의 STRWT는 "전략"이 아니라 **소가(訴價)** 입니다. 소송 마스터(CplwLwst) 상세 화면에 include되어 마스터와 같은 두 메뉴에서 쓰입니다. 하위 탭 5개는 복제 구조이며 **공통 구조는 CplwLwst_pgm_request.md 부록 D 참조**. 이 탭만 마스터 테이블을 읽는 SQL(calcStrwt)이 하나 더 있습니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_040101 | 법무지원 > 소송관리 > 소송 관리현황 | 관리부서 CPW (COM_005_002) | include(상세 탭) + 팝업 | `/cplw/lwststrwt/listAll.do`(c:import, plwstId), view.do, **regist.do(calcStrwt 호출)**, modify.do, insert.do, update.do, ajaxDelete.do, ajaxListAll.do | CplwLwstView.jsp:L115-122, L146-168 / CplwLwstStrwtList.jsp:L9, L36 / CplwLwstStrwtView.jsp:L50-53, L67, L73 / CplwLwstStrwtRegist.jsp:L71 |
| CPS_040101 | 법무지원(현업) > 소송관리 > 소송 현황 | 현업 CPS (COM_005_003) | include + 팝업(조회) | listAll.do, view.do (+ ajaxListAll.do) | 동일 (버튼 숨김) |

출처(메뉴·자원): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L85, L222, L1171-1177(자원 CPW_040101_51 list, _53 view, _54 regist, _55 modify, _56 insert, _57 update, _58 delete — 자원명 "승소율"), L2548-2554(CPW), L2567-2568(CPS: _51, _53만).

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 항목 | CPW_040101 (관리부서) | CPS_040101 (현업) | 근거 |
|---|---|---|---|
| 탭 목록 조회 범위 | 해당 소송의 승소율 행 전부 | 동일 (부서·사용자 조건 없음) | CplwLwstStrwtMapper.xml:L24-30 |
| 행 추가·수정·삭제 버튼 | 세션 menuMngrAt='Y'일 때만 | 항상 숨김 | CplwLwstStrwtList.jsp:L6-11, CplwLwstStrwtView.jsp:L50-54, CplwLwstStrwtRegist.jsp:L55 |
| URL 권한 | 7개 전부 (regist.do = 기본 소가 계산 포함) | list/view만 | INSERT_CPSOL_MENU.sql:L2548-2554, L2567-2568 |
| 삭제 URL | 미등록 ajaxDelete.do | 직접 호출 시 삭제 가능한 것으로 보임(확인 필요) | CplwLwstStrwtView.jsp:L71-80 |
| 화면 파라미터 | plwstId / lwstId, strwtSn / regist: lwstId(→calcStrwt) / 저장: lwstId(세션 cplwLwstVO), strwtSn, instCdId(CPW_053), strwtAllAmt, strwtTrueAmt, strwtFalseAmt, strwtTrueRate(화면 계산값), unityId | 동일 | CplwLwstView.jsp:L146-149, CplwLwstStrwtRegist.jsp:L9-51 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

표기 규칙은 CplwLwst_pgm_request.md 0장과 같습니다. 출처 약어:

| 약어(파일명) | 전체 경로 |
|---|---|
| CplwLwstStrwtController.java 외 Java | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwststrwt/ |
| CplwLwstStrwtMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lwststrwt/CplwLwstStrwtMapper.xml |
| CplwLwstStrwt.xml (validator) | blueit/cpms/src/main/resources/validator/cplw/lwststrwt/CplwLwstStrwt.xml |
| CplwLwstStrwt{List,View,Regist}.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwststrwt/ |
| CplwLwstView.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwst/CplwLwstView.jsp |
| INSERT_CPSOL_MENU.sql / CREATE_TB_CPSOL.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/, 10.CREATE_ORACLE/ |
| GenericController.java / GenericServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CplwLwstStrwtController (사용 메뉴 2개) / 승소율(당사분담금액) 탭 |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열 / Spring 3.2 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 3개를 소송 상세 React 화면의 탭·모달로 전환. 승소율 계산 JS(fn_calcStrwt) 이관 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CplwLwstStrwtController(118줄), Service(11, calcStrwt), ServiceImpl(22, calcStrwt), Mapper(16), VO(84), CplwLwstStrwtMapper.xml(93줄, SQL 7개), validator(45줄), JSP 3개(258줄) |
| 제외 범위 | 소송 마스터(TB_CPLW_LWST는 calcStrwt가 읽기만 함), 공통 파일 |
| 전환 원칙 | `/api/lawsuits/{lwstId}/claim-amounts` 하위 리소스로 통합, 승소율은 서버 계산 |
| 전제 조건 | TB_CPLW_LWST_STRWT 스키마 변경 없음 |
| 제약 사항 | 자사명 하드코딩 제거 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 당사분담금액(STRWT) | TB_CPLW_LWST_STRWT (테이블 주석 '당사분담금액'). PK (LWST_ID, STRWT_SN NUMBER(10)) (CREATE_TB_CPSOL.sql:L3191-3221) |
| 소가 / 승소가 / 패소가 / 승소율 | STRWT_ALL_AMT / STRWT_TRUE_AMT / STRWT_FALSE_AMT / STRWT_TRUE_RATE — 모두 VARCHAR2(30) 문자열 |
| 심급(INST_CD_ID) | CPW_053 코드 |

## 2. AS-IS 시스템 현황

공통 기준선과 CplwLwst 2장을 따릅니다.

| 항목 | 내용 | 출처 |
|---|---|---|
| 세션 사용 | `@SessionAttributes(types=CplwLwstStrwtVO.class)` + 마스터 세션 속성 참조 (부록 D.4) | CplwLwstStrwtController.java:L26 |
| 소스 규모 | Java 5개 251줄 / 오버라이드 4개(listAll, view, regist(+calcStrwt), modify) / XML SQL 7개 / JSP 3개 | |
| 모듈 | com.tyli.cpms.cplw.lwststrwt. CplwLwstServiceImpl이 Mapper 주입·deleteAll 호출. **마스터 테이블 컬럼(ACUSR_NM, PRSNER_NM, ACUSR_STRWT, PRSNER_STRWT)에 의존** | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwst/CplwLwstServiceImpl.java:L14, L28-29, L50, CplwLwstStrwtMapper.xml:L40-49 |

## 3. 의존성·라이브러리 분석

공통 구조와 같음 (CplwLwst 3장). 엑셀 없음. 비공개 라이브러리 해당 없음.

## 4. 설정 분석

CplwLwst 4장과 같음. 고유: validator form `cplwLwstStrwtVO` (CplwLwstStrwt.xml:L8-44), 메시지 cpw.lw.lwstStrwt.* (blueit/cpms/src/main/resources/message/message-common.properties:L2037-2047, thrInstAmt "3심인용금액"은 화면 미사용).

## 5. eGov 프레임워크 의존 코드 분석

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController | 상속 | CplwLwstStrwtController.java:L27 | 상속 URL + 오버라이드 4개 | 제거 (부록 D.2) | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CplwLwstStrwtServiceImpl.java:L12 | 기본 CRUD + calcStrwt 위임 | 일반 @Service | 하 |
| @Mapper / EgovMap | 어노테이션·반환 | CplwLwstStrwtMapper.java, CplwLwstStrwtMapper.xml:L24 | list | DTO | 하 |
| BaseException | throws | CplwLwstStrwtService.java:L10, ServiceImpl.java:L18 | calcStrwt | 업무 예외 | 하 |

공통컴포넌트: 첨부파일(부록 D.5), 결재 연동 없음.

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 dataSource 1개.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cplw/lwststrwt/CplwLwstStrwtMapper.xml | MyBatis | CplwLwstStrwtMapper | 7 (+sql 조각 1) | NVL, SUBSTR/TO_NUMBER, CASE, REPLACE, SYSDATE | 이관, calcStrwt 재설계 | 중 | L1-93 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| lwstStrwtColumns | sql 조각 | TB_CPLW_LWST_STRWT A, TB_COSY_CODE C | list, view | - | - | 없음 | 심급 코드명 조인 | L4-22 |
| list | select (EgovMap) | 위 | listAll.do(두 메뉴), ajaxListAll.do(미등록) | lwstId | - | 없음 | ORDER BY RGS_DT DESC | L24-30 |
| view | select (VO) | 위 | view.do, modify.do | lwstId, strwtSn | - | 없음 | | L32-38 |
| **calcStrwt** | select (String) | **TB_CPLW_LWST (마스터)** | regist.do (CPW, 추가 팝업 열 때) | lwstId (요청 파라미터) | CASE, REPLACE | 없음 | 원고명(공백 제거)이 자사명 리터럴 '동양생명'이면 원고 소가, 피고명이 같으면 피고 소가, 아니면 '0'을 기본 소가로 반환. **회사명 하드코딩**, 계열사·표기 변형(예: 법인 형태 표기)은 매칭 실패 | L40-49 |
| insert | insert (+selectKey) | TB_CPLW_LWST_STRWT | insert.do (CPW) | lwstId(세션 마스터 값), instCdId, 금액 3개, strwtTrueRate, unityId, suserId | NVL(MAX(TO_NUMBER(SUBSTR(STRWT_SN,0))))+1, SYSDATE | 없음 | 승소율·패소가는 **화면 JS 계산값을 그대로 저장**(서버 재계산 없음) | L51-66 |
| update | update | 동일 | update.do (CPW) | 위 + strwtSn | SYSDATE | 없음 | PK 컬럼 SET. UPD_USER_ID=#{suserId} | L68-82 |
| delete | delete | 동일 | ajaxDelete.do (미등록) | lwstId, strwtSn(세션 VO) | - | 없음 | | L84-88 |
| deleteAll | delete | 동일 | CplwLwstServiceImpl.delete | lwstId | - | 없음 | | L90-93 |

- `${}` 0건. XML에 없는 상속 id: save, duplchk, updateSttus.

### 6.3 트랜잭션

공통(GenericServiceImpl @Transactional). calcStrwt는 단건 조회. 마스터 삭제 시 deleteAll 포함.

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| STRWT_SN | selectKey MAX+1 (lwstId별) | TB_CPLW_LWST_STRWT | 동시성 보장 채번 |
| 승소율 계산 | 클라이언트 JS: 승소가 입력 시 패소가=소가-승소가, 승소율=승소가/소가×100(소수 2자리 절사), 패소가 입력 시 반대. 음수 허용, 소가 0이면 0 | - | 서버 도메인 로직으로 이관(입력은 소가·승소가만, 나머지 계산) |

출처: CplwLwstStrwtRegist.jsp:L78-123 (fn_setAllStrwt, fn_calcStrwt).

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cplw/lwststrwt/*")` (CplwLwstStrwtController.java:L25). 공통 구조는 CplwLwst 부록 D.2와 같고, diff상 고유 차이는 regist의 calcStrwt 한 줄(L83)입니다.

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| **오버라이드** listAll | /cplw/lwststrwt/listAll.do | GET(c:import) | String(JSP 조각) | CplwLwstStrwtList, 모델 list | CplwLwstView.jsp:L118-120 (두 메뉴) | GET /api/lawsuits/{lwstId}/claim-amounts | 변경 | CplwLwstStrwtController.java:L33-58 |
| 상속 ajaxListAll | ajaxListAll.do | POST(goAjax, 파라미터 없음) | jsonView | {list} | CplwLwstStrwtList.jsp:L36 | 위와 동일 | 변경 | GenericController.java:L494-505 |
| **오버라이드** view | view.do | POST(goPopupPost) | String(뷰) | tilespopup CplwLwstStrwtView (POPUP_TITLE 승소율) | CplwLwstStrwtList.jsp:L23 → CplwLwstView.jsp:L151-160 | GET /api/lawsuits/{lwstId}/claim-amounts/{strwtSn} | 변경 | CplwLwstStrwtController.java:L60-77 |
| **오버라이드** regist (+calcStrwt) | regist.do | POST(goPopupPost, lwstId) | String(뷰) | tilespopup CplwLwstStrwtRegist, 모델 `strwtAllAmt`(마스터 원고·피고 소가 중 자사 쪽) → 신규 입력 시 소가 기본값 | CplwLwstStrwtList.jsp:L9, CplwLwstStrwtView.jsp:L51 (calBtn) | GET /api/lawsuits/{lwstId}/claim-amounts/default (또는 상세 응답에 포함) | 변경 | CplwLwstStrwtController.java:L79-90, CplwLwstStrwtRegist.jsp:L26-29 |
| **오버라이드** modify | modify.do | POST | String(뷰) | tilespopup CplwLwstStrwtRegist (view 결과, calcStrwt 미호출) | CplwLwstStrwtView.jsp:L52 | GET 상세 재사용 | 제거 | CplwLwstStrwtController.java:L92-109 |
| 상속 insert / update | insert.do, update.do | POST(multipart) | RedirectView → view.do | 검증 → comFile("S") → DML | CplwLwstStrwtRegist.jsp:L65-76 | POST / PUT | 변경 | GenericController.java:L308-367 |
| 상속 ajaxDelete | ajaxDelete.do | POST(goAjax, 파라미터 없음) | jsonView | 세션 VO 기준 삭제, 첨부 미삭제 | CplwLwstStrwtView.jsp:L71-80 | DELETE | 변경 | GenericController.java:L669-687 |

(B) 추가 매핑 없음. (C) 상속 URL 문제는 CplwLwst 부록 D.7.

### 7.2 API 설계 원칙

CplwLwst 7.2와 같음. 고유: 금액은 숫자, 승소율은 서버 계산(소수 2자리 규칙 유지), 자사 판별은 설정값 또는 마스터에 "당사 원고/피고 구분" 필드로 대체(미결 1).

### 7.3 Interceptor·Filter·ArgumentResolver

공통. DISALLOWED_FIELDS 빈 배열 (CplwLwstStrwtController.java:L111-116) → strwtTrueRate 등 계산 필드도 임의 값으로 저장 가능.

### 7.4 예외 처리

공통. calcStrwt 결과가 없으면(lwstId 오류) null → 소가 빈 값. 저장 실패 시 regist.do 재이동 (CplwLwstStrwtView.jsp:L66-68).

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | CplwLwstStrwtRegist.jsp:L47 `/file/fileUpload.do` | 확장자 제한 없음 | 공통 파일 API |
| 첨부 목록 | CplwLwstStrwtView.jsp:L42 | - | |
| 첨부 삭제 | 행·마스터 삭제 시 미삭제 (부록 D.5) | - | 함께 삭제 |
| 엑셀 | 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

팝업 + `eval("opener.fn_ajaxStrwtList()")` (CplwLwstStrwtView.jsp:L62-65, L74-77) → React 모달. 세션 VO 제거.

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 자원 | CPW_040101_51, _53~_58 | 사용 API만 | INSERT_CPSOL_MENU.sql:L1171-1177 |
| 메뉴별 | CPW_040101 전부 / CPS_040101 _51, _53 | REQ-SEC-001 | L2548-2554, L2567-2568 |
| 미등록 URL | listAll.do, ajaxListAll.do, **ajaxDelete.do** 외 상속 ajax | 전부 권한 등록 또는 제거 | DATABASE grep 0건 |
| 민감 정보 접근 통제 | 승소율·분담금액 조회에 부서·사용자 검사 없음 | 마스터 조회 범위 정책 동일 적용 | CplwLwstStrwtMapper.xml:L24-38 |
| 쓰기 서버 검증 | 버튼 숨김만. 계산값 검증 없음 | 마스터 쓰기 권한자만, 서버 계산 | CplwLwstStrwtView.jsp:L50-54 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] 접근 통제: 조회 범위 무제한, ajax URL 미등록
- [ ] 권한 우회: 현업의 ajaxDelete 직접 호출 (부록 D.7)
- [ ] 세션 의존 오기록 (부록 D.4)
- [ ] 데이터 무결성: 승소율·패소가 클라이언트 계산값 신뢰

## 9. 배치·스케줄러

해당 없음 (lwststrwt 패키지 org.quartz/@Scheduled 0건).

## 10. 외부 연계

해당 없음 (결재 무동작, 외부 호출 0건).

## 11. 로깅·예외·모니터링

공통 시스템 로그(CustomInterceptor).

## 12. 빌드·배포·운영 환경

공통 기준선. 자사명은 환경 설정(application.yml) 후보.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 정합성 | 승소율 계산 결과가 AS-IS JS 규칙(소수 2자리 절사)과 같음 | 100% | 계산 비교 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | list/view/calcStrwt(원고 자사/피고 자사/해당 없음)/insert/update/delete/deleteAll | 일치 |
| 계산 | 승소가·패소가 입력 방향별, 소가 0, 음수 | AS-IS JS와 동일 |
| 메뉴별 | CPW 메뉴관리자 쓰기 / CPS 조회만 | 권한 매트릭스 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 승소율 목록·상세·등록·수정·삭제를 `/api/lawsuits/{lwstId}/claim-amounts`로 구현하고 두 메뉴가 같은 API를 쓴다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 신규 등록 시 기본 소가(calcStrwt)를 제공하는 API를 둔다 | 7.1 regist | TC-WEB-002 | |
| REQ-WEB-003 | lwstId는 경로 파라미터로만 받는다 (세션 마스터 VO 의존 제거) | 부록 D.4 | TC-WEB-003 | |
| REQ-DAT-001 | CplwLwstStrwtMapper.xml SQL 7개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | calcStrwt의 자사명 하드코딩을 설정값 또는 마스터의 당사 구분 필드로 대체한다 | 6.2 calcStrwt | TC-DAT-002 | |
| REQ-DAT-003 | 패소가·승소율을 서버에서 계산해 저장한다 (AS-IS는 클라이언트 값 저장) | 6.4 | TC-DAT-003 | |
| REQ-DAT-004 | 금액·비율을 숫자로 검증·저장(또는 문자열 유지 시 형식 검증)한다 | 1.4 | TC-DAT-004 | |
| REQ-DAT-005 | STRWT_SN 채번 동시성 보장, 행 삭제 시 첨부 함께 삭제 | 6.4, 7.5 | TC-DAT-005 | |
| REQ-SEC-001 | 승소율 쓰기는 CPW_040101 메뉴관리자만, 조회는 조회 범위 정책 통과자만 허용한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 미등록 상속 URL을 두지 않고 모든 API를 권한 등록한다 | 8.1 | TC-SEC-002 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 마스터 컬럼 의존**: calcStrwt가 TB_CPLW_LWST의 원고·피고명·소가를 직접 읽음. 마스터 쪽에서 이름 정규화 규칙(등록 시 공백 제거, 수정 시 미제거)이나 소가 저장 형식(쉼표 문자열→숫자)을 바꾸면 이 탭의 기본 소가가 달라짐. 마스터 삭제가 deleteAll 직접 호출 | 상 | 중 | 마스터와 동시 전환, calcStrwt를 마스터 Service 메서드로 이동 | |
| RSK-002 | **공유로 인한 변경 영향 — 세션·권한**: 등록 lwstId·버튼이 마스터 세션 VO에 묶임(부록 D.4). 현업 메뉴에 regist.do 권한이 없으므로 기본 소가 API를 공통 조회 API로 묶으면 현업에도 노출 | 중 | 중 | 메뉴별 권한 분리 | |
| RSK-003 | 자사명 변경·표기 변형 시 기본 소가 0 | 중 | 중 | REQ-DAT-002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 자사 판별 방식 (설정값 / 마스터 당사 구분 필드 신설) | 6.2 | 업무 담당 | | 미결 | |
| 2 | 승소율 서버 계산 규칙(절사·반올림, 음수 허용) | 6.4 | 업무 담당 | | 미결 | |
| 3 | 현업 메뉴 조회 범위 (CplwLwst 미결 2) | 8.1 | 법무 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑

| AS-IS | TO-BE |
|---|---|
| listAll.do / ajaxListAll.do | GET /api/lawsuits/{lwstId}/claim-amounts |
| regist.do 의 calcStrwt | GET /api/lawsuits/{lwstId}/claim-amounts/default |
| view.do / modify.do | GET /api/lawsuits/{lwstId}/claim-amounts/{strwtSn} |
| insert.do / update.do / ajaxDelete.do | POST / PUT / DELETE |
| JS fn_calcStrwt | 서버 도메인 계산 |

## 부록 B. 소스 분석 체크리스트

- [x] eGov 상속: GenericController/GenericServiceImpl, @Mapper, EgovMap
- [x] `${}` 0건 / Oracle: NVL, SUBSTR, CASE, REPLACE, SYSDATE
- [x] SQL 없는 상속 Mapper id: save, duplchk, updateSttus
- [x] 화면 제어만: 추가·수정·삭제 버튼, 승소율 계산
- [x] DISALLOWED_FIELDS 빈 배열
- [x] 배치·외부 연계·결재: 없음

## 부록 C. 전환 작업 단계

CplwLwst_pgm_request.md 부록 C와 함께 진행. 고유: 자사 판별 방식 결정, 승소율 서버 계산 이관.
