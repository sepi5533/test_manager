# CplwLwstIncdnt 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.50. 소송 상세 화면의 **사건일반내역** 탭(TB_CPLW_LWST_INCDNT: 사건일자·사건분류·진행사항·관련판례·비고·첨부)을 담당하는 Controller(`/cplw/lwstincdnt/*`)입니다. 소송 마스터(CplwLwst) 상세 화면에 include되어 마스터와 같은 두 메뉴에서 쓰입니다. 하위 탭 5개는 복제 구조이며 **공통 구조는 CplwLwst_pgm_request.md 부록 D 참조**. 이 문서는 사건일반내역 고유 사항만 상세히 적습니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_040101 | 법무지원 > 소송관리 > 소송 관리현황 | 관리부서 CPW (COM_005_002) | include(상세 탭) + 팝업 | `/cplw/lwstincdnt/listAll.do`(c:import, plwstId), view.do, regist.do, modify.do, insert.do, update.do, ajaxDelete.do, ajaxListAll.do | CplwLwstView.jsp:L123-130, L146-168 / CplwLwstIncdntList.jsp:L9, L44 / CplwLwstIncdntView.jsp:L49-52, L66, L72 / CplwLwstIncdntRegist.jsp:L69 |
| CPS_040101 | 법무지원(현업) > 소송관리 > 소송 현황 | 현업 CPS (COM_005_003) | include + 팝업(조회) | listAll.do, view.do (+ ajaxListAll.do) | 동일 (버튼 숨김) |

출처(메뉴·자원): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L85, L222, L1164-1170(자원 CPW_040101_41 list, _43 view, _44 regist, _45 modify, _46 insert, _47 update, _48 delete — 자원명 "사건내역"), L2541-2547(CPW), L2565-2566(CPS: _41, _43만).

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 항목 | CPW_040101 (관리부서) | CPS_040101 (현업) | 근거 |
|---|---|---|---|
| 탭 목록 조회 범위 | 해당 소송의 사건내역 전부 | 동일 (부서·사용자 조건 없음) | CplwLwstIncdntMapper.xml:L24-30 |
| 행 추가·수정·삭제 버튼 | 세션 menuMngrAt='Y'일 때만 | 항상 숨김 | CplwLwstIncdntList.jsp:L6-11, CplwLwstIncdntView.jsp:L49-53, CplwLwstIncdntRegist.jsp:L50 |
| URL 권한 | 7개 전부 | list/view만 | INSERT_CPSOL_MENU.sql:L2541-2547, L2565-2566 |
| 삭제 URL | 미등록 ajaxDelete.do | 직접 호출 시 삭제 가능한 것으로 보임(확인 필요) | CplwLwstIncdntView.jsp:L70-79 |
| 화면 파라미터 | plwstId / lwstId, incdntSn / 저장: lwstId(세션 cplwLwstVO), incdntSn, incdntDe, incdntClCdId(코드 CPW_053), progrsMatter, relatePrcdnt, incdntRm, unityId | 동일 | CplwLwstIncdntRegist.jsp:L9-42 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

표기 규칙은 CplwLwst_pgm_request.md 0장과 같습니다. 출처 약어:

| 약어(파일명) | 전체 경로 |
|---|---|
| CplwLwstIncdntController.java 외 Java | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwstincdnt/ |
| CplwLwstIncdntMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lwstincdnt/CplwLwstIncdntMapper.xml |
| CplwLwstIncdnt.xml (validator) | blueit/cpms/src/main/resources/validator/cplw/lwstincdnt/CplwLwstIncdnt.xml |
| CplwLwstIncdnt{List,View,Regist}.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwstincdnt/ |
| CplwLwstView.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwst/CplwLwstView.jsp |
| INSERT_CPSOL_MENU.sql / CREATE_TB_CPSOL.sql / INSERT_CPSOL_CODE.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/, 10.CREATE_ORACLE/ |
| GenericController.java / GenericServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CplwLwstIncdntController (사용 메뉴 2개) / 사건일반내역 탭 |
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
| 포함 범위 | CplwLwstIncdntController(115줄), Service(8), ServiceImpl(16, protected 생성자), Mapper(13), VO(85), CplwLwstIncdntMapper.xml(82줄, SQL 6개), validator(49줄), JSP 3개(214줄) |
| 제외 범위 | 소송 마스터, 공통 파일 — 의존 관계만 |
| 전환 원칙 | `/api/lawsuits/{lwstId}/events` 하위 리소스로 통합 |
| 전제 조건 | TB_CPLW_LWST_INCDNT 스키마 변경 없음 |
| 제약 사항 | 진행사항은 소송 민감 정보 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 사건일반내역(INCDNT) | TB_CPLW_LWST_INCDNT. PK (LWST_ID, INCDNT_SN NUMBER(10)) (CREATE_TB_CPSOL.sql:L3157-3174) |
| 사건분류(INCDNT_CL_CD_ID) | VARCHAR2(30) 코드. 화면은 코드그룹 **CPW_053(심급)** 을 씀 |
| 진행사항 / 관련판례 | PROGRS_MATTER / RELATE_PRCDNT (VARCHAR2(4000)). DDL 주석은 "관련판계"(오기) (CREATE_TB_CPSOL.sql:L3181) |

## 2. AS-IS 시스템 현황

공통 기준선과 CplwLwst 2장을 따릅니다.

| 항목 | 내용 | 출처 |
|---|---|---|
| 세션 사용 | `@SessionAttributes(types=CplwLwstIncdntVO.class)` + 마스터 세션 속성 참조 (부록 D.4) | CplwLwstIncdntController.java:L25 |
| 소스 규모 | Java 5개 237줄 / 오버라이드 4개 / XML SQL 6개 / JSP 3개 | |
| 모듈 | com.tyli.cpms.cplw.lwstincdnt. CplwLwstServiceImpl이 Mapper 주입·deleteAll 호출 | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwst/CplwLwstServiceImpl.java:L13, L31-32, L51 |

## 3. 의존성·라이브러리 분석

공통 구조와 같음 (CplwLwst 3장). 엑셀 없음. 비공개 라이브러리 해당 없음.

## 4. 설정 분석

CplwLwst 4장과 같음. 고유: validator form `cplwLwstIncdntVO` (CplwLwstIncdnt.xml:L8-48), 메시지 cpw.lw.lwstIncdnt.* (blueit/cpms/src/main/resources/message/message-common.properties:L2049-2059, incdntIss "사건쟁점" 메시지는 화면 미사용).

## 5. eGov 프레임워크 의존 코드 분석

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController | 상속 | CplwLwstIncdntController.java:L26 | 상속 URL + 오버라이드 4개 | 제거 (부록 D.2) | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CplwLwstIncdntServiceImpl.java:L10-14 | 기본 CRUD | 일반 @Service | 하 |
| @Mapper / EgovMap | 어노테이션·반환 | CplwLwstIncdntMapper.java, CplwLwstIncdntMapper.xml:L24 | list | DTO | 하 |
| BaseException / EgovBizException | throws/catch | Controller 전반 | 예외 삼킴 | 업무 예외 | 하 |

공통컴포넌트: 첨부파일(부록 D.5), 결재 연동 없음.

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 dataSource 1개.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cplw/lwstincdnt/CplwLwstIncdntMapper.xml | MyBatis | CplwLwstIncdntMapper | 6 (+sql 조각 1) | TO_CHAR(TO_DATE()), NVL, SUBSTR/TO_NUMBER, REPLACE, SYSDATE | 이관 | 하 | L1-82 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| lwstIncdntColumns | sql 조각 | TB_CPLW_LWST_INCDNT A, TB_COSY_CODE C | list, view | - | TO_CHAR(TO_DATE(INCDNT_DE)) | 없음 | 사건분류 코드명 조인 | L4-22 |
| list | select (EgovMap) | 위 | listAll.do(두 메뉴), ajaxListAll.do(미등록) | lwstId | - | 없음 | ORDER BY RGS_DT DESC (사건일자 순 아님) | L24-30 |
| view | select (VO) | 위 | view.do, modify.do | lwstId, incdntSn | TO_CHAR/TO_DATE | 없음 | | L32-38 |
| insert | insert (+selectKey) | TB_CPLW_LWST_INCDNT | insert.do (CPW) | lwstId(세션 마스터 값), incdntDe, incdntClCdId, progrsMatter, relatePrcdnt, incdntRm, unityId, suserId | NVL(MAX(TO_NUMBER(SUBSTR(INCDNT_SN,0))))+1, REPLACE('-'), SYSDATE | 없음 | | L40-55 |
| update | update | 동일 | update.do (CPW) | 위 + **updUserId**, incdntSn | REPLACE, SYSDATE | 없음 | PK 컬럼 SET. **UPD_USER_ID = #{updUserId}** → 직전 수정자 유지(감사 결함) | L57-71 |
| delete | delete | 동일 | ajaxDelete.do (미등록) | lwstId, incdntSn(세션 VO) | - | 없음 | | L73-77 |
| deleteAll | delete | 동일 | CplwLwstServiceImpl.delete | lwstId | - | 없음 | | L79-82 |

- `${}` 0건. XML에 없는 상속 id: save, duplchk, updateSttus.

### 6.3 트랜잭션

공통(GenericServiceImpl @Transactional). 마스터 삭제 시 deleteAll 포함.

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| INCDNT_SN | selectKey MAX+1 (lwstId별) | TB_CPLW_LWST_INCDNT | 동시성 보장 채번 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cplw/lwstincdnt/*")` (CplwLwstIncdntController.java:L24). 공통 메서드 구조는 CplwLwst 부록 D.2와 같음(diff 결과 view의 빈 문장 `;` 하나만 다름, L67).

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| **오버라이드** listAll | /cplw/lwstincdnt/listAll.do | GET(c:import) | String(JSP 조각) | CplwLwstIncdntList, 모델 list | CplwLwstView.jsp:L126-128 (두 메뉴) | GET /api/lawsuits/{lwstId}/events | 변경 | CplwLwstIncdntController.java:L32-57 |
| 상속 ajaxListAll | ajaxListAll.do | POST(goAjax, 파라미터 없음) | jsonView | {list} | CplwLwstIncdntList.jsp:L44 | 위와 동일 | 변경 | GenericController.java:L494-505 |
| **오버라이드** view | view.do | POST(goPopupPost) | String(뷰) | tilespopup CplwLwstIncdntView (POPUP_TITLE 사건일반내역 정보) | CplwLwstIncdntList.jsp:L30 → CplwLwstView.jsp:L151-162 | GET /api/lawsuits/{lwstId}/events/{incdntSn} | 변경 | CplwLwstIncdntController.java:L59-76 |
| **오버라이드** regist / modify | regist.do, modify.do | POST | String(뷰) | tilespopup CplwLwstIncdntRegist | CplwLwstIncdntList.jsp:L9, CplwLwstIncdntView.jsp:L50-51 (calBtn) | (React 모달) | 제거 | CplwLwstIncdntController.java:L78-106 |
| 상속 insert / update | insert.do, update.do | POST(multipart) | RedirectView → view.do | 검증 → comFile("S") → DML | CplwLwstIncdntRegist.jsp:L64-71 | POST /events, PUT /events/{incdntSn} | 변경 | GenericController.java:L308-367 |
| 상속 ajaxDelete | ajaxDelete.do | POST(goAjax, 파라미터 없음) | jsonView | 세션 VO 기준 삭제, 첨부 미삭제 | CplwLwstIncdntView.jsp:L70-79 | DELETE /events/{incdntSn} | 변경 | GenericController.java:L669-687 |

(B) 추가 매핑 없음. (C) 상속 URL 문제는 CplwLwst 부록 D.7.

### 7.2 API 설계 원칙

CplwLwst 7.2와 같음. 고유: 사건분류 코드그룹 확정(미결 1), 목록 정렬 기준(사건일자) 결정.

### 7.3 Interceptor·Filter·ArgumentResolver

공통. DISALLOWED_FIELDS 빈 배열 (CplwLwstIncdntController.java:L108-113).

### 7.4 예외 처리

공통. 저장 실패 시 regist.do로 재이동 (CplwLwstIncdntView.jsp:L65-67).

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | CplwLwstIncdntRegist.jsp:L42 `/file/fileUpload.do` | 확장자 제한 없음 | 공통 파일 API |
| 첨부 목록 | CplwLwstIncdntView.jsp:L41 | - | |
| 첨부 삭제 | 행·마스터 삭제 시 미삭제 (부록 D.5) | - | 함께 삭제 |
| 엑셀 | 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

팝업 + `eval("opener.fn_ajaxIncdntList()")` (CplwLwstIncdntView.jsp:L61-64, L73-76) → React 모달. 세션 VO 제거.

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 자원 | CPW_040101_41, _43~_48 | 사용 API만 | INSERT_CPSOL_MENU.sql:L1164-1170 |
| 메뉴별 | CPW_040101 전부 / CPS_040101 _41, _43 | REQ-SEC-001 | L2541-2547, L2565-2566 |
| 미등록 URL | listAll.do, ajaxListAll.do, **ajaxDelete.do** 외 상속 ajax | 전부 권한 등록 또는 제거 | DATABASE grep 0건 |
| 민감 정보 접근 통제 | 진행사항 조회에 부서·사용자 검사 없음 | 마스터 조회 범위 정책을 동일 적용 | CplwLwstIncdntMapper.xml:L24-38 |
| 쓰기 서버 검증 | 버튼 숨김만 | 마스터 쓰기 권한자만 | CplwLwstIncdntView.jsp:L49-53 |
| 감사 | UPD_USER_ID = #{updUserId} | 현재 사용자 | CplwLwstIncdntMapper.xml:L68 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] 접근 통제: 조회 범위 무제한, ajax URL 미등록
- [ ] 권한 우회: 현업의 ajaxDelete 직접 호출 (부록 D.7)
- [ ] 세션 의존 오기록 (부록 D.4)
- [ ] 입력 검증 불일치: incdntClCdId(코드, VARCHAR2(30))에 maxByte 4000 검증 (CplwLwstIncdnt.xml:L16-23) → 31byte 이상 값이 검증을 통과해 DB 오류

## 9. 배치·스케줄러

해당 없음 (lwstincdnt 패키지 org.quartz/@Scheduled 0건).

## 10. 외부 연계

해당 없음 (결재 무동작, 외부 호출 0건).

## 11. 로깅·예외·모니터링

공통 시스템 로그(CustomInterceptor).

## 12. 빌드·배포·운영 환경

공통 기준선. 전용 사항 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 정합성 | 4000byte 진행사항·관련판례 한글 입력 저장 | 잘림·오류 없음 | 경계값 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | list/view/insert/update/delete/deleteAll | 일치 |
| 메뉴별 | CPW 메뉴관리자 쓰기 / CPS 조회만 | 권한 매트릭스 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 사건일반내역 목록·상세·등록·수정·삭제를 `/api/lawsuits/{lwstId}/events`로 구현하고 두 메뉴가 같은 API를 쓴다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | lwstId는 경로 파라미터로만 받는다 (세션 마스터 VO 의존 제거) | 부록 D.4 | TC-WEB-002 | |
| REQ-DAT-001 | CplwLwstIncdntMapper.xml SQL 6개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 사건분류 코드그룹을 확정한다 (AS-IS 화면은 CPW_053 심급을 사용, 라벨은 "사건분류") | 1.4, CplwLwstIncdntRegist.jsp:L25 | TC-DAT-002 | |
| REQ-DAT-003 | UPD_USER_ID에 현재 사용자를 기록한다 | 6.2 update | TC-DAT-003 | |
| REQ-DAT-004 | INCDNT_SN 채번 동시성 보장, 행 삭제 시 첨부 함께 삭제 | 6.4, 7.5 | TC-DAT-004 | |
| REQ-SEC-001 | 사건내역 쓰기는 CPW_040101 메뉴관리자만, 조회는 두 메뉴 권한자 중 조회 범위 정책 통과자만 허용한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 미등록 상속 URL을 두지 않고 모든 API를 권한 등록한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 입력 검증을 서버에서 수행하고 사건분류는 코드값 검증(길이 30, 코드 존재)으로 바꾼다 | 8.2 | TC-SEC-003 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 마스터 의존**: 등록 lwstId·버튼 조건이 마스터 세션 VO에 묶임. 마스터 삭제가 deleteAll 직접 호출. 마스터 변경 시 두 메뉴 사건내역 탭이 깨짐 | 상 | 중 | 마스터와 동시 전환 | |
| RSK-002 | **공유로 인한 변경 영향 — 코드그룹**: 사건분류가 심급 코드그룹(CPW_053)을 공유. 심급 코드를 마스터·판결문·승소율 탭 요구로 바꾸면 사건분류 선택지도 바뀜 | 중 | 중 | 사건분류 전용 코드그룹 여부 결정 | |
| RSK-003 | 진행사항 정보의 전사 노출 | 중 | 상 | REQ-SEC-001 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 사건분류에 심급 코드(CPW_053)를 쓰는 것이 의도인지 | 1.4 | 업무 담당 | | 미결 | |
| 2 | 현업 메뉴 조회 범위 (CplwLwst 미결 2) | 8.1 | 법무 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑

| AS-IS | TO-BE |
|---|---|
| listAll.do / ajaxListAll.do | GET /api/lawsuits/{lwstId}/events |
| view.do / modify.do | GET /api/lawsuits/{lwstId}/events/{incdntSn} |
| insert.do / update.do / ajaxDelete.do | POST / PUT / DELETE |

## 부록 B. 소스 분석 체크리스트

- [x] eGov 상속: GenericController/GenericServiceImpl, @Mapper, EgovMap
- [x] `${}` 0건 / Oracle: TO_CHAR/TO_DATE, NVL, SUBSTR, REPLACE, SYSDATE
- [x] SQL 없는 상속 Mapper id: save, duplchk, updateSttus
- [x] 화면 제어만: 추가·수정·삭제 버튼, 삭제는 미등록 ajaxDelete
- [x] DISALLOWED_FIELDS 빈 배열
- [x] 배치·외부 연계·결재: 없음

## 부록 C. 전환 작업 단계

CplwLwst_pgm_request.md 부록 C와 함께 진행. 고유: 사건분류 코드그룹 정리.
