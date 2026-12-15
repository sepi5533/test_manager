# EdcSttusMonth 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 80 | CPW_070106 | 준법활동 관리(관리부서) > 교육관리 > 월별 교육현황 | /cped/sttusmonth/list.do | 첨부파일(팝업 상세 내 조회) | 진입: EdcSttusMonthController / EdcSttusMonthService └ EdcSttusMonthServiceImpl / EdcSttusMonthMapper (EdcSttusMonthMapper.xml), VO: EdcSttusVO · 화면 팝업: EdcPlanController(/cped/plan/popup/view.do), EdcResultController(/cped/result/popup/view.do) · 호출: RestdeController(/cosy/restde/ajaxListAll.do, 휴일), EdcCrse*, EdcInst*(팝업 상세 내부 의존) |

- 메뉴 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L134
- 리소스 등록: 같은 파일 L1491~L1493 (CPW_070106_01 list.do, _02 search.do, _03 ajaxListAll.do), 메뉴-리소스 매핑 L2920~L2924 (교육계획·교육결과 팝업 상세 CPW_070103_13, CPW_070104_11 포함)
- 호출 프로그램(EdcPlan/EdcResult/Restde/EdcCrse/EdcInst) 자체 상세는 각 프로그램 문서에서 다룸.

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] — 본 문서(EdcSttusMonth) 범위 내 유일 |
| 출처 | `blueit/cpms/상대경로:L라인` |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상·중·하 |
| 확인 필요 | 소스만으로 확정 불가 → 15.2 |

---

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 준법활동 관리(관리부서) > 교육관리 > 월별 교육현황 (CPW_070106) / 프로그램: EdcSttusMonth |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열 / Spring 3.2 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x (버전 확인 필요) |
| 프론트엔드 연계 | EdcSttusMonthList.jsp (FullCalendar 기반 월 달력)는 React로 전환. 백엔드는 JSON API 제공 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | EdcSttusMonthController(42줄), Service(7), ServiceImpl(14), Mapper(10), EdcSttusVO(72), EdcSttusMonthMapper.xml(60줄, SQL 1건), 화면이 호출하는 URL |
| 제외 범위 | 교육계획/교육결과 팝업 상세(EdcPlan/EdcResult 문서), 휴일(Restde 문서), 첨부파일 공통 |
| 전환 원칙 | 달력 데이터(계획 P / 결과 R 일정) 조회 결과 유지 |
| 전제 조건 | DB 스키마 변경 없음 |
| 제약 사항 | EdcSttusVO는 EdcSttusYear(년도별)와 공유 (blueit/cpms/src/main/java/com/tyli/cpms/cped/sttusyear/EdcSttusYearController.java:L22) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| EDC_TY | 교육 구분 — 'P' 교육계획(TB_CPED_PLAN), 'R' 교육결과(TB_CPED_RESULT) |
| srchSttusCdId | 상태 검색 '001'/'002' → DECODE로 계획 COM_026_00x / 결과 COM_027_00x 변환. 화면 고정값 '002'(완료로 추정) |
| srchYm | 조회 년월 (YYYYMM) |

---

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 LTS | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x | 변경 | |
| 서블릿 API | javax.servlet (EdcSttusMonthController.java:L3) | jakarta.servlet | 변경 | |
| 퍼시스턴스 | MyBatis | MyBatis 3.5+ starter | 변경 | |
| 뷰 | JSP + Tiles + jsonView | REST + React | 제거 | |
| 프론트 라이브러리 | fullcalendar.js, lang-all.js (EdcSttusMonthList.jsp:L4-L6) | React 달력 컴포넌트 | 대체 | 프론트 문서 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성
공통 기준선과 동일. 고유 사항 없음.

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cped.sttusmonth | 월별 교육현황 | 5 (Controller, Service, ServiceImpl, Mapper, EdcSttusVO) | EdcSttusVO extends EdcResultVO (blueit/cpms/src/main/java/com/tyli/cpms/cped/sttusmonth/EdcSttusVO.java:L10) → EdcPlanVO → EdcCrseVO → CommonVO |
| com.tyli.cpms.cosy.restde | 휴일 (호출) | RestdeController | 상속 ajaxListAll 사용 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | VO 1 포함 |
| Controller 수 / URL 수 | 1 / 실사용 2 (list.do, ajaxListAll.do) + 등록만 된 search.do | 7.1 |
| SQL Mapper XML / SQL 문 수 | 1 / 1 (select) | |
| JSP 수 | 1 | blueit/cpms/WebContent/WEB-INF/jsp/cped/sttusmonth/EdcSttusMonthList.jsp (136줄) |
| 배치 Job 수 | 0 | |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | BaseException, @Mapper, EgovMap(VO 필드 weekList) | 제거 | - | 대체 | EdcSttusVO.java:L8,L19 |
| 2 | Jackson (MappingJackson2JsonView) | 미확인 | ajaxListAll JSON 응답 | Boot 기본 Jackson | Boot 관리 | 변경 | dispatcher-servlet.xml:L118 |
| 3 | javax.servlet-api | 3.1 | | jakarta.servlet | Boot 관리 | 변경 | |

### 3.2 지원 종료·보안 취약 라이브러리
공통 기준선 참조. 이 프로그램 고유 항목 없음 (paginator는 이 프로그램 실사용 경로에서 쓰지 않음 — ajaxListAll은 service.list(entity) 비페이징, GenericController.java:L494-L505).

### 3.3 사내·외부 비공개 라이브러리
해당 없음 (EdcSttusMonth* import 검색 결과).

---

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | HTMLTagFilter | | *.do XSS 치환 | 공통 결정 | web.xml:L51 |
| Filter | springSecurityFilterChain | | URL 권한 | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| dispatcher-servlet.xml | jsonView(MappingJackson2JsonView) | ajaxListAll 응답 | @RestController | 대체 | dispatcher-servlet.xml:L118 |
| dispatcher-servlet.xml | TilesViewResolver | list.do 화면 | 제거 | 제거 | dispatcher-servlet.xml:L96 |
| context-transaction.xml | *Impl 포인트컷 | ServiceImpl | @Transactional(readOnly) | 변경 | context-transaction.xml:L26,L37 |
| context-mapper.xml | MapperConfigurer | Mapper 등록 | @MapperScan | 변경 | 공통 기준선 |

### 4.3 Properties·환경별 설정
고유 키 없음.

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<EdcSttusVO, EdcSttusMonthService> | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cped/sttusmonth/EdcSttusMonthController.java:L20, 생성자 L22-L24 (filePath "/cped/sttusmonth/", suffix "EdcSttusMonth") | 27개 URL 자동 생성, 실사용 ajaxListAll | @RestController (API 1개) | 하 |
| GenericController.list 오버라이드 | 오버라이드 | EdcSttusMonthController.java:L26-L34 | DB 조회 없이 VO만 모델에 넣고 Tiles 뷰 반환 (데이터는 ajax로 로딩) | 화면 진입은 React 라우팅, 백엔드 API 불필요 | 하 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | EdcSttusMonthServiceImpl.java:L8 / GenericServiceImpl.java:L27 | list 위임 | @Service | 하 |
| GenericMapper<EdcSttusVO> | 상속 | EdcSttusMonthMapper.java:L9 | XML에는 list만 존재 | list만 선언 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | EdcSttusMonthMapper.java:L6,L8 | | MyBatis @Mapper | 하 |
| BaseException / EgovBizException | throws / catch(부모) | EdcSttusMonthController.java:L15,L27 / GenericController.java:L499-L503 | 예외 삼킴 | 공통 예외 | 하 |
| EgovMap | resultType + VO 필드 | EdcSttusMonthMapper.xml:L5, EdcSttusVO.java:L19-L34 (weekList: 년도별 엑셀용, 월별 미사용) | 목록 행(camelCase 키: edcTy, edcId, edcSj, edcBgnde, edcEndde 등 JSP L95-L104에서 사용) | DTO(키 유지) | 중 |
| @SessionAttributes(types=EdcSttusVO.class) | 애노테이션 | EdcSttusMonthController.java:L19 | 세션 저장 | 제거 | 하 |
| EgovMessageSource / EgovPropertyService | 주입(부모) | GenericController.java:L43-L50 | 이 프로그램 실사용 경로 미사용 | 제거 | 하 |
| EgovUserDetailsHelper | 간접(CommonVO) | CommonVO.java:L126 | suserId 초기화(미사용) | | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 휴일 조회 | com.tyli.cpms.cosy.restde.RestdeController(상속 ajaxListAll) | Y(사내) | 달력에 휴일 표시 (srchYy, srchMt) | 휴일 API (Restde 문서) | EdcSttusMonthList.jsp:L119-L134, RestdeController.java:L27-L33, RestdeMapper.xml:L5-L41 |
| 첨부파일 목록 | /file/fileList.do | Y | 계획/결과 팝업 상세에서 조회 | 공통 파일 API | blueit/cpms/WebContent/WEB-INF/jsp/cped/plan/EdcPlanPopupView.jsp, cped/result/EdcResultPopupView.jsp (fileList.do 포함 확인) |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | 공통 결정 | 미결 | |
| 월별/년도별 VO 공유 | 공유 유지 / 분리 | 분리 권장(확인 필요) | 월별은 srchYm·srchEdcTyArr, 년도별은 srchYy·srchEdcTy·weekList 사용 |

---

## 6. 데이터 접근 계층

### 6.1 DataSource
공통 dataSource 사용. 고유 사항 없음.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cped/sttusmonth/EdcSttusMonthMapper.xml | MyBatis 3 | EdcSttusMonthMapper | 1 (select) | DECODE, SUBSTR(x, 0, n), REPLACE, TO_CHAR/TO_DATE, 다중컬럼 IN `(1, T.EDC_TY) IN ((1,?),(1,?))` | 문법 유지(Oracle) 또는 CASE/표준 IN으로 정리, EgovMap→DTO | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/sttusmonth/EdcSttusMonthMapper.xml:L1-L60 |

SQL id별 상세

| SQL id | 문 유형 | 호출 경로 | 대상 테이블 | 파라미터 | Oracle 종속 문법 | `${}` | 출처 |
|---|---|---|---|---|---|---|---|
| list | SELECT, UNION ALL 인라인 뷰 (resultType EgovMap) | /cped/sttusmonth/ajaxListAll.do → GenericServiceImpl.list(entity) → mapper.list(entity) (정렬 sortString 있으면 PageBounds(Order)) | TB_CPED_PLAN(P), TB_CPED_RESULT(R) | srchSttusCdId, srchYm, srchEdcTyArr(String[]) | DECODE(#{srchSttusCdId},'001','COM_026_001','002','COM_026_002') L19, L38 / SUBSTR(A.PLAN_BGNDE, 0, 6) (Oracle은 0을 1로 처리) L22, L41 / REPLACE(#{srchYm},'-','') / TO_CHAR(TO_DATE(...)) L13-L14,L32-L33 / `(1, T.EDC_TY) IN ((1,#{item}),...)` foreach L48-L51 (Oracle IN 목록 1000개 제한 우회 관용구) / 배열 비어있으면 `T.EDC_TY IS NULL` → 0건 L53-L55 | 없음 | EdcSttusMonthMapper.xml:L5-L59 |

- 의심 결함(확인 필요): 결과(R) 월 조건이 `BETWEEN SUBSTR(A.RESULT_BGNDE,0,6) AND SUBSTR(A.RESULT_BGNDE,0,6)`로 시작일만 비교 (L41). 계획(P)은 BGNDE~ENDDE 비교(L22). 월을 넘는 교육결과는 시작월에만 표시됨. AS-IS 동작 유지 여부 결정 필요. 년도별 SQL에도 같은 패턴 존재(blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/sttusyear/EdcSttusYearMapper.xml:L96).
- `${}` 사용: 0건.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut execution(* com.tyli.cpms..*Impl.*(..)) | EdcSttusMonthServiceImpl (상속 list) | @Transactional(readOnly = true) | context-transaction.xml:L26,L37 |
| 클래스 애노테이션 | GenericServiceImpl @Transactional | 동일 | 일원화 | GenericServiceImpl.java:L26 |

### 6.4 ID 채번·기타
해당 없음 (조회 전용).

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cped/sttusmonth/*")` (EdcSttusMonthController.java:L18).

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| EdcSttusMonthController (list 오버라이드) | /cped/sttusmonth/list.do | GET/POST | String(Tiles 뷰) | tilessub/cped/sttusmonth/EdcSttusMonthList (모델 ivo, edcSttusVO만, 조회 없음) | 메뉴 진입 (CPW_070106_01) | 제거 (React 라우트) | 제거 | EdcSttusMonthController.java:L26-L34 |
| EdcSttusMonthController (list 오버라이드 공유) | /cped/sttusmonth/search.do | - | String(Tiles 뷰) | list.do와 동일(VO 초기화 안 함) | JSP 호출 없음 (리소스만 등록 CPW_070106_02) | 제거 | 제거 | GenericController.java:L143, INSERT_CPSOL_MENU.sql:L1492 |
| EdcSttusMonthController (상속 ajaxListAll) | /cped/sttusmonth/ajaxListAll.do | POST (goAjax, 동기, traditional 배열 전송) | ModelAndView(jsonView) | `{ list:[{edcTy, edcId, edcCrseId, edcPlanAt, edcYy, edcBgnde, edcEndde, edcSj}], edcSttusVO, ... }` (모델 전체 직렬화) | EdcSttusMonthList.jsp:L75-L117 (srchYm, srchSttusCdId='002', srchEdcTyArr) | GET /api/edc/status/monthly?ym=YYYYMM&status=002&types=P,R | 변경 | GenericController.java:L494-L505, blueit/cpms/WebContent/js/common.js:L546-L556 |
| GenericController 상속 (미사용) | listAll.do, searchAll.do, view.do, regist.do, modify.do, save.do, insert.do, update.do, updateSttus.do, delete.do, ajaxDuplChk.do, ajaxList.do, ajaxView.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxDelete.do, exceldown.do, exceldownJxls.do, exceldownJsp.do | - | - | view/쓰기 계열은 XML SQL 없음 → 실패 | 호출 없음 | 제공하지 않음 | 제거 | GenericController.java:L174-L755 |
| (호출) RestdeController 상속 ajaxListAll | /cosy/restde/ajaxListAll.do | POST | jsonView | 휴일 목록 {restdeDe, restdeNm} | EdcSttusMonthList.jsp:L119-L134 (srchYy, srchMt) | GET /api/holidays?year=&month= (Restde 문서) | 변경(타 문서) | RestdeController.java:L27-L29 |
| (팝업) EdcPlanController | /cped/plan/popup/view.do | POST(goPopupPost) | String(tilespopup) | 교육계획 팝업 상세 (첨부 포함) | EdcSttusMonthList.jsp:L43-L46 (edcPlanId) | EdcPlan 문서 | 변경(타 문서) | blueit/cpms/src/main/java/com/tyli/cpms/cped/plan/EdcPlanController.java:L70-L84 |
| (팝업) EdcResultController | /cped/result/popup/view.do | POST | String(tilespopup) | 교육결과 팝업 상세 — addViewReference에서 강사(listInst)·대상자·기안문 목록 조회 (EdcInst 의존) | EdcSttusMonthList.jsp:L47-L50 (edcResultId) | EdcResult 문서 | 변경(타 문서) | blueit/cpms/src/main/java/com/tyli/cpms/cped/result/EdcResultController.java:L43-L68 |

- EdcCrse*/EdcInst* 호출: 이 프로그램 소스에서 직접 호출 없음. 매핑서 기재는 팝업 상세(EdcPlan/EdcResult) 경유 의존으로 판단 (EdcResultController.java:L46 listInst). 정확한 호출 경로는 확인 필요.

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cped/sttusmonth/ajaxListAll.do | /api/edc/status/monthly |
| 요청 파라미터 | POST form + srchEdcTyArr 반복 파라미터(traditional) | GET query (types 다중값) |
| 응답 형식 | jsonView: ModelMap 전체(list + VO 객체 + 기타 모델) | `{ code, message, data: [...] }` 필요한 필드만 |
| 오류 응답 | 예외 삼킴 → list 없는 JSON | HTTP 오류 |
| 페이징 | 없음 (월 단위 전체) | 없음 |
| 날짜 형식 | 'YYYY-MM-DD' 문자열 (SQL) | 동일 유지 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 공통 | *.do | 공통 결정 | dispatcher-servlet.xml:L40 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | 배열 파라미터 바인딩 (공통) | 전체 | 표준 바인딩 | dispatcher-servlet.xml:L32 |
| @InitBinder DISALLOWED_FIELDS {} | InitBinder | 금지 필드 없음 | /cped/sttusmonth/* | DTO | EdcSttusMonthController.java:L36-L41 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| ajaxListAll: EgovBizException/Exception 로그 후 삼킴 → 정상 JSON(list 누락) | GenericController.java:L499-L503 | @RestControllerAdvice 오류 응답 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 엑셀 | 해당 없음 — exceldown 미오버라이드(부모는 빈 구현 GenericController.java:L697-L701), JSP 버튼 없음 | - | - |
| 첨부파일 | 이 프로그램 직접 없음. 팝업 상세(EdcPlan/EdcResult)에서 /file/fileList.do 조회 | - | 공통 파일 API (해당 문서) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 세션 의존 | @SessionAttributes(EdcSttusVO) 제거 |
| 동기 Ajax | AS-IS async:false (common.js:L554) → React 비동기 호출로 전환 |
| CSRF | GET 조회 전환 시 불필요 |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 권한 관리 | TB_COSY_RSC 정규식: list.do / search.do / ajaxListAll.do + 팝업 상세 2건이 CPW_070106 메뉴에 매핑 | TO-BE API 경로 재등록 | INSERT_CPSOL_MENU.sql:L1491-L1493, L2920-L2924, context-security.xml:L101-L134 |
| 휴일 API 권한 | /cosy/restde/ajaxListAll.do는 INSERT_CPSOL_MENU.sql에 리소스 등록 검색 결과 없음 → 미등록 URL 허용 여부에 의존 | 공통(인증 사용자) 허용 API로 명시 | 확인 필요 |
| 세션 사용자 조회 | 사용자 기준 필터 없음 (전체 교육 일정) | - | EdcSttusMonthMapper.xml |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건, 모든 파라미터 `#{}` 바인딩
- [ ] 과다 바인딩: DISALLOWED_FIELDS 빈 배열 (조회 전용, 영향 낮음) → DTO 화이트리스트
- [ ] jsonView가 모델 전체(VO 포함)를 직렬화 → 불필요 필드 노출. TO-BE 응답 DTO로 제한
- [ ] 미사용 상속 URL 노출 제거

---

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cped/sttusmonth 패키지 검색 결과 스케줄러 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 외부 호출 코드 없음 (검색 결과). 휴일은 내부 테이블(TB_COSY_RESTDE) 조회 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 업무 로그 | 예외만 StringUtil.exceptionMsg (GenericController.java:L500,L502) | SLF4J + 공통 예외 |
| 개인정보 접속기록 | 해당 없음 (개인정보 컬럼 미조회) | - |

## 12. 빌드·배포·운영 환경
공통 기준선과 동일. 고유 사항 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 월 이동 시 일정·휴일 2회 조회 응답 | AS-IS 이하 | 비교 측정 |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | EdcSttusMonthMapper.list — types {P}, {R}, {P,R}, 빈 배열(0건), status 001/002, 월 경계 | 결과 일치 |
| API 비교 테스트 | ajaxListAll.do JSON list vs TO-BE data | 건수·필드·정렬(EDC_BGNDE ASC) 일치 |
| 통합 테스트 | React 달력 + 휴일 + 팝업 상세 연동 | 시나리오 통과 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | EdcSttusMonthController의 GenericController 상속을 제거하고 월별 일정 조회 API 1개만 가진 @RestController로 재작성한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EdcSttusMonthServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | EdcSttusMonthMapper를 MyBatis @Mapper(list 1개)로 전환한다 | 5.1, 6.2 | TC-EGV-003 | |
| REQ-EGV-004 | resultType EgovMap을 DTO로 바꾸고 응답 키(edcTy, edcId, edcSj, edcBgnde, edcEndde 등)를 유지한다 | 5.1 | TC-EGV-004 | |
| REQ-EGV-005 | EdcSttusVO의 EgovMap 필드·EdcResultVO 상속 체인 대신 월별 검색 전용 DTO(ym, status, types)를 정의한다 | 5.1, 5.3 | TC-EGV-005 | |
| REQ-DAT-001 | SQL list를 이관하고 상태(001/002)·년월·교육구분 조합 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 교육구분 미선택 시 0건 반환(AS-IS `EDC_TY IS NULL`) 동작을 유지한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 교육결과 월 조건(RESULT_BGNDE만 비교) 결함 여부를 업무 확인 후 유지 또는 수정한다 | 6.2, 15.2 | TC-DAT-003 | |
| REQ-DAT-004 | 서비스 트랜잭션을 readOnly로 일원화한다 | 6.3 | TC-DAT-004 | |
| REQ-WEB-001 | GET /api/edc/status/monthly?ym&status&types API를 제공한다 (AS-IS ajaxListAll.do 대체) | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 화면 진입용 list.do/search.do는 React 라우트로 대체하고 백엔드 URL은 제공하지 않는다 | 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 미사용 상속 URL 21개를 제공하지 않는다 | 7.1 | TC-WEB-003 | |
| REQ-WEB-004 | 응답은 필요한 필드만 담은 DTO로 반환한다 (jsonView 모델 전체 직렬화 제거) | 7.2, 8.2 | TC-WEB-004 | |
| REQ-WEB-005 | 휴일(Restde)·계획/결과 팝업 상세 API와의 연동 계약(파라미터 edcPlanId/edcResultId, srchYy/srchMt)을 유지한다 | 7.1 | TC-WEB-005 | |
| REQ-WEB-006 | @SessionAttributes(EdcSttusVO)를 제거한다 | 7.6 | TC-WEB-006 | |
| REQ-SEC-001 | URL 권한(CPW_070106_01~03, 팝업 상세 2건)을 TO-BE API로 재등록한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 휴일 API의 권한 정책(인증 사용자 공통 허용 여부)을 명시적으로 정의한다 | 8.1 | TC-SEC-002 | |
| REQ-LOG-001 | 예외를 삼키지 않고 오류 응답을 반환한다 | 7.4 | TC-LOG-001 | |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 결과(R) 월 조건 결함을 수정하면 AS-IS와 화면 결과가 달라짐 | 중 | 중 | 업무 확인 후 결정, 비교 테스트에 예외 명시 | |
| RSK-002 | 월별/년도별 VO 공유로 한쪽 변경이 다른 쪽에 영향 | 하 | 중 | DTO 분리 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | EdcSttusMonthMapper.xml:L41 결과 월 조건(시작일만 비교) 의도 여부 | 6.2 | 업무 담당 | | 미결 | |
| 2 | srchSttusCdId '002' 화면 고정 의미(완료) 및 '001' 사용처 | 1.4 | 업무 담당 | | 미결 | |
| 3 | /cosy/restde/ajaxListAll.do 권한 미등록 상태의 접근 정책 | 8.1 | 공통/보안 | | 미결 | |
| 4 | EdcCrse*/EdcInst* 호출 경로(팝업 경유 외 직접 호출 여부) | 7.1 | 분석팀 | | 미결 | |

---

## 부록 A. 전환 매핑 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController.ajaxListAll + jsonView | @GetMapping + 응답 DTO |
| list.do 화면(Tiles) | React 라우트 |
| EgovMap | DTO |
| DECODE / SUBSTR(x,0,n) | 유지(Oracle) 또는 CASE / SUBSTR(x,1,n) 정리 |
| goAjax 동기 POST | 비동기 GET |

## 부록 B. 소스 분석 체크리스트 결과

- [x] extends GenericController / GenericServiceImpl / GenericMapper — 각 1
- [x] `${` 검색: 0건
- [x] DB 종속 문법: DECODE, SUBSTR(0), REPLACE, TO_CHAR/TO_DATE, 다중컬럼 IN
- [x] jsonView 반환: ajaxListAll
- [x] 배치·연계: 없음
