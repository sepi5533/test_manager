# CplwLwstDscs 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.49. 소송 상세 화면의 **변론기일** 탭(TB_CPLW_LWST_DSCS: 변론일자·차회기일자·당사주장·상대방주장·재판부입장·비고·첨부)을 담당하는 Controller(`/cplw/lwstdscs/*`)입니다. 진입 메뉴가 따로 없고 소송 마스터(CplwLwst) 상세 화면에 include되어 마스터와 같은 두 메뉴에서 쓰입니다. 소송 하위 탭 5개는 코드가 복제된 구조이며 **공통 구조는 CplwLwst_pgm_request.md 부록 D 참조**. 이 문서는 변론기일 고유 사항만 상세히 적습니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_040101 | 법무지원 > 소송관리 > 소송 관리현황 | 관리부서 CPW (COM_005_002) | include(상세 탭) + 팝업 | `/cplw/lwstdscs/listAll.do`(c:import, plwstId), view.do(팝업), regist.do, modify.do, insert.do, update.do, ajaxDelete.do, ajaxListAll.do | CplwLwstView.jsp:L99-106, L146-168 / CplwLwstDscsList.jsp:L9, L33, L47 / CplwLwstDscsView.jsp:L50-52, L66, L72 / CplwLwstDscsRegist.jsp:L75 |
| CPS_040101 | 법무지원(현업) > 소송관리 > 소송 현황 | 현업 CPS (COM_005_003) | include(상세 탭) + 팝업(조회) | listAll.do, view.do (+ 팝업 갱신용 ajaxListAll.do) | 동일 (추가·수정·삭제 버튼은 calBtn=false로 숨김) |

출처(메뉴·자원): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L85, L222(메뉴), L1157-1163(자원 CPW_040101_31 list, _33 view, _34 regist, _35 modify, _36 insert, _37 update, _38 delete), L2534-2540(CPW_040101 매핑), L2563-2564(CPS_040101: _31, _33만).

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 항목 | CPW_040101 (관리부서) | CPS_040101 (현업) | 근거 |
|---|---|---|---|
| 탭 목록 조회 범위 | 상세로 연 소송의 변론기일 전부 | 동일 (부서·사용자 조건 없음) | CplwLwstDscsMapper.xml:L22-28 |
| 행 추가·수정·삭제 버튼 | 세션 menuMngrAt='Y'(ROLE_ADMIN·ROLE_MANAGE로 CPW_040101 진입)일 때만 | 항상 숨김 | CplwLwstDscsList.jsp:L7-11, CplwLwstDscsView.jsp:L49-53, CplwLwstDscsRegist.jsp:L52 (공통 판단은 CplwLwst 문서 메뉴 분기 표) |
| URL 권한 | list/view/regist/modify/insert/update/delete 등록 | list/view만 | INSERT_CPSOL_MENU.sql:L2534-2540, L2563-2564 |
| 삭제 URL | 화면은 **미등록 ajaxDelete.do** 사용 → 현업도 직접 호출 시 삭제 가능한 것으로 보임(확인 필요) | 동일 | CplwLwstDscsView.jsp:L70-79 |
| 화면 파라미터 | listAll: plwstId / 팝업 상세: lwstId, dscsSn / 추가: lwstId / 저장 폼: lwstId(세션 cplwLwstVO 값), dscsSn, dscsDe, nextDscsDe, istryAssr, partnAssr, jdgmtPos, dscsRm, unityId(파일) | 동일 | CplwLwstView.jsp:L102-104, L151-158, CplwLwstDscsRegist.jsp:L9-44 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

표기 규칙은 CplwLwst_pgm_request.md 0장과 같습니다. 출처 약어:

| 약어(파일명) | 전체 경로 |
|---|---|
| CplwLwstDscsController.java 외 Java (Mapper, Service, ServiceImpl, VO) | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwstdscs/ |
| CplwLwstDscsMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lwstdscs/CplwLwstDscsMapper.xml |
| CplwLwstDscs.xml (validator) | blueit/cpms/src/main/resources/validator/cplw/lwstdscs/CplwLwstDscs.xml |
| CplwLwstDscs{List,View,Regist}.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwstdscs/ |
| CplwLwstView.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwst/CplwLwstView.jsp |
| CplwLwstServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwst/CplwLwstServiceImpl.java |
| INSERT_CPSOL_MENU.sql / CREATE_TB_CPSOL.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/, 10.CREATE_ORACLE/ |
| GenericController.java / GenericServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CplwLwstDscsController (사용 메뉴 2개) / 소송 변론기일 탭 |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열 / Spring 3.2 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 3개(List 조각, View·Regist 팝업)를 소송 상세 React 화면의 탭·모달로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CplwLwstDscsController(110줄), Service(8), ServiceImpl(16), Mapper(13), VO(86), CplwLwstDscsMapper.xml(79줄, SQL 6개), validator(56줄), JSP 3개(225줄) |
| 제외 범위 | 소송 마스터(CplwLwst), 공통 파일(/file/*) — 의존 관계만 |
| 전환 원칙 | `/api/lawsuits/{lwstId}/hearings` 하위 리소스로 통합 (CplwLwst 문서 REQ-WEB-008) |
| 전제 조건 | TB_CPLW_LWST_DSCS 스키마 변경 없음 |
| 제약 사항 | 당사주장·상대방주장·재판부입장은 소송 전략 정보 → 서버 접근 통제 필수 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 변론기일(DSCS) | TB_CPLW_LWST_DSCS. PK (LWST_ID, DSCS_SN NUMBER(10)) |
| 당사주장 / 상대방주장 / 재판부입장 | ISTRY_ASSR / PARTN_ASSR / JDGMT_POS (각 VARCHAR2(4000)) |
| 변론일자 / 차회기일자 | DSCS_DE / NEXT_DSCS_DE (VARCHAR2(8) 'YYYYMMDD') |

## 2. AS-IS 시스템 현황

공통 기준선과 CplwLwst_pgm_request.md 2장을 따릅니다. 고유 사항만 적습니다.

| 항목 | 내용 | 출처 |
|---|---|---|
| 세션 사용 | `@SessionAttributes(types=CplwLwstDscsVO.class)` + 마스터 세션 속성 cplwLwstVO 참조 (부록 D.4) | CplwLwstDscsController.java:L25 |
| 소스 규모 | Java 5개 233줄 / Controller 오버라이드 4개(listAll, regist, view, modify) / XML SQL 6개(select 2, insert 1, update 1, delete 2) / JSP 3개 | |
| 모듈 | com.tyli.cpms.cplw.lwstdscs. Mapper를 CplwLwstServiceImpl이 주입해 deleteAll 호출 | CplwLwstServiceImpl.java:L12, L22-23, L48 |

## 3. 의존성·라이브러리 분석

공통 구조와 같음 (CplwLwst_pgm_request.md 3장: eGov RTE, mybatis-paginator, commons-validator). 이 프로그램은 엑셀·POI를 쓰지 않습니다. 비공개 라이브러리 해당 없음(import 전수 확인).

## 4. 설정 분석

CplwLwst_pgm_request.md 4장과 같음. 고유 설정: validator form `cplwLwstDscsVO` (CplwLwstDscs.xml:L8-55), 메시지 cpw.lw.lwstDscs.* (blueit/cpms/src/main/resources/message/message-common.properties:L2013-2023). context-idgen 사용 없음(DSCS_SN은 selectKey MAX+1).

## 5. eGov 프레임워크 의존 코드 분석

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController | 상속 | CplwLwstDscsController.java:L26 | 상속 URL + 오버라이드 4개 | 제거 (부록 D.2) | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CplwLwstDscsServiceImpl.java:L10 | insert/update 시 fileService·sanctnService 호출 | 일반 @Service | 하 |
| egovframework @Mapper / EgovMap | 어노테이션·반환 | CplwLwstDscsMapper.java, CplwLwstDscsMapper.xml:L22 | list 결과 | DTO | 하 |
| BaseException / EgovBizException | throws/catch | Controller 전반 | 예외 삼킴 | 업무 예외 | 하 |

공통컴포넌트: 첨부파일(FileService.comFile, 부록 D.5), 결재(sanctn) 연동 없음(`sanctnVriablNm` 미전송). 전환 방향은 CplwLwst 5.3(하위 리소스 통합).

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 dataSource 1개 (CplwLwst 6.1).

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cplw/lwstdscs/CplwLwstDscsMapper.xml | MyBatis | CplwLwstDscsMapper | 6 (+sql 조각 1) | TO_CHAR(TO_DATE()), NVL, SUBSTR/TO_NUMBER, SYSDATE, REPLACE | 이관, 채번 개선 | 하 | L1-79 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| lwstDscsColumns | sql 조각 | TB_CPLW_LWST_DSCS | list, view | - | TO_CHAR(TO_DATE(DSCS_DE/NEXT_DSCS_DE)) | 없음 | 코드 조인 없음 | L4-20 |
| list | select (EgovMap) | TB_CPLW_LWST_DSCS | listAll.do(c:import, 두 메뉴), ajaxListAll.do(팝업 갱신, 미등록) | lwstId | - | 없음 | ORDER BY RGS_DT DESC (변론일자 순 아님) | L22-28 |
| view | select (VO) | 동일 | view.do(두 메뉴), modify.do(CPW) | lwstId, dscsSn | TO_CHAR/TO_DATE | 없음 | | L30-36 |
| insert | insert (+selectKey) | 동일 | insert.do (CPW) | lwstId(세션 마스터 값), 입력 필드, unityId, suserId | NVL(MAX(TO_NUMBER(SUBSTR(DSCS_SN,0))))+1, REPLACE('-'), SYSDATE | 없음 | MAX+1 동시성 | L38-53 |
| update | update | 동일 | update.do (CPW) | 입력 필드, unityId, **updUserId**, lwstId, dscsSn | REPLACE, SYSDATE | 없음 | 5개 탭 중 유일하게 PK 컬럼 SET 없음. **UPD_USER_ID = #{updUserId}** → 화면에서 updUserId를 보내지 않으므로 view로 읽은 직전 수정자가 그대로 기록(감사 결함) | L55-68 |
| delete | delete | 동일 | ajaxDelete.do (팝업, 미등록), delete.do(등록, 화면 미사용) | lwstId, dscsSn (세션 VO) | - | 없음 | | L70-74 |
| deleteAll | delete | 동일 | CplwLwstServiceImpl.delete (마스터 삭제) | lwstId | - | 없음 | | L76-79 |

- XML에 없는 GenericMapper id: save, duplchk, updateSttus (부록 D.7).
- `${}` 0건.

### 6.3 트랜잭션

GenericServiceImpl 클래스 레벨 @Transactional + `*Impl.*` AOP. insert/update는 첨부 저장(comFile "S") + DML 한 트랜잭션. 마스터 삭제 시 deleteAll은 CplwLwstServiceImpl 트랜잭션에 포함 (CplwLwst 6.3).

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| DSCS_SN | selectKey `NVL(MAX(TO_NUMBER(SUBSTR(DSCS_SN,0))),0)+1 WHERE LWST_ID` (NUMBER 컬럼에 SUBSTR) | TB_CPLW_LWST_DSCS | 소송별 MAX+1을 행 잠금 하에 수행하거나 전역 시퀀스 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cplw/lwstdscs/*")` (CplwLwstDscsController.java:L24). 공통 메서드 구조는 CplwLwst 부록 D.2.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CplwLwstDscsController (**오버라이드** listAll) | /cplw/lwstdscs/listAll.do | GET(c:import include) | String(JSP 조각) | `/cplw/lwstdscs/CplwLwstDscsList`, 모델 **`dlist`**(다른 탭은 list) | CplwLwstView.jsp:L102-104 (두 메뉴) | GET /api/lawsuits/{lwstId}/hearings | 변경 | CplwLwstDscsController.java:L32-57 |
| 상속 ajaxListAll | /cplw/lwstdscs/ajaxListAll.do | POST(goAjax, 파라미터 없음) | jsonView | {list} — 세션 VO의 lwstId로 조회 | CplwLwstDscsList.jsp:L46-64 (팝업 저장·삭제 후 opener 갱신) | 위와 동일 | 변경 | GenericController.java:L494-505 |
| **오버라이드** view | /cplw/lwstdscs/view.do | POST(goPopupPost) | String(뷰) | tilespopup CplwLwstDscsView (POPUP_TITLE 변론기일 정보, textarea disabled, 첨부 목록) | CplwLwstDscsList.jsp:L33 → CplwLwstView.jsp:L151-158 (두 메뉴) | GET /api/lawsuits/{lwstId}/hearings/{dscsSn} | 변경 | CplwLwstDscsController.java:L69-84 |
| **오버라이드** regist | /cplw/lwstdscs/regist.do | POST(goPopupPost) / GET | String(뷰) | tilespopup CplwLwstDscsRegist (빈 VO) | CplwLwstDscsList.jsp:L9, CplwLwstDscsView.jsp:L50 (calBtn) | (React 모달) | 제거 | CplwLwstDscsController.java:L59-67 |
| **오버라이드** modify | /cplw/lwstdscs/modify.do | POST | String(뷰) | tilespopup CplwLwstDscsRegist (view 결과) | CplwLwstDscsView.jsp:L51 (calBtn) | GET 상세 재사용 | 제거 | CplwLwstDscsController.java:L86-101 |
| 상속 insert / update | /cplw/lwstdscs/insert.do, update.do | POST (multipart) | RedirectView → view.do | 검증(CplwLwstDscs.xml) → comFile("S") → DML | CplwLwstDscsRegist.jsp:L70-77 | POST /hearings, PUT /hearings/{dscsSn} | 변경 | GenericController.java:L308-367 |
| 상속 ajaxDelete | /cplw/lwstdscs/ajaxDelete.do | POST(goAjax, 파라미터 없음) | jsonView | 세션 VO의 lwstId·dscsSn 삭제, 첨부 미삭제 | CplwLwstDscsView.jsp:L70-79 | DELETE /hearings/{dscsSn} | 변경 | GenericController.java:L669-687 |

**(B) 추가 매핑**: 없음.

**(C) 상속만 된 URL**: list.do/search.do(자원 등록, 미사용), delete.do(등록, 미사용), listAll 외 ajaxList/ajaxView/ajaxInsert/ajaxUpdate/save/updateSttus/duplchk/exceldown 계열 — 공통 문제는 CplwLwst 부록 D.7.

### 7.2 API 설계 원칙

CplwLwst 7.2와 같음. 고유 사항: 목록 정렬을 변론일자(DSCS_DE) 기준으로 할지 결정, 날짜는 ISO 형식.

### 7.3 Interceptor·Filter·ArgumentResolver

CustomInterceptor 공통. @InitBinder DISALLOWED_FIELDS 빈 배열(CplwLwstDscsController.java:L103-108) → suserId·updUserId·lwstId 바인딩 가능. 세션 의존은 부록 D.4.

### 7.4 예외 처리

공통(예외 삼킴). 저장 실패 시 팝업이 resultCd='F'를 받으면 regist.do로 다시 이동해 입력값이 사라짐 (CplwLwstDscsView.jsp:L65-67).

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | CplwLwstDscsRegist.jsp:L44 `/file/fileUpload.do` (pfileUnityId=unityId) | 확장자 제한 파라미터 없음 | 공통 파일 API + 화이트리스트 |
| 첨부 목록 | CplwLwstDscsView.jsp:L41-43 `/file/fileList.do` | - | 공통 파일 API |
| 첨부 삭제 | 행 삭제·마스터 삭제 모두 첨부 미삭제 (부록 D.5) | - | 행 삭제 시 UNITY_ID 첨부 삭제 |
| 엑셀 | 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

팝업 + `eval("opener.fn_ajaxDscsList()")` (CplwLwstDscsView.jsp:L61-64, L74-76) → React 모달·상태 갱신. 세션 VO 제거.

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 자원 | CPW_040101_31(list), _33(view), _34(regist), _35(modify), _36(insert), _37(update), _38(delete) | 사용 API만 | INSERT_CPSOL_MENU.sql:L1157-1163 |
| 메뉴별 | CPW_040101 전부 / CPS_040101 _31, _33 | REQ-SEC-001 | L2534-2540, L2563-2564 |
| 미등록 URL | listAll.do(include라 보안 필터 미적용 추정), **ajaxListAll.do**, **ajaxDelete.do**, ajaxInsert/ajaxUpdate/ajaxView 등 | 모든 API 권한 등록 | DATABASE grep 0건 |
| **민감 정보 접근 통제** | 당사주장·상대방주장·재판부입장 조회에 부서·사용자 검사 없음. 현업 메뉴 권한자 전원이 모든 소송의 변론 내용 열람 가능. ajaxListAll은 세션 VO 기준이지만 lwstId 파라미터를 보내면 그 값이 바인딩되므로 임의 소송 조회 가능(확인 필요) | 마스터 조회 범위 정책(CplwLwst 미결 2)을 하위 탭에도 동일 적용 | CplwLwstDscsMapper.xml:L22-36 |
| 쓰기 서버 검증 | 버튼 숨김(calBtn)만. 삭제는 미등록 ajaxDelete.do | 마스터 쓰기 권한 보유자만 | CplwLwstDscsView.jsp:L49-53, L70-79 |
| 감사 위조/누락 | UPD_USER_ID = #{updUserId}(직전 수정자 유지), suserId 바인딩 | 서버 세션 사용자 | CplwLwstDscsMapper.xml:L65 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] 접근 통제: 변론 내용 조회 범위 무제한, ajax URL 미등록 (8.1)
- [ ] 권한 우회: 현업의 ajaxDelete 직접 호출 (부록 D.7)
- [ ] 세션 의존 오기록: 등록 lwstId를 세션 마스터 VO에서 취함 (부록 D.4)
- [ ] XSS: 목록·상세 `<c:out>`/textarea 출력(CplwLwstDscsList.jsp:L34-39), ajax 목록은 jQuery `.text()` 사용(L52-57) — 양호
- [ ] 첨부 확장자 제한 없음

## 9. 배치·스케줄러

해당 없음 (lwstdscs 패키지 org.quartz/@Scheduled 0건).

## 10. 외부 연계

해당 없음. 결재 모듈은 상속 insert/update에서 호출되나 `sanctnVriablNm` 미전송으로 무동작 (CplwLwst 10장).

## 11. 로깅·예외·모니터링

CustomInterceptor 시스템 로그: view.do, insert.do, update.do, ajaxDelete.do(COM_004_005)가 기록 대상, listAll.do(include)·ajaxListAll.do도 URL 끝 매칭으로 COM_004_001 기록(blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L45-63). 변론 내용 열람 감사 로그 강화(REQ-LOG-001).

## 12. 빌드·배포·운영 환경

공통 기준선. 전용 사항 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 정합성 | 4000byte 주장 필드 한글 입력 저장 | 잘림·오류 없음 | 경계값 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | list/view/insert(채번)/update/delete/deleteAll | 일치 |
| 메뉴별 | CPW_040101 메뉴관리자: 조회·추가·수정·삭제 / CPS_040101: 조회만, 쓰기·삭제 직접 호출 거부 | 권한 매트릭스 |
| 회귀 | 마스터 삭제 시 변론기일 전부 삭제 | 잔여 0 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 변론기일 목록·상세·등록·수정·삭제를 `/api/lawsuits/{lwstId}/hearings` 하위 리소스로 구현하고 두 메뉴가 같은 API를 쓴다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 등록·수정 시 lwstId는 경로 파라미터로만 받는다 (세션 cplwLwstVO.lwstId 사용 결함 해소) | 부록 D.4 | TC-WEB-002 | |
| REQ-WEB-003 | 수정 화면에서 차회기일자 입력값이 변론일자로 채워지는 결함을 고친다 (CplwLwstDscsRegist.jsp:L23 `value="${cplwLwstDscsVO.dscsDe}"`) | 7.1 | TC-WEB-003 | |
| REQ-WEB-004 | 응답 목록 키를 다른 탭과 통일한다 (AS-IS `dlist`) | 7.1 listAll | TC-WEB-004 | |
| REQ-DAT-001 | CplwLwstDscsMapper.xml SQL 6개를 이관하고 결과가 AS-IS와 같아야 한다 (목록 정렬 기준은 결정 후 반영) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | UPD_USER_ID에 현재 사용자를 기록한다 (AS-IS #{updUserId}) | 6.2 update | TC-DAT-002 | |
| REQ-DAT-003 | DSCS_SN 채번 동시성을 보장한다 | 6.4 | TC-DAT-003 | |
| REQ-DAT-004 | 행 삭제 시 해당 UNITY_ID 첨부를 함께 삭제한다 | 7.5 | TC-DAT-004 | |
| REQ-SEC-001 | 변론기일 쓰기 API는 CPW_040101 메뉴관리자만, 조회는 두 메뉴 권한자 중 조회 범위 정책 통과자만 허용한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 삭제 API를 권한 등록하고 미등록 ajaxDelete/ajaxListAll 같은 상속 URL을 두지 않는다 | 8.1, 부록 D.7 | TC-SEC-002 | |
| REQ-SEC-003 | 입력 검증(필수 3개 4000byte, 비고 1000byte, 날짜 2개 필수)을 Bean Validation으로 서버에서 수행한다 | CplwLwstDscs.xml:L9-54 | TC-SEC-003 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 마스터 의존**: 버튼 조건(`${cplwLwstVO.calBtn}`)과 등록 lwstId가 마스터 세션 VO에 묶여 있어 마스터 Controller의 세션 키·VO명을 바꾸면 두 메뉴에서 변론기일 추가·수정이 깨짐. 마스터 삭제가 deleteAll을 직접 호출하므로 Mapper 시그니처 변경도 영향 | 상 | 중 | 마스터와 동시 전환 (CplwLwst RSK-003) | |
| RSK-002 | **공유로 인한 변경 영향 — 권한**: 현업 메뉴는 list·view 자원만 받음. TO-BE에서 관리부서용 쓰기 권한을 탭 공통 권한으로 묶으면 현업에 쓰기 권한이 생기거나, 조회 권한을 관리부서 전용으로 묶으면 현업 상세 화면의 변론기일 탭이 비게 됨 | 중 | 중 | 메뉴별 조회/쓰기 권한 분리 | |
| RSK-003 | 변론 전략 정보의 전사 노출이 AS-IS에 존재 | 상 | 상 | REQ-SEC-001 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 현업 메뉴의 변론기일 열람 허용 여부·범위 (CplwLwst 미결 2와 함께) | 8.1 | 법무 업무 담당 | | 미결 | |
| 2 | 목록 정렬 기준 (등록일 역순 / 변론일자) | 6.2 | 업무 담당 | | 미결 | |
| 3 | 세션 lwstId로 다른 소송에 저장된 데이터 존재 여부 점검 | 부록 D.4 | 운영팀 | | 미결 | |

## 부록 A. 전환 매핑

| AS-IS | TO-BE |
|---|---|
| listAll.do(c:import) / ajaxListAll.do | GET /api/lawsuits/{lwstId}/hearings |
| view.do / modify.do | GET /api/lawsuits/{lwstId}/hearings/{dscsSn} |
| insert.do / update.do / ajaxDelete.do | POST / PUT / DELETE 동일 경로 |
| commons-validator CplwLwstDscs.xml | @NotBlank·@Size(byte)·@DateTimeFormat |

## 부록 B. 소스 분석 체크리스트

- [x] eGov 상속: GenericController/GenericServiceImpl, @Mapper, EgovMap
- [x] javax: javax.servlet.http.HttpServletRequest (CplwLwstDscsController.java:L5)
- [x] `${}` 0건 / Oracle: TO_CHAR/TO_DATE, NVL, SUBSTR, SYSDATE
- [x] SQL 없는 상속 Mapper id: save, duplchk, updateSttus
- [x] 화면 제어만: 추가·수정·삭제 버튼(calBtn), 삭제는 미등록 ajaxDelete
- [x] DISALLOWED_FIELDS 빈 배열
- [x] 배치·외부 연계·결재: 없음

## 부록 C. 전환 작업 단계

CplwLwst_pgm_request.md 부록 C와 함께 진행(마스터·하위 5개 동시 전환). 변론기일 고유: 차회기일자 표시 결함 수정, 목록 키 통일, UPD_USER_ID 수정.
