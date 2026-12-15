# EdcPlan 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 77 | CPW_070103 | 준법활동 관리(관리부서) > 교육관리 > 교육계획 관리 | /cped/plan/list.do | 첨부파일 | 진입: EdcPlanController / EdcPlanService / EdcPlanServiceImpl / EdcPlanMapper, 호출: EdcCrse* |

호출(의존) 관계:

| 구분 | 대상 | 내용 | 출처 |
|---|---|---|---|
| 이 프로그램 → EdcCrse | 교육과정 선택 팝업 | 등록 화면에서 `/cped/crse/popup/list.do` 호출 (상세는 EdcCrse_pgm_request.md) | blueit/cpms/WebContent/WEB-INF/jsp/cped/plan/EdcPlanRegist.jsp:L94 |
| 이 프로그램 → EdcCrse | VO 상속 | EdcPlanVO extends EdcCrseVO (과정 필드·차수 필드 공유) | blueit/cpms/src/main/java/com/tyli/cpms/cped/plan/EdcPlanVO.java:L3-5 |
| EdcResult → 이 프로그램 | 교육계획 선택 팝업 | 교육결과 등록 화면에서 `/cped/plan/popup/list.do` 호출 | blueit/cpms/WebContent/WEB-INF/jsp/cped/result/EdcResultRegist.jsp:L334-336 |
| 교육현황(월/연) → 이 프로그램 | 계획 상세 팝업 | `/cped/plan/popup/view.do` 호출 | blueit/cpms/WebContent/WEB-INF/jsp/cped/sttusmonth/EdcSttusMonthList.jsp:L45, blueit/cpms/WebContent/WEB-INF/jsp/cped/sttusyear/EdcSttusYearList.jsp:L137 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인` |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상 · 중 · 하 |
| 난이도 | 상 · 중 · 하 |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 준법활동 관리(관리부서) > 교육관리 > 교육계획 관리 (CPW_070103) / 프로그램: EdcPlan (EdcPlanController, EdcPlanService, EdcPlanServiceImpl, EdcPlanMapper, EdcPlanVO, EdcPlanMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 5개(List, View, Regist, PopupList, PopupView)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | EdcPlanController(128줄), EdcPlanService(14줄), EdcPlanServiceImpl(60줄), EdcPlanMapper(19줄), EdcPlanVO(124줄), EdcPlanMapper.xml(147줄, SQL 8개 + selectKey 1개), 엑셀 다운로드, GW문서 근거 연결(TB_CPED_PLAN_GWDOC) |
| 제외 범위 | 교육과정(EdcCrse) 자체, 공통 베이스, 첨부파일·엑셀 공통 유틸(ExcelUtil), GW문서 공통(cosy/gwdoc) |
| 전환 원칙 | 업무 로직(임시저장/확정 상태, 확정 계획만 선택 팝업 노출, GW문서 근거 저장) 유지 |
| 전제 조건 | DB 스키마(TB_CPED_PLAN, TB_CPED_PLAN_GWDOC) 변경 없음 |
| 제약 사항 | 교육결과·교육현황 화면이 이 프로그램의 팝업 API를 호출하므로 함께 제공 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현행 eGovFrame CPMS / 전환 후 Spring Boot CPMS |
| 교육계획(PLAN) | 연도·과정별 교육 계획. 차수(PLAN_ODR), 기간(PLAN_BGNDE~PLAN_ENDDE), 인원(PLAN_NMPR) |
| 계획상태 COM_026 | COM_026_001 임시저장, COM_026_002 확정 (버튼 라벨 common.btn.tmpr / common.btn.dcsn 기준, EdcPlanRegist.jsp:L80-81) |
| GW문서 | 그룹웨어 문서(TB_COCM_GWDOC). 계획의 근거 문서로 연결 |
| REPORT_AT | 해당 계획으로 교육결과가 등록됐는지 여부 (TB_CPED_RESULT 존재 시 Y) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 | 변경 | 공통 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cped/plan/EdcPlanController.java:L7-8, blueit/cpms/src/main/java/com/tyli/cpms/cped/plan/EdcPlanServiceImpl.java:L5 |
| 퍼시스턴스 | MyBatis + paginator | MyBatis 3.5+ starter | 변경 | |
| 엑셀 | Apache POI XSSF (ExcelUtil) | POI 최신 (SXSSF 검토) | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L50-54 |
| 뷰 | JSP + Tiles3 | 제거 | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 / 세션 | WAR 1개, WAS 세션 60분 (공통) |
| 이 프로그램의 세션 사용 | @SessionAttributes(types=EdcPlanVO.class) (EdcPlanController.java:L28) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cped.plan | 교육계획 관리 | 5 | blueit/cpms/src/main/java/com/tyli/cpms/cped/plan/ |
| com.tyli.cpms.cped.crse | 교육과정 (VO 상속, 팝업) | - | 의존 |
| com.tyli.cpms.cosy.generic | 공통 베이스 | 3 | |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 345줄 | |
| Controller 수 / URL 수 | 1 / 직접 선언 3개(popup/list, popup/search, popup/view) + 오버라이드 3개(exceldown, ajaxView, addReference/addViewReference 훅) + 상속 URL 28개 | 화면 실사용 URL 13개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 8 (select 3, insert 2, update 1, delete 2) + selectKey 1 | MyBatis |
| JSP 수 | 5 | EdcPlanList, EdcPlanView, EdcPlanRegist, EdcPlanPopupList, EdcPlanPopupView |
| 배치 / 외부 라이브러리 | 0 / 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | EdcPlanController.java:L23-24 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap (listGwdoc/insertGwdoc 파라미터·결과) | MyBatis @Mapper, DTO | Boot 관리 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cped/plan/EdcPlanMapper.java:L8-19 |
| 3 | mybatis-paginator | 미확인 | PageBounds | PageHelper/직접 페이징 | 최신 | 대체 | EdcPlanController.java:L57-58 |
| 4 | Apache POI (ExcelUtil 경유) | 미확인 | 엑셀 다운로드 | POI 최신 | 최신 | 변경 | ExcelUtil.java:L164-165 |
| 5 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |
| 6 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cped/plan/EdcPlan.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |
| Apache POI | 미확인 | 버전 미확인 (구버전 CVE 가능) | 최신 POI | ExcelUtil.java:L50-54 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램 import 중 비공개 jar 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련 항목)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | CharacterEncodingFilter / com.tyli.com.cmm.filter.HTMLTagFilter | UTF-8, XSS 치환 (계획 제목·내용) | Boot 기본 / 출력 이스케이프 | blueit/cpms/WebContent/WEB-INF/web.xml:L31, L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | blueit/cpms/WebContent/WEB-INF/web.xml:L81 |
| Filter | springSecurityFilterChain | | /* | SecurityFilterChain | blueit/cpms/WebContent/WEB-INF/web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 항목)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | EdcPlanMapper | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml:L6-17 |
| sql-mapper-config.xml | EgovMap alias, OffsetLimitInterceptor(OracleDialect) | 결과·페이징 | DTO, 페이징 교체 | 대체 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L11, L16-17 |
| context-transaction.xml | tx:advice + *Impl 포인트컷 | EdcPlanServiceImpl (insert/update/delete + GW문서) | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| context-excel.xml | (ExcelUtil 관련 설정으로 보임, 확인 필요) | 엑셀 | Bean 설정 | 변경 | 공통 기준선 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, CustomInterceptor | 뷰·JSON·로그 | 제거 / Interceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L40, L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | edcplan.info, edcplan.planSj, edc.edcYy, edc.odr, edc.edcPd, edc.sttusCdId, edccrse.crseNm | (라벨) | 팝업 제목·엑셀 헤더 | messages.properties | EdcPlanController.java:L66, L95-106 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<EdcPlanVO, EdcPlanService> | 상속 + 훅 오버라이드 | EdcPlanController.java:L29, addReference L35-40, addViewReference L42-46, exceldown L87-112, ajaxView L114-120 | 상속 URL 28개 + 템플릿 메서드 훅(addReference/addViewReference) | 상속 제거, 훅 로직(현재 연도 기본값, GW문서 목록)은 서비스/API에 명시 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 + 오버라이드 | EdcPlanServiceImpl.java:L15, insert L25-30, update L32-37, delete L39-43 | super.insert/update/delete(첨부파일·결재) + GW문서 처리 | 상속 제거, 첨부파일 공통 서비스 조합 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | EdcPlanMapper.java:L9, L12-13 | 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 파라미터·결과 | EdcPlanMapper.java:L15-17, EdcPlanServiceImpl.java:L47-55, EdcPlanMapper.xml:L5, L119 | GW문서 목록·저장, 계획 목록 | DTO (PlanGwdoc) | 하 |
| EgovMessageSource | 주입(부모) | EdcPlanController.java:L66, L83, L95-106 | 팝업 제목, 엑셀 헤더 | MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | EdcPlanController.java:L60-64, L77-81 | 예외 삼킴 | 업무 예외 + @RestControllerAdvice | 하 |
| PageBounds / PageList | 사용 | EdcPlanController.java:L57-58 | 팝업 페이징 | 페이징 DTO | 하 |
| ExcelUtil (사내, 부모 @Resource) | 주입 | EdcPlanController.java:L111, GenericController.java:L52-53 | 엑셀 생성 | POI 기반 엑셀 서비스 | 중 |
| EgovUserDetailsHelper | 간접(CommonVO.suserId) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L37-44 | 등록·수정자 ID | SecurityContextHolder | 중 |
| EgovIdGnrService | 간접(첨부파일) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileServiceImpl.java:L32-33, L82 | UNITY_ID | 공통 파일 | 중 |
| DateUtil.getNowYear (사내) | 정적 호출 | EdcPlanController.java:L38, L54 | 기본 조회 연도 | java.time | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file | Y | 등록 fileUpload.do, 상세·팝업상세 fileList.do | 공통 파일 API | blueit/cpms/WebContent/WEB-INF/jsp/cped/plan/EdcPlanRegist.jsp:L70, EdcPlanView.jsp:L46, EdcPlanPopupView.jsp:L39 |
| 공통코드 | ct:comm (COM_026 계획상태) | Y | 목록 검색조건 | 공통코드 API | blueit/cpms/WebContent/WEB-INF/jsp/cped/plan/EdcPlanList.jsp:L19 |
| GW문서 | TB_COCM_GWDOC, 공통 팝업 goGwdocPopup(/cosy/gwdoc/list.do) | Y | 서버는 docIdArr 저장 지원. **plan JSP에서 docIdArr·goGwdocPopup·glist 사용 없음** → 화면 미사용으로 보임 (확인 필요) | 요건 확인 후 유지/제거 | EdcPlanServiceImpl.java:L46-58, blueit/cpms/WebContent/js/common.js:L1976-1990 |
| 결재 | SanctnService | Y | GenericServiceImpl이 무조건 호출 | 필요 여부 확인 필요 | GenericServiceImpl.java:L113-117, L144 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (공통) | |
| VO 상속(EdcPlanVO extends EdcCrseVO) | 유지 / DTO 분리 | DTO 분리 권장 | 과정 필드(edcPlanCnt 등) 불필요하게 노출 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI/DBCP (공통) | 공통 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cped/plan/EdcPlanMapper.xml | MyBatis | EdcPlanMapper | 8 (+selectKey 1) | NVL, SYSDATE, TO_CHAR, TO_DATE, REPLACE, TO_NUMBER/SUBSTR, `\|\|`, CASE+COUNT 서브쿼리 | EgovMap→DTO, 채번 변경, 날짜 변환 위치 결정 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/plan/EdcPlanMapper.xml |

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` 사용 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPED_PLAN A, TB_CPED_CRSE B, TB_COSY_CODE C, TB_COSY_PSN_USER D, 서브쿼리 TB_CPED_RESULT | list/search.do, popup/*.do, exceldown.do(전체) | TO_CHAR(TO_DATE(PLAN_BGNDE,'YYYYMMDD'),'YYYY-MM-DD'), TO_CHAR(UPD_DT,...), `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` | 없음 | 조건 srchTy(sj/cn/rgs), srchPlanSttusCdId, srchEdcPlanYy. REPORT_AT(결과 등록 여부). **L21 `TO_CHAR(A.UPD_DT,'YYYY-MM-MM') AS UPD_DE` 포맷 오타(월이 두 번)** — 사용처 확인 필요 | EdcPlanMapper.xml:L5-51 |
| view | select (EdcPlanVO) | TB_CPED_PLAN, TB_CPED_CRSE, TB_COSY_CODE, TB_COSY_PSN_USER | view/modify.do, popup/view.do, ajaxView.do | TO_CHAR/TO_DATE | 없음 | | EdcPlanMapper.xml:L53-79 |
| insert (selectKey) | selectKey BEFORE | TB_CPED_PLAN | insert.do | `'PGI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(EDC_PLAN_ID,5))),0)+1)` | 없음 | MAX+1 채번 | EdcPlanMapper.xml:L82-84 |
| insert | insert | TB_CPED_PLAN | insert.do | NVL(#{edcPlanYy}, TO_CHAR(SYSDATE,'YYYY')), REPLACE(#{planBgnde},'-',''), NVL(#{planOdr},0), SYSDATE | 없음 | 날짜 'YYYY-MM-DD' → 'YYYYMMDD' 문자열 저장 | EdcPlanMapper.xml:L81-94 |
| update | update | TB_CPED_PLAN | update.do | 위와 동일 | 없음 | 상태(PLAN_STTUS_CD_ID) 포함 수정 | EdcPlanMapper.xml:L96-111 |
| delete | delete | TB_CPED_PLAN | delete.do | - | 없음 | 물리 삭제, 결과 참조 체크 없음 | EdcPlanMapper.xml:L113-116 |
| listGwdoc | select (EgovMap) | TB_CPED_PLAN, TB_CPED_PLAN_GWDOC(LEFT), TB_COCM_GWDOC(INNER) | addViewReference(view/modify/popup view/ajaxView), ajaxView 오버라이드 | - | 없음 | LEFT OUTER JOIN 뒤 INNER JOIN이라 사실상 내부조인. ajaxView에서 같은 쿼리 2회 실행(docList + super→addViewReference glist) | EdcPlanMapper.xml:L119-133, EdcPlanController.java:L44, L117 |
| insertGwdoc | insert | TB_CPED_PLAN_GWDOC | comSave (insert/update) | - | 없음 | docIdArr 반복 | EdcPlanMapper.xml:L135-141 |
| deleteGwdoc | delete | TB_CPED_PLAN_GWDOC | update/delete | - | 없음 | 전체 삭제 후 재삽입 | EdcPlanMapper.xml:L143-146 |

- Mapper 인터페이스의 GW문서 메서드 파라미터명이 `edcResultId`로 잘못 복사돼 있음(EdcPlanMapper.java:L15, L19, EdcPlanService.java:L12). 단일 파라미터라 #{edcPlanId}로 동작하지만 TO-BE에서 정리.
- GenericMapper에 있으나 XML에 없는 id: `save`, `duplchk`, `updateSttus` → 해당 상속 URL 호출 시 오류.
- **SQL Injection 위험 (`${}`)**: 0건.
- **잠재 위험 (확인 필요)**: 목록·팝업 헤더 정렬 `orderNm`(EdcPlanList.jsp:L58-64, EdcPlanPopupList.jsp:L51 `orderNm="REPORT_AT"`)으로 컬럼명이 클라이언트에서 orderSegment로 전달 → getSortString() → PageBounds ORDER BY (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L175-177, L225-241, blueit/cpms/WebContent/js/common.js:L54-90). 엑셀 다운로드도 service.list(entity)에서 sortString이 있으면 PageBounds(Order)로 정렬 (GenericServiceImpl.java:L63-77). 페이징 플러그인 소스 부재로 이스케이프 여부 확인 불가.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, execution(* com.tyli.cpms..*Impl.*(..)) | EdcPlanServiceImpl 전체: listGwdoc, insert, update, delete, comSave(public이라 포인트컷 대상) | @Transactional, 조회 readOnly | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| 어노테이션 | GenericServiceImpl @Transactional | 중복 | 통일 | GenericServiceImpl.java:L26 |
| insert 흐름 | super.insert(첨부파일 저장 → 결재ID → TB_CPED_PLAN insert → 결재) → comSave(GW문서 insert) | 한 트랜잭션 | 동일 | EdcPlanServiceImpl.java:L25-30 |
| update 흐름 | deleteGwdoc → comSave → super.update(첨부파일·결재·update) | 한 트랜잭션, GW문서 전체 삭제 후 재삽입 | 동일(또는 차이 반영) | EdcPlanServiceImpl.java:L32-37 |
| delete 흐름 | deleteGwdoc → super.delete(첨부파일 삭제·결재 삭제·TB_CPED_PLAN delete) | 한 트랜잭션, 파일 삭제는 롤백 불가 | 파일 삭제를 커밋 후로 | EdcPlanServiceImpl.java:L39-43, GenericServiceImpl.java:L142-146 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 교육계획 ID (EDC_PLAN_ID) | selectKey `'PGI_' \|\| MAX+1` | TB_CPED_PLAN | 시퀀스 등, 'PGI_n' 형식 유지 (EdcPlanMapper.xml:L82-84) |
| 계획 차수 (PLAN_ODR) | 화면에서 교육과정 팝업의 MAX_PLAN_ODR(연도·과정별 MAX+1)을 받아 입력, 사용자가 수정 가능 | TB_CPED_PLAN | 동일. 중복 차수 허용 여부 확인 필요 (blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/crse/EdcCrseMapper.xml:L17) |
| 날짜 저장 형식 | 'YYYYMMDD' 문자열(REPLACE로 '-' 제거), 조회 시 TO_DATE→TO_CHAR | TB_CPED_PLAN.PLAN_BGNDE/ENDDE | DTO에서 LocalDate ↔ 'yyyyMMdd' 변환 또는 SQL 유지 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cped/plan/*")` (EdcPlanController.java:L27). 뷰: `tilessub/cped/plan/EdcPlan{List|View|Regist}`, 팝업 `tilespopup/cped/plan/EdcPlanPopup{List|View}`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| EdcPlanController (상속 list + addReference 오버라이드) | /cped/plan/list.do | GET/POST | String (뷰) | tilessub/cped/plan/EdcPlanList (기본 조회연도 = 현재 연도) | 메뉴 진입, EdcPlanRegist.jsp:L79 | GET /api/cped/plans?yy=(기본 현재연도)&sttus&srchTy&srchWrd&page&size&sort | 변경 | GenericController.java:L143-164, EdcPlanController.java:L35-40 |
| EdcPlanController (상속 search) | /cped/plan/search.do | GET/POST | String (뷰) | 동일 | EdcPlanList.jsp:L35, EdcPlanView.jsp:L56 | 위와 동일 | 변경 | GenericController.java:L143 |
| EdcPlanController (상속 view + addViewReference) | /cped/plan/view.do | GET/POST | String (뷰) | tilessub/cped/plan/EdcPlanView (model: edcPlanVO, glist) | EdcPlanList.jsp:L89, 저장 후 리다이렉트 | GET /api/cped/plans/{edcPlanId} (GW문서 목록 포함) | 변경 | GenericController.java:L203-218, EdcPlanController.java:L42-46 |
| EdcPlanController (상속 regist + addReference) | /cped/plan/regist.do | GET/POST | String (뷰) | tilessub/cped/plan/EdcPlanRegist | EdcPlanList.jsp:L41, EdcPlanView.jsp:L57 | 제거 (React 라우팅) | 제거 | GenericController.java:L228 |
| EdcPlanController (상속 modify) | /cped/plan/modify.do | GET/POST | String (뷰) | tilessub/cped/plan/EdcPlanRegist | EdcPlanView.jsp:L59 (확정 상태 아닐 때만 버튼 노출, L58) | 상세 API 재사용 | 제거 | GenericController.java:L246 |
| EdcPlanController (상속 insert → 서비스 오버라이드) | /cped/plan/insert.do | POST | ModelAndView (RedirectView) | redirect /cped/plan/view.do + Flash | EdcPlanRegist.jsp:L125 (registFlag=insert, fn_save가 planSttusCdId 설정 L111-112) | POST /api/cped/plans (상태: 임시/확정) | 변경 | GenericController.java:L308-332, EdcPlanServiceImpl.java:L25-30 |
| EdcPlanController (상속 update → 서비스 오버라이드) | /cped/plan/update.do | POST | ModelAndView (RedirectView) | redirect view.do | EdcPlanRegist.jsp:L125 | PUT /api/cped/plans/{id} (확정 건 수정 금지 서버 검증) | 변경 | GenericController.java:L343-367, EdcPlanServiceImpl.java:L32-37 |
| EdcPlanController (상속 delete → 서비스 오버라이드) | /cped/plan/delete.do | POST | ModelAndView (RedirectView) | redirect list.do | EdcPlanView.jsp:L60 (확정 아닐 때만 노출) | DELETE /api/cped/plans/{id} (확정 건 삭제 금지 서버 검증) | 변경 | GenericController.java:L407-424, EdcPlanServiceImpl.java:L39-43 |
| EdcPlanController (**오버라이드** exceldown) | /cped/plan/exceldown.do | GET/POST | void (Response 직접 출력) | xlsx (컬럼: 연도, 과정명, 차수, 제목, 기간 시작, 기간 종료, 상태). FILE_NAME 미지정 → 기본 "Book.xlsx" | EdcPlanList.jsp:L42 | GET /api/cped/plans/excel (검색조건 동일, 파일명 지정) | 변경 | EdcPlanController.java:L87-112, ExcelUtil.java:L164-165 |
| EdcPlanController (**추가**) | /cped/plan/popup/list.do | GET/POST | String (뷰) | tilespopup/cped/plan/EdcPlanPopupList (확정 COM_026_002만, 현재 연도, pageUnit 10) | EdcResultRegist.jsp:L335 | GET /api/cped/plans/selectable?yy&page&size (sttus=확정 고정, reportAt 포함) | 변경 | EdcPlanController.java:L48-68 |
| EdcPlanController (**추가**) | /cped/plan/popup/search.do | GET/POST | String (뷰) | 동일 | EdcPlanPopupList.jsp:L29 | 위와 동일 | 변경 | EdcPlanController.java:L48 |
| EdcPlanController (**오버라이드** ajaxView) | /cped/plan/ajaxView.do | POST (goAjax) | ModelAndView (jsonView) | JSON {vo, docList, glist, …모델 전체} — 팝업에서 선택한 계획을 opener.fn_setEdcPlan(vo)로 교육결과 화면에 전달 | EdcPlanPopupList.jsp:L80 | GET /api/cped/plans/{id} 재사용 | 변경 | EdcPlanController.java:L114-120, GenericController.java:L515-526 |
| EdcPlanController (**추가**) | /cped/plan/popup/view.do | GET/POST | String (뷰) | tilespopup/cped/plan/EdcPlanPopupView (model: ivo, edcPlanVO, glist, POPUP_TITLE) | EdcSttusMonthList.jsp:L45, EdcSttusYearList.jsp:L137 (교육현황 화면) | GET /api/cped/plans/{id} 재사용 | 변경 | EdcPlanController.java:L70-85 |

- 공통 include: /goPagination.do (EdcPlanList.jsp:L81, EdcPlanPopupList.jsp:L67), /file/fileUpload.do (EdcPlanRegist.jsp:L70), /file/fileList.do (EdcPlanView.jsp:L46, EdcPlanPopupView.jsp:L39).
- 호출 프로그램: 교육과정 선택 팝업 /cped/crse/popup/list.do (EdcPlanRegist.jsp:L94) — EdcCrse 문서 7.1 참조.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cped/plan/listAll.do, searchAll.do | 전체 목록 | | 제거 |
| /cped/plan/save.do, ajaxSave.do | save | XML에 `save` 없음 | 제거 |
| /cped/plan/updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | XML에 없음 | 제거 |
| /cped/plan/ajaxDuplChk.do | 중복 체크 | XML에 없음 | 제거 |
| /cped/plan/ajaxList.do, ajaxListAll.do | JSON 목록 | | 제거 |
| /cped/plan/ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON 저장/삭제 | 서비스 오버라이드(GW문서)를 타므로 동작은 함. 화면의 확정 건 버튼 숨김을 우회 가능 | 제거, **즉시 차단 권장** |
| /cped/plan/exceldownJxls.do, exceldownJsp.do | 엑셀 | 미사용 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cped/plan/{동작}.do | /api/cped/plans |
| 요청 파라미터 | @ModelAttribute EdcPlanVO(EdcCrseVO·CommonVO 상속), docIdArr 배열 | JSON DTO (docIds 리스트) |
| 응답 형식 | JSP / RedirectView / jsonView(모델 전체) | 공통 응답 { code, message, data } |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds | page, size, totalCount |
| 날짜 형식 | 화면 'YYYY-MM-DD' ↔ DB 'YYYYMMDD' | API는 'YYYY-MM-DD'(ISO) |
| 기존 URL 호환 | | 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | URI 로깅, 메뉴 세션, 시스템 로그, 공통 모델 | *.do | Interceptor/AOP | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L94-160, L169-215 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | 배열 파라미터 바인딩(docIdArr 등) | 전체 | JSON 배열 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L31-32 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 금지 필드 없음 | 이 Controller | DTO로 제한 | EdcPlanController.java:L122-127 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice |
| Controller try/catch 삼킴 | popupList/popubView에서 예외 시 빈 화면 (EdcPlanController.java:L60-64, L77-81) | 예외 전파 |
| exceldown | try/catch 없음 → BaseException 시 오류 JSP | 엑셀 API 오류 응답 정의 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부파일 업로드 | Regist `/file/fileUpload.do` import, 저장 시 super.insert/update → fileService.comFile("S") | 공통 파일 모듈 (확인 필요) | 공통 파일 API (EdcPlanRegist.jsp:L70) |
| 첨부파일 조회 | View·PopupView `/file/fileList.do` import | - | 공통 파일 API |
| 첨부파일 삭제 | super.delete → comFile("D") | - | 공통 파일 삭제 연계 |
| 엑셀 다운로드 | exceldown 오버라이드 → excelUtil.excelDownload(LIST_TITLE, ROW_LIST=service.list(entity) 전체, CELL_MAP_KEY 7개, TEXT_ALIGN) — Apache POI XSSF, 파일명 기본 Book.xlsx | 행 수 제한 없음 (전체 조회) | POI 최신 + SXSSF 스트리밍, 파일명 "교육계획" 지정, 최대 행 수 정책 (EdcPlanController.java:L87-112, ExcelUtil.java:L164-165) |
| 엑셀 업로드 | 해당 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거 |
| 팝업 → 부모 화면 전달 | opener.fn_setEdcPlan(vo) 방식은 React 모달 + 콜백으로 대체 (EdcPlanPopupList.jsp:L76-88) |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security (공통) | blueit/cpms/src/main/resources/spring/context-security.xml:L28-99 |
| URL 권한 | DB 기반(TB_COSY_RSC 등, regex). /cped/plan/* 등록 여부 확인 필요. 교육결과(popup/list, ajaxView)·교육현황(popup/view) 권한자도 호출함 | /api/cped/plans/** 권한 매핑 | context-security.xml:L93, L102-136 |
| 세션 사용자 조회 | CommonVO.suserId = CommonUtil.getUserId() → #{suserId} | 서버 주입 | CommonVO.java:L126, CommonUtil.java:L37-44, EdcPlanMapper.xml:L91, L108 |
| 사용자 ID 위조 가능성 | setSuserId public + 금지 필드 없음 (확인 필요) | DTO에서 제외 | CommonVO.java:L581-583, EdcPlanController.java:L122-127 |
| 상태 기반 권한 | 확정(COM_026_002) 계획의 수정·삭제 금지가 **JSP 버튼 숨김으로만** 구현됨. update.do/delete.do 서버 측 상태 검증 없음 | 서비스에서 확정 건 수정·삭제 차단 | EdcPlanView.jsp:L58, EdcPlanServiceImpl.java:L32-43 |
| 참조 무결성 | 교육결과(TB_CPED_RESULT.EDC_PLAN_ID)가 참조하는 계획도 삭제 가능 (서버 체크 없음). 확정 건만 결과에서 선택되므로 화면상으로는 막혀 있음 | 결과 참조 시 삭제 차단 | EdcPlanMapper.xml:L24-27, L113-116 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터(orderNm→orderSegment) 경로 확인 필요 (6.2)
- [ ] 확정 건 수정·삭제 서버 검증 부재 (8.1)
- [ ] ajaxInsert/ajaxUpdate/ajaxDelete 상속 URL 노출 (7.1 B)
- [ ] 등록자 ID 위조 (8.1)
- [ ] 엑셀 다운로드 전체 건 조회 — 대량 데이터 시 메모리 (7.5)
- [ ] CSRF / HTTP 메서드 제한

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cped/plan 패키지에 스케줄러·배치 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cped/plan/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| GW문서 참조 | 그룹웨어 문서(TB_COCM_GWDOC) | 조회(DB) | DB 테이블 참조 (DOC_URL 링크) | listGwdoc SQL 조인 | 실시간 | 동일 (DB 참조, 직접 연계 아님) | EdcPlanMapper.xml:L119-133. 그룹웨어와의 실제 연계(문서 적재)는 공통 프로그램 소관, 이 프로그램에서 외부 호출 코드 없음 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (EdcPlanController.java:L61, L63, L78, L80) | SLF4J |
| 접속·감사 로그 | CustomInterceptor SysLog (엑셀 다운로드 포함 여부는 getUrls 매핑 확인 필요) | 이관 (CustomInterceptor.java:L127-160) |
| 개인정보 접속기록 | 해당 없음으로 보임 (계획 정보) | - |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR (공통) | 공통 문서 따름 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 교육계획 목록 API 응답 시간 (행마다 REPORT_AT 서브쿼리) | AS-IS 이하 | 비교 테스트 |
| NF-002 | 성능 | 엑셀 다운로드 메모리 사용 | 대량(예: 1만 건) 시 OOM 없음 | 부하 테스트 |
| NF-003 | 정합성 | EDC_PLAN_ID 동시 채번 중복 없음 | 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | EdcPlanService(등록·수정·삭제 + GW문서, 확정 건 차단), Mapper | 주요 분기 |
| API 비교 테스트 | 목록·상세·선택 팝업·엑셀 결과 비교 | 데이터 일치 |
| SQL 결과 비교 | 8개 SQL | 100% 일치 |
| 통합 테스트 | React 교육계획 화면, 교육결과 화면의 계획 선택, 교육현황 화면의 계획 상세 팝업 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | EdcPlanController의 GenericController 상속과 훅 오버라이드(addReference/addViewReference)를 제거하고 기본 연도·GW문서 조회 로직을 명시적 API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EdcPlanServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 첨부파일 처리를 공통 서비스 조합으로 호출한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | egovMessageSource(팝업 제목·엑셀 헤더 메시지 키)를 Spring MessageSource로 바꾼다 | 5.1, 4.3 | TC-EGV-003 | |
| REQ-EGV-004 | BaseException/EgovBizException을 업무 예외로 대체하고 예외 삼킴을 없앤다 | 5.1, 7.4 | TC-EGV-004 | |
| REQ-EGV-005 | egov @Mapper·EgovMap(listGwdoc 결과, insertGwdoc 파라미터)을 MyBatis 표준 @Mapper와 DTO로 대체한다 | 5.1, 6.2 | TC-EGV-005 | |
| REQ-EGV-006 | EdcPlanVO의 EdcCrseVO 상속을 DTO 분리로 바꾼다 | 5.3 | TC-EGV-006 | |
| REQ-DAT-001 | EdcPlanMapper.xml SQL 8개(list, view, insert, update, delete, listGwdoc, insertGwdoc, deleteGwdoc)를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | EDC_PLAN_ID 채번을 동시성이 보장되는 방식으로 바꾸고 'PGI_n' 형식을 유지한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 계획 등록·수정·삭제와 GW문서 근거(TB_CPED_PLAN_GWDOC) 저장·삭제, 첨부파일 처리를 한 트랜잭션으로 처리한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 기간(PLAN_BGNDE/ENDDE)은 DB에 'YYYYMMDD'로 저장하고 API는 'YYYY-MM-DD'로 주고받는다 | 6.4 | TC-DAT-004 | |
| REQ-DAT-005 | PageBounds 페이징을 TO-BE 페이징으로 바꾸고 결과가 같아야 한다 | 6.2 | TC-DAT-005 | |
| REQ-DAT-006 | list SQL의 UPD_DE 포맷 오타('YYYY-MM-MM')는 사용처 확인 후 수정 또는 제거한다 | 6.2 | TC-DAT-006 | |
| REQ-WEB-001 | 교육계획 목록 API는 연도(기본 현재 연도)·상태·검색유형(sj/cn/rgs)·검색어·페이징을 지원하고 REPORT_AT을 포함한다 | 7.1 list/search | TC-WEB-001 | |
| REQ-WEB-002 | 교육계획 상세 API는 계획 정보와 GW문서 근거 목록을 반환한다 (교육현황 화면 팝업, 교육결과 화면 선택에도 사용) | 7.1 view, ajaxView, popup/view | TC-WEB-002 | |
| REQ-WEB-003 | 교육계획 등록·수정 API는 상태(임시저장 COM_026_001/확정 COM_026_002)를 받아 저장한다 | 7.1 insert/update | TC-WEB-003 | |
| REQ-WEB-004 | 교육계획 삭제 API를 제공한다 | 7.1 delete | TC-WEB-004 | |
| REQ-WEB-005 | 교육결과 화면용 교육계획 선택 목록 API를 제공한다 (확정 상태 고정, 기본 현재 연도, 페이지 크기 10) | 7.1 popup/list, popup/search | TC-WEB-005 | |
| REQ-WEB-006 | 교육계획 엑셀 다운로드 API는 목록 검색조건과 같은 데이터를 7개 컬럼으로 내려주고 파일명을 지정한다 (AS-IS는 Book.xlsx) | 7.1 exceldown, 7.5 | TC-WEB-006 | |
| REQ-WEB-007 | 상속으로 생긴 미사용 URL(save, listAll, ajaxList/ListAll/Insert/Update/Delete, updateSttus, ajaxDuplChk, exceldownJxls/Jsp)은 만들지 않는다 | 7.1 (B) | TC-WEB-007 | |
| REQ-WEB-008 | 검증 규칙(edcCrseId·edcPlanYy·planOdr 필수, planBgnde/planEndde 필수·날짜, planSj 필수·maxByte, planCn maxByte)을 Bean Validation으로 옮긴다 | validator/cped/plan/EdcPlan.xml:L8-40 | TC-WEB-008 | |
| REQ-WEB-009 | 첨부파일(UNITY_ID) 업로드·조회·삭제를 공통 파일 API와 연계한다 | 7.5 | TC-WEB-009 | |
| REQ-WEB-010 | GW문서 근거(docIdArr) 저장 기능의 화면 사용 여부를 확인하고, 사용하면 docIds 리스트로 등록·수정 API에 포함한다 | 5.2 | TC-WEB-010 | |
| REQ-SEC-001 | 확정(COM_026_002) 계획의 수정·삭제를 서버에서 차단한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 교육결과가 참조하는 계획은 삭제를 차단한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 등록자/수정자 ID는 인증 정보에서만 설정한다 (suserId 바인딩 차단) | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 교육계획 API 권한을 메뉴(CPW_070103) 권한과 같게 매핑하고, 선택 목록·상세는 교육결과·교육현황 권한자도 호출할 수 있게 한다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2, 8.2 | TC-SEC-005 | |
| REQ-LOG-001 | 시스템 접속 로그(SysLog)를 TO-BE API 호출(엑셀 다운로드 포함)에도 남긴다 | 7.3, 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 확정 건 보호가 화면에만 있어 API 전환 후 우회 수정·삭제 | 상 | 중 | REQ-SEC-001 | |
| RSK-002 | 교육결과·교육현황 화면이 계획 팝업·상세에 의존 | 상 | 중 | EdcResult, 교육현황과 동시 전환 | |
| RSK-003 | 엑셀 전체 조회로 대량 데이터 시 메모리 부족 | 중 | 하 | SXSSF 스트리밍 | |
| RSK-004 | GW문서 근거 기능이 화면 미사용인데 이관 범위에 포함돼 공수 낭비 또는 반대로 누락 | 하 | 중 | 미결 2 확인 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 교육계획 GW문서 근거(docIdArr) 기능의 화면 사용 여부 (plan JSP에서 사용 흔적 없음) | 5.2 | 업무 담당 | | 미결 | |
| 3 | 결재(sanctnService) 호출 필요 여부 | 5.2 | 업무 담당 | | 미결 | |
| 4 | /cped/plan/* 리소스·권한 DB 데이터 | 8.1 | 운영팀 | | 미결 | |
| 5 | 같은 연도·과정 내 차수(PLAN_ODR) 중복 허용 여부 | 6.4 | 업무 담당 | | 미결 | |
| 6 | 페이징 플러그인 소스 위치와 ORDER BY 처리 | 6.2 | 개발팀 | | 미결 | |
| 7 | UPD_DE 컬럼 사용처 | 6.2 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| EdcPlanController extends GenericController | EdcPlanRestController (/api/cped/plans) |
| addReference/addViewReference 훅 | 서비스 메서드·API 파라미터 기본값 |
| EdcPlanServiceImpl extends GenericServiceImpl | EdcPlanService (@Service, @Transactional) |
| EdcPlanMapper (egov @Mapper, EgovMap) | MyBatis @Mapper + DTO |
| EdcPlanVO extends EdcCrseVO | 요청/응답/검색 DTO |
| exceldown (ExcelUtil, void 응답) | 엑셀 다운로드 API (ResponseEntity<StreamingResponseBody>) |
| popup/list, ajaxView, popup/view (Tiles·jsonView) | 선택 목록·상세 API |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper, 오버라이드 5개
- [x] EgovMessageSource, EgovMap, EgovUserDetailsHelper(간접), EgovIdGnrService(간접)
- [x] PageBounds, EgovBizException, BaseException
- [x] import javax.servlet (Controller L7-8, ServiceImpl L5)
- [x] `${` 0건 / Oracle 함수: NVL, SYSDATE, TO_CHAR, TO_DATE, REPLACE, TO_NUMBER, SUBSTR, `||`
- [x] 뷰 반환: list/view/regist/modify/popupList/popubView, JSON: ajaxView, 파일: exceldown
- [x] 배치·외부 호출 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. DTO·Mapper 이관 (EgovMap 제거, 채번 변경, 날짜 변환)
2. EdcPlanService 작성 (GW문서·첨부파일, 확정 건 차단, 참조 체크)
3. REST Controller 작성 (목록·상세·등록·수정·삭제·선택목록·엑셀)
4. 교육과정 선택 팝업 연동, 교육결과·교육현황 화면 연동 테스트
5. AS-IS 비교 테스트
