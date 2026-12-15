# Restde 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.66. 휴일(TB_COSY_RESTDE: 휴일일자·휴일명·비고·휴일구분)을 관리·조회하는 Controller(`/cosy/restde/*`)입니다. 시스템관리 메뉴에서 휴일을 등록하고, 관리부서 교육 화면(월별 교육현황 달력)이 같은 Controller의 ajax 목록으로 휴일을 표시합니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_010301 | 시스템 업무 > 휴일관리 > 휴일관리 | 기타(시스템관리 COM_005_001) | 진입(목록·상세·등록·수정·삭제·엑셀 다운/업로드) | `/cosy/restde/list.do`, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do, ajaxDuplChk.do (+ 엑셀 업로드 `/excel/upload.do` → `/excel/uploadSave.do`, serviceNm=restdeExcelService) | RestdeList.jsp:L28, L35, L37-38, L82, L86-95 / RestdeView.jsp:L33-36 / RestdeRegist.jsp:L46, L48, L63, L73-74 |
| CPW_070106 | 준법활동 관리 > 교육관리 > 월별 교육현황 | 관리부서 CPW (COM_005_002) | 호출(달력 월 이동 시 휴일 표시) | `/cosy/restde/ajaxListAll.do` (srchYy, srchMt) | blueit/cpms/WebContent/WEB-INF/jsp/cped/sttusmonth/EdcSttusMonthList.jsp:L119-134 (`fn_setHoliday`) |

출처(메뉴·자원): blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L24-25(메뉴), L172-182(COM_010301_01~11; **_11 ajaxListAll.do는 SECU_AT='N'**), L407-408(COM_000001_11 `/excel/upload.do`, _12 `/excel/ajaxUploadSave.do`, 둘 다 SECU_AT='N'), L609-620(COM_010301 매핑); blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L134(CPW_070106), L1491-1493, L2920-2924(CPW_070106 매핑 — restde 자원 없음).

### 휴일 데이터 사용처 (업무 화면 포함)

| 사용처 | 방식 | 출처 |
|---|---|---|
| 월별 교육현황(CPW_070106) | 달력(fullCalendar) 월 변경 시 ajaxListAll.do로 해당 연·월 휴일 조회 → 날짜 칸에 휴일명 span 추가, `fc-holiday` 클래스 | EdcSttusMonthList.jsp:L118-134 |
| 휴일 일수 계산 | `ajaxView.do` 오버라이드(restdeCalView: 기간 중 토·일·휴일 제외 영업일 수) — **호출 화면 0건(미사용)** | RestdeController.java:L83-100, RestdeMapper.xml:L100-119 |
| 다른 SQL·Java | TB_COSY_RESTDE를 참조하는 다른 Mapper XML·Java 0건(grep) → 결재 기한·점검 일정 등 업무 계산에는 휴일 미반영 | sqlmap 전체 grep |

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 항목 | COM_010301 (휴일관리) | CPW_070106 (월별 교육현황) | 근거 |
|---|---|---|---|
| 목록 URL | list/search.do (페이징 20건, 뷰) | ajaxListAll.do (전체, JSON) | GenericController.java:L143-164, L494-505 |
| 조건 | srchTy(nm/rm)+srchWrd, restdeSeCdId, srchYy, srchMt | srchYy, srchMt만 | RestdeMapper.xml:L22-39, EdcSttusMonthList.jsp:L121 |
| 사용 필드 | 전체(구분명·수정자 포함) | restdeDe, restdeNm만 | EdcSttusMonthList.jsp:L126-131 |
| URL 권한 | _01~_10 SECU_AT='Y' | _11 SECU_AT='N' → 인가 검사 없이 로그인 사용자 누구나 (Rsc_pgm_request.md 8.1 ③) | INSERT_COMSOL_MENU.sql:L172-182 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

표기 규칙은 템플릿 0장을 따릅니다. 출처 약어:

| 약어(파일명) | 전체 경로 |
|---|---|
| RestdeController.java 외 restde 패키지 Java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/restde/ |
| RestdeMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/restde/RestdeMapper.xml |
| Restde.xml (validator) | blueit/cpms/src/main/resources/validator/cosy/restde/Restde.xml |
| Restde{List,View,Regist}.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cosy/restde/ |
| EdcSttusMonthList.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cped/sttusmonth/EdcSttusMonthList.jsp |
| context-excel.xml | blueit/cpms/src/main/resources/spring/context-excel.xml |
| ExcelUploadController.java / ExcelUploadServiceImpl.java / ExcelServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cocm/excel/ |
| INSERT_COMSOL_MENU.sql / INSERT_CPSOL_MENU.sql | blueit/cpms/DATABASE/COMSOL/20.INSERT/, CPSOL/20.INSERT/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — RestdeController (사용 메뉴 2개) / 휴일 관리·조회 |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 3.x 계열 / Spring 3.2 / MyBatis / Apache POI(엑셀) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 3개 → React 관리 화면, 교육 달력은 휴일 조회 API 사용 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | RestdeController(108줄), RestdeService(12), RestdeServiceImpl(21), RestdeMapper(13), RestdeVO(108), RestdeMapper.xml(121줄, SQL 8개), Restde.xml, JSP 3개, 엑셀 업로드 설정(restdeExcelService) |
| 제외 범위 | 공통 엑셀 업로드 모듈(ExcelUpload*) 자체, 교육 월별 현황(EdcSttusMonth) — 의존 관계만 |
| 전환 원칙 | 휴일 조회 API를 전사 공통(달력·영업일 계산)으로 설계 |
| 전제 조건 | TB_COSY_RESTDE 스키마 유지(PK RESTDE_DE 'YYYYMMDD') |
| 제약 사항 | 엑셀 일괄 등록은 전체 삭제 후 재등록 방식(AS-IS) 유지 여부 결정 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 휴일 | TB_COSY_RESTDE. RESTDE_DE(PK, YYYYMMDD), RESTDE_NM, RESTDE_RM, RESTDE_SE_CD_ID(휴일구분 코드) |
| 휴일 계산 | restdeCalView — 기간 내 토·일·등록 휴일을 뺀 일수 |

## 2. AS-IS 시스템 현황

공통 기준선. 고유 사항:

| 항목 | 내용 | 출처 |
|---|---|---|
| 세션 사용 | `@SessionAttributes(types=RestdeVO.class)` | RestdeController.java:L28 |
| 소스 규모 | Java 5개 262줄 / 오버라이드 3개(list, exceldown, ajaxView) / SQL 8개(select 4, insert 2, update 1, delete 1) / JSP 3개 | |
| 엑셀 업로드 빈 | `restdeExcelService`(ExcelServiceImpl): sqlQueryId=RestdeMapper.insertExcel, startRowNo=2, **beforeQuery="DELETE FROM TB_COSY_RESTDE"** | context-excel.xml:L105-111 |

## 3. 의존성·라이브러리 분석

공통 기준선. 엑셀 다운로드(ExcelUtil.excelDownload, xlsx)·업로드(POI XSSF)는 공통 엑셀 모듈 경유. POI 버전은 lib 미보유로 확인 필요.

## 4. 설정 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-excel.xml | restdeExcelService (sqlQueryId, startRowNo, beforeQuery, mapClass MapExcelMapping, sqlSessionTemplate) | 엑셀 일괄 등록 | 전용 업로드 API(@Transactional, 서버 고정 처리기) | 대체 | L105-111 |
| validator | Restde.xml form: restdeNm(required, maxByte), restdeRm(maxByte), restdeDe(required), restdeSeCdId(required) | 입력 검증 | Bean Validation | 대체 | Restde.xml:L8-28 |

## 5. eGov 프레임워크 의존 코드 분석

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController | 상속 | RestdeController.java:L29 | 상속 URL + 오버라이드 3개 | REST Controller | 하 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | RestdeServiceImpl.java:L10 | CRUD | 일반 @Service | 하 |
| egovframework @Mapper / EgovMap | 어노테이션·반환 | RestdeMapper.java, RestdeMapper.xml:L5 | MyBatis | DTO | 하 |
| (공통) ExcelUtil / ExcelServiceImpl | 사용 | RestdeController.java:L54-81, context-excel.xml | 엑셀 | POI 최신 + 전용 서비스 | 중 |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 dataSource 1개.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cosy/restde/RestdeMapper.xml | MyBatis | RestdeMapper (+ ExcelServiceImpl의 statement id 직접 호출) | 8 | SUBSTR(...,0,...), REPLACE, SYSDATE, CONNECT BY LEVEL, MINUS, TO_CHAR(DE,'D') | 이관, 영업일 계산은 Java로 | 중 | L1-121 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_COSY_RESTDE, TB_COSY_PSN_USER, TB_COSY_CODE | list/search.do·exceldown.do(COM_010301), ajaxListAll.do(CPW_070106) | srchTy(nm/rm), srchWrd, restdeSeCdId, srchYy, srchMt | SUBSTR(RESTDE_DE,0,4) | 없음 | ORDER BY RESTDE_DE DESC | L5-41 |
| view | select (VO) | 동일 | view.do, modify.do | restdeDe(하이픈 허용) | REPLACE | 없음 | | L43-60 |
| duplchk | select int | TB_COSY_RESTDE | ajaxDuplChk.do | restdeDe | NVL | 없음 | | L62-66 |
| insert | insert | TB_COSY_RESTDE | insert.do | restdeDe, restdeNm, restdeRm, restdeSeCdId, suserId | REPLACE, SYSDATE | 없음 | | L68-74 |
| update | update | 동일 | update.do | 동일 | 동일 | 없음 | 일자(PK)는 변경 불가 | L76-84 |
| delete | delete | 동일 | delete.do(화면), ajaxDelete.do(fn_ajaxDelete 정의만 있고 호출 없음) | restdeDe | REPLACE | 없음 | | L86-89 |
| insertExcel | insert | 동일 | ExcelServiceImpl(restdeExcelService) 일괄 등록 | cell0~cell3, suserId(MapExcelMapping이 세션 사용자로 채움) | REPLACE, SYSDATE | 없음 | 일자 형식 검증 없음 | L91-98, blueit/cpms/src/main/java/com/tyli/cpms/cocm/excel/MapExcelMapping.java:L46-47 |
| restdeCalView | select (VO) | TB_COSY_RESTDE, DUAL | ajaxView.do(오버라이드, 미사용) | paramBgnde, paramEndde ('YYYY-MM-DD') | CONNECT BY LEVEL, MINUS, `TO_CHAR(DE,'D') NOT IN ('1','7')` — **NLS_TERRITORY에 따라 요일 번호가 달라짐** | 없음 | 미사용 | L100-119 |

- XML에 없는 GenericMapper id: save, updateSttus → save/ajaxSave/updateSttus 계열 실패.
- `${}` 0건. 의존: 엑셀 beforeQuery는 CommonMapper.executeSqlQuery의 `${sqlFilter(sqlQuery)}`로 실행(ExcelServiceImpl.java:L391-393).

### 6.3 트랜잭션

GenericServiceImpl @Transactional + `*Impl.*` AOP. 엑셀 일괄 등록은 ExcelServiceImpl(`*Impl`) 트랜잭션에서 beforeQuery(전체 삭제) → batchInsert(commitUnit 단위). 단, beforeQuery 문자열 "DELETE FROM TB_COSY_RESTDE"는 sqlFilter가 `DELETE`, `FROM`을 제거해 "TB_COSY_RESTDE"만 남으므로 **SQL 오류로 업로드 전체가 실패할 가능성**이 큼(blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/StringUtil.java:L597-620; 운영 동작 확인 필요).

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| RESTDE_DE | 자연키(화면 입력 일자), ajaxDuplChk로 중복 확인 | TB_COSY_RESTDE | 유지 + 서버 PK 위반 처리 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cosy/restde/*")` (RestdeController.java:L27). 생성자 jsp 경로 `/cosy/restde`, 접두어 `Restde`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| **오버라이드** list | /cosy/restde/list.do, search.do | POST | String(뷰) | RestdeList (20건) | 메뉴 진입, RestdeList.jsp:L28, L93, RestdeRegist.jsp:L46, RestdeView.jsp:L33 (COM_010301) | GET /api/holidays?year&month&type&keyword&page | 변경 | RestdeController.java:L35-52 |
| 상속 ajaxListAll | /cosy/restde/ajaxListAll.do | POST(goAjax) | jsonView | {list} | EdcSttusMonthList.jsp:L122 (CPW_070106) | GET /api/holidays?year&month (전체, 캐시 가능) | 변경 | GenericController.java:L494-505 |
| 상속 view | /cosy/restde/view.do | POST | String(뷰) | RestdeView | RestdeList.jsp:L82 | GET /api/holidays/{date} | 변경 | GenericController.java:L203-218 |
| 상속 regist / modify | /cosy/restde/regist.do, modify.do | POST | String(뷰) | RestdeRegist | RestdeList.jsp:L37, RestdeView.jsp:L34-35 | (React 폼) | 제거 | GenericController.java:L228-261 |
| 상속 insert / update | /cosy/restde/insert.do, update.do | POST | RedirectView → view.do | 검증 → DML | RestdeRegist.jsp:L73-74 | POST /api/holidays, PUT /api/holidays/{date} | 변경 | GenericController.java:L308-367 |
| 상속 delete | /cosy/restde/delete.do | POST(goDelete) | RedirectView → list.do | 세션 VO restdeDe 삭제 | RestdeRegist.jsp:L48, RestdeView.jsp:L36 | DELETE /api/holidays/{date} | 변경 | GenericController.java:L407-424 |
| 상속 ajaxDuplChk | /cosy/restde/ajaxDuplChk.do | POST | jsonView | {resultCd} | RestdeRegist.jsp:L63 | GET /api/holidays/{date}/exists | 변경 | GenericController.java:L436-462 |
| **오버라이드** exceldown | /cosy/restde/exceldown.do | POST | void (POI 직접 출력, xlsx) | 일자·명·비고·구분ID·구분명 (헤더 4·5열 모두 restdeSeCdId 라벨) | RestdeList.jsp:L35 | GET /api/holidays/export | 변경 | RestdeController.java:L53-81 |
| (공통) 엑셀 업로드 | /excel/upload.do → /excel/uploadSave.do (serviceNm=restdeExcelService) | POST(팝업) | 팝업 뷰 | 전체 삭제 후 일괄 등록 | RestdeList.jsp:L86-95 (`goExcelUpload("restdeExcelService", ...)`) | POST /api/holidays/import | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cocm/excel/ExcelUploadController.java:L41, L80-105 |

**(B) 오버라이드(화면 미사용)**: ajaxView.do → restdeCalView(휴일 계산, 호출 화면 0건) — TO-BE `GET /api/holidays/business-days?from&to`로 공통 제공 검토.

**(C) 상속만 된 URL**: listAll/searchAll, ajaxList, ajaxInsert/ajaxUpdate/**ajaxDelete**(동작, 미등록 — RestdeView.jsp:L43-50에 fn_ajaxDelete 정의만 있음), save/ajaxSave/updateSttus/ajaxUpdateSttus(SQL 없음), exceldownJxls/exceldownJsp. 미등록 → 로그인 사용자 누구나 호출 가능.

### 7.2 API 설계 원칙

공통 원칙. 고유: 날짜는 ISO(`yyyy-MM-dd`), 경로 키는 일자. 휴일 조회 API는 월·연 단위 범위 조회 지원.

### 7.3 Interceptor·Filter·ArgumentResolver

@InitBinder DISALLOWED_FIELDS 빈 배열(RestdeController.java:L102-107) → suserId 바인딩 가능. CustomInterceptor 공통.

### 7.4 예외 처리

공통(예외 삼킴). 엑셀 업로드 실패는 팝업 메시지(ExcelUploadController.java:L91-98).

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | ExcelUtil.excelDownload(xlsx, 5열, 페이징 없이 전체 조건 결과) | - | POI 최신 SXSSF, 헤더 라벨 오류 수정 |
| 엑셀 업로드 | 공통 업로드 팝업 + restdeExcelService: 2행부터, beforeQuery로 **전체 삭제 후 등록**, 서비스 빈 이름을 클라이언트가 지정(ExcelUploadServiceImpl.java:L102 `getBean(entity.getServiceNm())`) | 확장자 제한은 공통 모듈(확인 필요) | 휴일 전용 import API(서버 고정 처리기), 연도 단위 교체·검증(일자 형식, 중복) 후 반영 |

### 7.6 CORS·세션 (React 연계)

교육 달력은 월 이동마다 동기 ajax(async:false) 호출 → React에서 비동기·캐시.

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 자원 | COM_010301_01~10(SECU_AT='Y'), _11 ajaxListAll(SECU_AT='N') | 관리 API는 COM_010301 권한, 조회 API는 인증 사용자 | INSERT_COMSOL_MENU.sql:L172-182 |
| 메뉴별 | COM_010301: _01~_10 + 엑셀 COM_000001_11·12 / CPW_070106: restde 자원 없음(SECU_AT='N'이라 접근 가능) | REQ-SEC-001 | L609-620, INSERT_CPSOL_MENU.sql:L2920-2924 |
| 미등록 URL | ajaxDelete.do, ajaxInsert.do, ajaxUpdate.do, ajaxView.do 등 → **로그인 사용자 누구나 휴일 추가·수정·삭제 가능**(Rsc_pgm_request.md 8.1 ③) | 상속 URL 제거 | 7.1 (C) |
| 엑셀 업로드 경로 | 실제 저장 URL `/excel/uploadSave.do`는 TB_COSY_RSC 미등록(등록된 `/excel/ajaxUploadSave.do`는 존재하지 않는 매핑), `/excel/upload.do`는 SECU_AT='N' → 로그인 사용자 누구나 serviceNm=restdeExcelService로 휴일 일괄 교체 시도 가능(6.3의 sqlFilter로 실패 가능성 있음) | 업무별 import API + 권한 | context-excel.xml:L105-111, ExcelUploadController.java:L80 |
| 감사 위조 | suserId 바인딩 | 세션 사용자 | RestdeMapper.xml:L72, L82 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건 (의존: 엑셀 beforeQuery는 서버 설정 고정 문자열)
- [ ] 미등록 쓰기 URL·엑셀 업로드 권한(8.1)
- [ ] **XSS**: 월별 교육현황 달력이 `dayObj.append("<span ...>"+restdeNm+"</sapn>")`로 휴일명을 HTML 문자열에 그대로 삽입(EdcSttusMonthList.jsp:L131) → 휴일명에 스크립트가 들어가면 관리부서 화면에서 실행. 미등록 ajaxInsert로 일반 사용자도 휴일명 입력 가능하므로 위험 결합. 태그도 `</sapn>` 오타
- [ ] 클라이언트 지정 서비스 빈 실행(ExcelUploadServiceImpl.java:L102) — 공통 엑셀 문서 연계

## 9. 배치·스케줄러

해당 없음(restde 패키지 org.quartz/@Scheduled 0건, 휴일 자동 생성 배치 없음).

## 10. 외부 연계

해당 없음(공공 휴일 API 연동 없음 — 엑셀로 수동 등록).

## 11. 로깅·예외·모니터링

CustomInterceptor가 list/search/view/insert/update/delete/exceldown.do 및 ajaxListAll.do(교육 달력 월 이동마다)를 TB_COSY_LOG에 기록(blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L45-63). 달력 조회 로그 제외 검토.

## 12. 빌드·배포·운영 환경

공통 기준선. 전용 사항 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 월 휴일 조회 | 50ms 이내(캐시) | 부하 테스트 |
| NF-002 | 정확성 | 영업일 계산이 DB NLS 설정과 무관 | 요일 판정 일치 | NLS_TERRITORY 변경 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | list(조건), view, duplchk, insert/update/delete, insertExcel | AS-IS 일치 |
| 메뉴별 | COM_010301 CRUD·엑셀 / CPW_070106 달력 휴일 표시(연·월 조건) | 같은 API |
| 보안 | 일반 사용자의 쓰기·업로드 거부, 휴일명 스크립트 이스케이프 | 거부·이스케이프 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 휴일 조회를 `GET /api/holidays`(연·월 범위) 하나로 제공하고 휴일관리·월별 교육현황이 같이 쓴다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 휴일 관리 API(등록·수정·삭제·중복확인·엑셀)를 REST로 전환한다 | 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 영업일 계산(기간 내 토·일·휴일 제외)을 공통 API/서비스로 제공할지 결정하고, 제공 시 Java에서 요일을 판정한다 | 7.1 (B), 6.2 | TC-WEB-003 | |
| REQ-WEB-004 | 상속으로만 생긴 ajaxInsert/ajaxUpdate/ajaxDelete/save/updateSttus URL을 만들지 않는다 | 7.1 (C) | TC-WEB-004 | |
| REQ-WEB-005 | 엑셀 다운로드 헤더 라벨(구분ID·구분명 중복 라벨)을 바로잡는다 | 7.5 | TC-WEB-005 | |
| REQ-DAT-001 | RestdeMapper.xml SQL 8개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 엑셀 일괄 등록은 전체 삭제 대신 대상 연도 교체 또는 병합으로 하고, 하나의 트랜잭션에서 검증 후 반영한다 | 6.3, 7.5 | TC-DAT-002 | |
| REQ-SEC-001 | 휴일 조회는 인증 사용자 전원, 관리·업로드는 COM_010301 권한으로 분리한다 (공유 API 메뉴별 권한) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 휴일명 등 문자열은 프론트에서 이스케이프 출력한다 (교육 달력 XSS 해소) | 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | 엑셀 업로드 처리기를 클라이언트가 지정하지 못하게 한다 | 7.5, 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | RGS/UPD_USER_ID는 세션 사용자로 기록한다 | 8.1 | TC-SEC-004 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 목록 SQL**: 휴일관리 화면 요구로 list SQL(정렬 DESC, 검색 조건, 페이징)을 바꾸면 교육 달력의 연·월 조회 결과가 달라짐(예: 기본 연도 조건 추가 시 다른 연도 달력에 휴일 미표시) | 중 | 중 | 조회 API 계약(연·월 필수/선택) 명시, 두 화면 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 권한**: ajaxListAll은 SECU_AT='N'이라 교육 화면이 동작. 보안 강화로 휴일관리 메뉴 권한을 걸면 관리부서 교육 담당자의 달력에서 휴일이 사라짐 | 중 | 상 | REQ-SEC-001 | |
| RSK-003 | **공유로 인한 변경 영향 — 응답 필드**: 달력은 restdeDe(YYYYMMDD 원값을 moment로 파싱), restdeNm에 의존. TO-BE에서 일자 형식을 ISO로 바꾸면 달력 파싱 수정 필요 | 하 | 중 | API 형식 확정 후 동시 반영 | |
| RSK-004 | 엑셀 업로드 전체 삭제 방식으로 업로드 실패 시 휴일 데이터 소실 | 상 | 하 | REQ-DAT-002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 운영에서 휴일 엑셀 업로드가 실제 동작하는지(sqlFilter로 beforeQuery 실패 여부) | 6.3 | 운영팀 | | 미결 | |
| 2 | 영업일 계산 기능을 업무(결재 기한·점검 일정)에 적용할 계획 여부 | 공유 현황 | 업무 담당 | | 미결 | |
| 3 | 공공데이터 휴일 API 연동 여부 | 10 | PM | | 미결 | |

## 부록 A. 전환 매핑

| AS-IS | TO-BE |
|---|---|
| list/search.do, ajaxListAll.do | GET /api/holidays |
| view/modify.do | GET /api/holidays/{date} |
| insert/update/delete.do | POST/PUT/DELETE /api/holidays[/{date}] |
| ajaxDuplChk.do | GET /api/holidays/{date}/exists |
| exceldown.do / 엑셀 업로드(restdeExcelService) | GET /api/holidays/export / POST /api/holidays/import |
| ajaxView.do(restdeCalView) | GET /api/holidays/business-days (선택) |

## 부록 B. 소스 분석 체크리스트

- [x] eGov 상속: GenericController/GenericServiceImpl, @Mapper, EgovMap
- [x] javax: javax.servlet.http.HttpServletRequest/HttpServletResponse (RestdeController)
- [x] `${}` 0건 / Oracle: SUBSTR, CONNECT BY LEVEL, MINUS, TO_CHAR(,'D')
- [x] SQL 없는 상속 Mapper id: save, updateSttus
- [x] 화면 제어만: 쓰기 버튼은 휴일관리 화면에만 있으나 서버는 미등록 ajax 쓰기 URL 허용
- [x] DISALLOWED_FIELDS 빈 배열
- [x] 배치·외부 연계·결재: 없음

## 부록 C. 전환 작업 단계

1. 휴일 조회 API 구현 후 교육 달력 연결
2. 관리 API·엑셀 import/export 구현(전체 삭제 방식 개선)
3. 권한 분리·XSS 조치 후 두 메뉴 회귀 테스트
