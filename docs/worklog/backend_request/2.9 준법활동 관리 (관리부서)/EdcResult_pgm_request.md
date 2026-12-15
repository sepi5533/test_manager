# EdcResult 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 78 | CPW_070104 | 준법활동 관리(관리부서) > 교육관리 > 교육결과 관리 | /cped/result/list.do | 첨부파일 | 진입: EdcResultController / EdcResultService / EdcResultServiceImpl / EdcResultMapper, 호출: EdcCrse*, EdcInst*, EdcPlan* |

호출(의존) 관계:

| 구분 | 대상 | 내용 | 출처 |
|---|---|---|---|
| 이 프로그램 → EdcCrse | 교육과정 선택 팝업 | `/cped/crse/popup/list.do` (계획 미사용 시 과정 직접 선택, 다음 결과 차수 MAX_RESULT_ODR 제공) — 상세는 EdcCrse_pgm_request.md | blueit/cpms/WebContent/WEB-INF/jsp/cped/result/EdcResultRegist.jsp:L287-290 |
| 이 프로그램 → EdcPlan | 교육계획 선택 팝업 | `/cped/plan/popup/list.do` (확정 계획만), 선택 시 `/cped/plan/ajaxView.do` — 상세는 EdcPlan_pgm_request.md | EdcResultRegist.jsp:L334-336 |
| 이 프로그램 → EdcInst | 강사 선택 팝업(다중) | `/cped/inst/popup/list.do`, 팝업 내 `/cped/inst/ajaxList.do` — 상세는 EdcInst_pgm_request.md | EdcResultRegist.jsp:L364-366 |
| 이 프로그램 → 공통 | 대상자 찾기 팝업 / 대상자 엑셀 업로드 | `/find/user/list.do` (goFindUserPopup), `/excel/upload.do` (goUserExcelUp, serviceNm=userUploadService) | EdcResultRegist.jsp:L171, L173, blueit/cpms/WebContent/js/common.js:L1037-1049, L1890-1893 |
| VO 상속 | EdcResultVO extends EdcPlanVO (→ EdcCrseVO → CommonVO) | 계획·과정 필드 공유 | blueit/cpms/src/main/java/com/tyli/cpms/cped/result/EdcResultVO.java:L3-5 |
| 교육현황(월/연) → 이 프로그램 | 결과 상세 팝업 | `/cped/result/popup/view.do` | blueit/cpms/WebContent/WEB-INF/jsp/cped/sttusmonth/EdcSttusMonthList.jsp:L49, blueit/cpms/WebContent/WEB-INF/jsp/cped/sttusyear/EdcSttusYearList.jsp:L141 |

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
| 대상 시스템 | 준법활동 관리(관리부서) > 교육관리 > 교육결과 관리 (CPW_070104) / 프로그램: EdcResult (EdcResultController, EdcResultService, EdcResultServiceImpl, EdcResultMapper, EdcResultVO, EdcResultMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 4개(List, View, Regist 606줄, PopupView)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | EdcResultController(169줄), EdcResultService(17줄), EdcResultServiceImpl(104줄), EdcResultMapper(33줄), EdcResultVO(499줄), EdcResultMapper.xml(250줄, SQL 14개 + selectKey 1개), 엑셀 다운로드 3종(결과 목록, 대상자 목록, 대상자 업로드 템플릿) |
| 제외 범위 | EdcCrse/EdcInst/EdcPlan 자체, 공통 대상자 찾기(/find/user), 공통 엑셀 업로드(/excel/upload.do, ExcelServiceImpl), 첨부파일 공통, GW문서 공통 |
| 전환 원칙 | 업무 로직(임시저장/확정, 계획 연계 여부, 강사·대상자·GW문서 하위 목록 전체 삭제 후 재삽입) 유지 |
| 전제 조건 | DB 스키마(TB_CPED_RESULT, TB_CPED_RESULT_INST, TB_CPED_RESULT_TARGET, TB_CPED_RESULT_GWDOC) 변경 없음 |
| 제약 사항 | 교육현황 화면이 결과 상세 팝업을 호출하므로 함께 제공. 과정·계획·강사 API가 먼저 있어야 등록 화면 동작 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현행 eGovFrame CPMS / 전환 후 Spring Boot CPMS |
| 교육결과(RESULT) | 실시한 교육의 결과. 계획 연계 여부(EDC_PLAN_AT), 과정, 차수, 기간, 장소, 일수, 시간 |
| 결과상태 COM_027 | COM_027_001 임시저장, COM_027_002 확정 (EdcResultRegist.jsp:L163-164) |
| 교육대상유형 COM_028 | 대상자 입력 방식. COM_028_002가 아니면 대상자 필수, COM_028_001이 아니면 첨부파일 필수 (EdcResultRegist.jsp:L546, L591) — 코드명 확인 필요 |
| 교육결과 강사 | TB_CPED_RESULT_INST (강사별 일수·시간·평가점수·비고) |
| 교육결과 대상자 | TB_CPED_RESULT_TARGET (사용자ID + 인사이력 기준일, 출석·이수 여부, 점수) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 | 변경 | 공통 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cped/result/EdcResultController.java:L8-9, blueit/cpms/src/main/java/com/tyli/cpms/cped/result/EdcResultServiceImpl.java:L5 |
| 퍼시스턴스 | MyBatis + paginator | MyBatis 3.5+ starter | 변경 | |
| 엑셀 | Apache POI XSSF (ExcelUtil) | POI 최신 | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L50-54 |
| 뷰 | JSP + Tiles3 | 제거 | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 / 세션 | WAR 1개, WAS 세션 60분 (공통) |
| 이 프로그램의 세션 사용 | @SessionAttributes(types=EdcResultVO.class) (EdcResultController.java:L29) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cped.result | 교육결과 관리 | 5 | blueit/cpms/src/main/java/com/tyli/cpms/cped/result/ |
| com.tyli.cpms.cped.plan / crse | VO 상속, 팝업 | - | 의존 |
| com.tyli.cpms.cosy.generic | 공통 베이스 | 3 | |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 822줄 | VO가 499줄 (병렬 배열 필드 11개 포함) |
| Controller 수 / URL 수 | 1 / 직접 선언 3개(popup/view, target/exceldown, target/temp/exceldown) + 오버라이드(exceldown, addReference, addViewReference) + 상속 URL 28개 | 화면 실사용 URL 12개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 14 (select 5, insert 4, update 1, delete 4) + selectKey 1 | MyBatis |
| JSP 수 | 4 | EdcResultList, EdcResultView, EdcResultRegist, EdcResultPopupView |
| 배치 / 외부 라이브러리 | 0 / 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | EdcResultController.java:L23-24 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap (하위목록 결과·저장 파라미터, 템플릿 행) | MyBatis @Mapper, DTO | Boot 관리 | 대체 | EdcResultController.java:L25, blueit/cpms/src/main/java/com/tyli/cpms/cped/result/EdcResultMapper.java:L9-32 |
| 3 | mybatis-paginator | 미확인 | PageBounds | PageHelper/직접 페이징 | 최신 | 대체 | GenericController.java:L154 |
| 4 | Apache POI (ExcelUtil 경유) | 미확인 | 엑셀 다운로드 3종 | POI 최신 | 최신 | 변경 | ExcelUtil.java:L164-165 |
| 5 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |
| 6 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cped/result/EdcResult.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |
| Apache POI | 미확인 | 버전 미확인 | 최신 POI | ExcelUtil.java:L50-54 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램 import 중 비공개 jar 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련 항목)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | CharacterEncodingFilter / com.tyli.com.cmm.filter.HTMLTagFilter | UTF-8, XSS 치환 (결과 제목·내용·장소·비고) | Boot 기본 / 출력 이스케이프 | blueit/cpms/WebContent/WEB-INF/web.xml:L31, L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | blueit/cpms/WebContent/WEB-INF/web.xml:L81 |
| Filter | springSecurityFilterChain | | /* | SecurityFilterChain | blueit/cpms/WebContent/WEB-INF/web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 항목)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | EdcResultMapper | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml:L6-17 |
| sql-mapper-config.xml | EgovMap alias, OffsetLimitInterceptor(OracleDialect) | 결과·페이징 | DTO, 페이징 교체 | 대체 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L11, L16-17 |
| context-transaction.xml | tx:advice + *Impl 포인트컷 | EdcResultServiceImpl (본문 + 하위 3종 저장) | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| context-excel.xml | userUploadService (com.tyli.cpms.cocm.excel.ExcelServiceImpl) | 대상자 엑셀 업로드 (공통) | 공통 엑셀 업로드 API | 변경 | blueit/cpms/src/main/resources/spring/context-excel.xml:L27 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, CustomInterceptor | 뷰·로그 | 제거 / Interceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L40, L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | edcresult.info, edcresult.targetInfo, edcresult.targetTempInfo, edcresult.resultSj, edcresult.userCnt/atndncCnt/complCnt, edcresult.target, edcresult.userAtndncAt/userComplAt/userScore/userRm, user.userCd/userNm, common.rgsUserNm, edc.* | (라벨) | 팝업 제목, 엑셀 파일명·헤더 | messages.properties | EdcResultController.java:L66, L78-160 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<EdcResultVO, EdcResultService> | 상속 + 훅 오버라이드 | EdcResultController.java:L30, addReference L36-41, addViewReference L43-51 (super 미호출), exceldown L70-100 | 상속 URL 28개 + 기본 연도·하위목록(ilist/tlist/glist) 조회 | 상속 제거, 명시적 API | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 + 오버라이드 | EdcResultServiceImpl.java:L15, insert L34-39, update L41-48, delete L50-56 | super(첨부파일·결재·본문) + 하위 3종 처리 | 상속 제거, 조합 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | EdcResultMapper.java:L9, L12-13 | 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 파라미터·결과·엑셀 행 | EdcResultServiceImpl.java:L60-99 (insertInst/Target/Gwdoc 파라미터), EdcResultController.java:L147-151 (템플릿 행), EdcResultMapper.xml:L5, L153, L187, L222 | 하위목록 | DTO (ResultInst, ResultTarget, ResultGwdoc) | 중 |
| EgovMessageSource | 주입(부모) | EdcResultController.java:L66, L78-160 | 팝업 제목, 엑셀 헤더·파일명, 템플릿 헤더 | MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | EdcResultController.java:L60-64 | 예외 삼킴 | 업무 예외 + @RestControllerAdvice | 하 |
| PageBounds / PageList | 부모에서 사용 | GenericController.java:L154-155 | 목록 페이징 | 페이징 DTO | 하 |
| ExcelUtil (사내) | 주입(부모) | EdcResultController.java:L99, L129, L160 | 엑셀 생성 | POI 엑셀 서비스 | 중 |
| EgovUserDetailsHelper | 간접(CommonVO.suserId) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L37-44 | 등록·수정자 ID | SecurityContextHolder | 중 |
| EgovIdGnrService | 간접(첨부파일) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileServiceImpl.java:L32-33, L82 | UNITY_ID | 공통 파일 | 중 |
| DateUtil.getNowYear (사내) | 정적 호출 | EdcResultController.java:L39 | 기본 조회 연도 | java.time | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file | Y | 등록 fileUpload.do, 상세·팝업상세 fileList.do. 확정 시 대상유형에 따라 첨부 필수(화면 검증) | 공통 파일 API | EdcResultRegist.jsp:L153-155, L591-596, EdcResultView.jsp:L98, EdcResultPopupView.jsp:L98 |
| 공통코드 | ct:comm (COM_027 결과상태, COM_028 대상유형) | Y | 검색조건, 등록 라디오 | 공통코드 API | EdcResultList.jsp:L20, EdcResultRegist.jsp:L58 |
| 대상자 찾기 | /find/user/list.do (공통 팝업) | Y | 대상자 다중 추가 | 공통 사용자 검색 API | blueit/cpms/WebContent/js/common.js:L1890-1893 |
| 엑셀 업로드 | /excel/upload.do + userUploadService(ExcelServiceImpl) | Y | 대상자 일괄 등록(결과 slist를 화면에 행으로 추가, 저장은 이 프로그램 insert/update에서) | 공통 엑셀 업로드 API | blueit/cpms/src/main/java/com/tyli/cpms/cocm/excel/ExcelUploadController.java:L25, L41, context-excel.xml:L27, EdcResultRegist.jsp:L390-393 |
| GW문서 | TB_COCM_GWDOC | Y | 서버는 docIdArr 저장·glist 조회 지원. **result JSP에서 docIdArr·goGwdocPopup·glist 사용 없음** → 화면 미사용으로 보임 (확인 필요) | 요건 확인 | EdcResultServiceImpl.java:L92-100 |
| 결재 | SanctnService | Y | GenericServiceImpl이 무조건 호출 | 필요 여부 확인 필요 | GenericServiceImpl.java:L113-117, L144 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (공통) | |
| VO 상속 체인(EdcResultVO → EdcPlanVO → EdcCrseVO → CommonVO) | 유지 / DTO 분리 | DTO 분리 권장 | 병렬 배열(edcInstIdArr 등 11개)을 객체 리스트로 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI/DBCP (공통) | 공통 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cped/result/EdcResultMapper.xml | MyBatis | EdcResultMapper | 14 (+selectKey 1) | **DECODE**, NVL, SYSDATE, TO_CHAR, TO_DATE, REPLACE, TO_NUMBER/SUBSTR, `\|\|` | EgovMap→DTO, 채번 변경, DECODE→CASE(선택) | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/result/EdcResultMapper.xml |

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` 사용 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPED_RESULT A, TB_CPED_PLAN EP, TB_CPED_CRSE B, TB_COSY_CODE C/C2, TB_COSY_PSN_USER D, 서브쿼리 TB_CPED_RESULT_TARGET ×3 | list/search.do, exceldown.do(전체) | TO_CHAR(TO_DATE(RESULT_BGNDE,'YYYYMMDD'),'YYYY-MM-DD'), `NVL(SUM(DECODE(ATNDNC_AT,'Y',1,0)),0)`, `NVL(SUM(DECODE(COMPL_AT,'Y',1,0)),0)`, LIKE `\|\|` | 없음 | 조건 srchTy(sj/cn/rgs), srchResultSttusCdId, srchEdcResultYy. USER_CNT/ATNDNC_CNT/COMPL_CNT. **L29 `TO_CHAR(A.UPD_DT,'YYYY-MM-MM') AS UPD_DE` 포맷 오타** | EdcResultMapper.xml:L5-62 |
| view | select (EdcResultVO) | 위와 동일(서브쿼리 제외) | view/modify.do, popup/view.do | TO_CHAR/TO_DATE | 없음 | | EdcResultMapper.xml:L64-102 |
| insert (selectKey) | selectKey BEFORE | TB_CPED_RESULT | insert.do | `'RGI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(EDC_RESULT_ID,5))),0)+1)` | 없음 | MAX+1 채번 | EdcResultMapper.xml:L105-107 |
| insert | insert | TB_CPED_RESULT | insert.do | NVL(#{edcResultYy}, TO_CHAR(SYSDATE,'YYYY')), REPLACE(#{resultBgnde},'-',''), NVL(#{resultOdr},0) 등, SYSDATE | 없음 | | EdcResultMapper.xml:L104-119 |
| update | update | TB_CPED_RESULT | update.do | 위와 동일 | 없음 | 상태 포함 수정 | EdcResultMapper.xml:L121-142 |
| delete | delete | TB_CPED_RESULT | delete.do | - | 없음 | 물리 삭제 | EdcResultMapper.xml:L144-147 |
| listInst | select (EgovMap) | TB_CPED_RESULT_INST, TB_CPED_INST | addViewReference(ilist) | - | 없음 | SORT_SN 순 | EdcResultMapper.xml:L153-169 |
| insertInst | insert | TB_CPED_RESULT_INST | comSave | NVL | 없음 | | EdcResultMapper.xml:L171-177 |
| deleteInst | delete | TB_CPED_RESULT_INST | update/delete | - | 없음 | | EdcResultMapper.xml:L179-182 |
| listTarget | select (EgovMap) | TB_CPED_RESULT_TARGET, TB_COSY_PSN_USER_HIST (USER_ID + HIST_BGNDE 조인) | addViewReference(tlist), target/exceldown.do | - | 없음 | **개인정보(사번·성명·부서·점수)** 조회 | EdcResultMapper.xml:L187-206 |
| insertTarget | insert | TB_CPED_RESULT_TARGET | comSave | NVL(#{atndncAt},'N') 등 | 없음 | | EdcResultMapper.xml:L208-214 |
| deleteTarget | delete | TB_CPED_RESULT_TARGET | update/delete | - | 없음 | | EdcResultMapper.xml:L216-219 |
| listGwdoc | select (EgovMap) | TB_CPED_RESULT, TB_CPED_RESULT_GWDOC(LEFT), TB_COCM_GWDOC(INNER) | addViewReference(glist) | - | 없음 | LEFT 뒤 INNER로 사실상 내부조인 | EdcResultMapper.xml:L222-236 |
| insertGwdoc | insert | TB_CPED_RESULT_GWDOC | comSave | - | 없음 | | EdcResultMapper.xml:L238-244 |
| deleteGwdoc | delete | TB_CPED_RESULT_GWDOC | update/delete | - | 없음 | | EdcResultMapper.xml:L246-249 |

- GenericMapper에 있으나 XML에 없는 id: `save`, `duplchk`, `updateSttus` → 해당 상속 URL 호출 시 오류.
- **SQL Injection 위험 (`${}`)**: 0건.
- **잠재 위험 (확인 필요)**: 목록 헤더 정렬 `orderNm`(EdcResultList.jsp:L63-72)으로 컬럼명이 클라이언트에서 orderSegment로 전달 → getSortString() → PageBounds ORDER BY. 엑셀(service.list)도 같은 정렬 경로 (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L175-177, L225-241, GenericServiceImpl.java:L63-77, blueit/cpms/WebContent/js/common.js:L54-90). 페이징 플러그인 소스 부재로 이스케이프 여부 확인 불가.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, execution(* com.tyli.cpms..*Impl.*(..)) | EdcResultServiceImpl 전체 (listInst/listTarget/listGwdoc/insert/update/delete/comSave) | @Transactional, 조회 readOnly | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| 어노테이션 | GenericServiceImpl @Transactional | 중복 | 통일 | GenericServiceImpl.java:L26 |
| insert 흐름 | super.insert(첨부파일 → 결재ID → TB_CPED_RESULT insert → 결재) → comSave(강사 N건, 대상자 N건, GW문서 N건 insert) | 한 트랜잭션, 대상자 건수만큼 단건 insert 반복 | 배치 insert(foreach 또는 ExecutorType.BATCH) 검토 | EdcResultServiceImpl.java:L34-39, L59-101 |
| update 흐름 | deleteInst/deleteTarget/deleteGwdoc 전체 삭제 → comSave 재삽입 → super.update | 한 트랜잭션 | 동일 | EdcResultServiceImpl.java:L41-48 |
| delete 흐름 | 하위 3종 삭제 → super.delete(첨부파일 삭제·결재·본문 삭제) | 파일 삭제는 롤백 불가 | 파일 삭제를 커밋 후로 | EdcResultServiceImpl.java:L50-56 |
| 병렬 배열 처리 | comSave가 edcInstIdArr[i] 기준으로 instDaycntArr[i] 등 같은 인덱스를 읽음 → 배열 길이가 다르면 ArrayIndexOutOfBoundsException → 전체 롤백 | | 행 객체 리스트 DTO로 변경 | EdcResultServiceImpl.java:L62-73, L77-89 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 교육결과 ID (EDC_RESULT_ID) | selectKey `'RGI_' \|\| MAX+1` | TB_CPED_RESULT | 시퀀스 등, 'RGI_n' 형식 유지 (EdcResultMapper.xml:L105-107) |
| 결과 차수 (RESULT_ODR) | 과정 팝업의 MAX_RESULT_ODR 또는 계획 선택값을 화면에서 입력 | TB_CPED_RESULT | 동일 (확인 필요) |
| 정렬 순번 (SORT_SN) | 화면 행 순서 i+1 | TB_CPED_RESULT_INST/TARGET | 동일 (EdcResultServiceImpl.java:L71, L87) |
| 날짜 형식 | 'YYYYMMDD' 저장, 조회 시 'YYYY-MM-DD' | RESULT_BGNDE/ENDDE | DTO 변환 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cped/result/*")` (EdcResultController.java:L28). 뷰: `tilessub/cped/result/EdcResult{List|View|Regist}`, 팝업 `tilespopup/cped/result/EdcResultPopupView`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| EdcResultController (상속 list + addReference) | /cped/result/list.do | GET/POST | String (뷰) | tilessub/cped/result/EdcResultList (기본 조회연도 = 현재 연도) | 메뉴 진입, EdcResultRegist.jsp:L162 | GET /api/cped/results?yy&sttus&srchTy&srchWrd&page&size&sort | 변경 | GenericController.java:L143-164, EdcResultController.java:L36-41 |
| EdcResultController (상속 search) | /cped/result/search.do | GET/POST | String (뷰) | 동일 | EdcResultList.jsp:L37, EdcResultView.jsp:L107 | 위와 동일 | 변경 | GenericController.java:L143 |
| EdcResultController (상속 view + addViewReference) | /cped/result/view.do | GET/POST | String (뷰) | tilessub/cped/result/EdcResultView (model: edcResultVO, ilist, tlist, glist) | EdcResultList.jsp:L100, 저장 후 리다이렉트 | GET /api/cped/results/{edcResultId} (강사·대상자·GW문서 포함) | 변경 | GenericController.java:L203-218, EdcResultController.java:L43-51 |
| EdcResultController (상속 regist + addReference) | /cped/result/regist.do | GET/POST | String (뷰) | tilessub/cped/result/EdcResultRegist | EdcResultList.jsp:L43, EdcResultView.jsp:L108 | 제거 (React 라우팅) | 제거 | GenericController.java:L228 |
| EdcResultController (상속 modify) | /cped/result/modify.do | GET/POST | String (뷰) | tilessub/cped/result/EdcResultRegist (ilist/tlist/glist 포함) | EdcResultView.jsp:L110 (확정 아닐 때만, L109) | 상세 API 재사용 | 제거 | GenericController.java:L246 |
| EdcResultController (상속 insert → 서비스 오버라이드) | /cped/result/insert.do | POST | ModelAndView (RedirectView) | redirect /cped/result/view.do + Flash | EdcResultRegist.jsp:L601 (fn_save가 resultSttusCdId 설정, L472-475) | POST /api/cped/results (본문 + instructors[] + targets[] + docIds[] + 상태) | 변경 | GenericController.java:L308-332, EdcResultServiceImpl.java:L34-39 |
| EdcResultController (상속 update → 서비스 오버라이드) | /cped/result/update.do | POST | ModelAndView (RedirectView) | redirect view.do | EdcResultRegist.jsp:L601 | PUT /api/cped/results/{id} (확정 건 수정 금지 서버 검증) | 변경 | GenericController.java:L343-367, EdcResultServiceImpl.java:L41-48 |
| EdcResultController (상속 delete → 서비스 오버라이드) | /cped/result/delete.do | POST | ModelAndView (RedirectView) | redirect list.do | EdcResultView.jsp:L111 (확정 아닐 때만) | DELETE /api/cped/results/{id} (확정 건 삭제 금지 서버 검증) | 변경 | GenericController.java:L407-424, EdcResultServiceImpl.java:L50-56 |
| EdcResultController (**오버라이드** exceldown) | /cped/result/exceldown.do | GET/POST | void (Response 직접 출력) | xlsx "교육결과"(edcresult.info), 11개 컬럼(연도, 과정명, 차수, 제목, 기간 시작/종료, 대상자수, 출석수, 이수수, 상태, 등록자) | EdcResultList.jsp:L44 | GET /api/cped/results/excel | 변경 | EdcResultController.java:L70-100 |
| EdcResultController (**추가**) | /cped/result/target/exceldown.do | GET/POST | void (Response 직접 출력) | xlsx "대상자 정보"(edcresult.targetInfo), 7개 컬럼(사번, 성명, 부서, 출석, 이수, 점수, 비고) — listTarget(edcResultId) | EdcResultView.jsp:L118, EdcResultPopupView.jsp:L109 | GET /api/cped/results/{id}/targets/excel | 변경 | EdcResultController.java:L103-130 |
| EdcResultController (**추가**) | /cped/result/target/temp/exceldown.do | GET/POST | void (Response 직접 출력) | xlsx 대상자 업로드 템플릿(사번, 성명 헤더 + 라벨 1행, DB 조회 없음) | EdcResultRegist.jsp:L172 | GET /api/cped/results/targets/template (정적 파일 제공도 가능) | 변경 | EdcResultController.java:L132-161 |
| EdcResultController (**추가**) | /cped/result/popup/view.do | GET/POST | String (뷰) | tilespopup/cped/result/EdcResultPopupView (ilist, tlist, glist, POPUP_TITLE) | EdcSttusMonthList.jsp:L49, EdcSttusYearList.jsp:L141 (교육현황 화면) | GET /api/cped/results/{id} 재사용 | 변경 | EdcResultController.java:L53-68 |

- 공통 include: /goPagination.do (EdcResultList.jsp:L92), /file/fileUpload.do (EdcResultRegist.jsp:L153), /file/fileList.do (EdcResultView.jsp:L98, EdcResultPopupView.jsp:L98).
- 등록 화면에서 호출하는 다른 프로그램 URL: /cped/crse/popup/list.do (L289), /cped/plan/popup/list.do (L335), /cped/inst/popup/list.do (L365), /find/user/list.do, /excel/upload.do — 각 프로그램 문서 소관.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cped/result/listAll.do, searchAll.do | 전체 목록 | | 제거 |
| /cped/result/save.do, ajaxSave.do | save | XML에 `save` 없음 | 제거 |
| /cped/result/updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | XML에 없음 | 제거 |
| /cped/result/ajaxDuplChk.do | 중복 체크 | XML에 없음 | 제거 |
| /cped/result/ajaxList.do, ajaxListAll.do, ajaxView.do | JSON 목록/상세 | ajaxView는 tlist(대상자 개인정보)까지 JSON으로 반환 | 제거 |
| /cped/result/ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON 저장/삭제 | 서비스 오버라이드를 타므로 동작함. 확정 건 버튼 숨김 우회 가능 | 제거, **즉시 차단 권장** |
| /cped/result/exceldownJxls.do, exceldownJsp.do | 엑셀 | 미사용 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cped/result/{동작}.do | /api/cped/results, 하위 /targets |
| 요청 파라미터 | @ModelAttribute EdcResultVO + 병렬 배열 11개(edcInstIdArr, instDaycntArr, instTimeArr, instScoreArr, resultInstRmArr, edcUserIdArr, edcUserBgndeArr, edcScoreArr, atndncAtArr, complAtArr, resultUserRmArr) + docIdArr | JSON DTO: instructors[{edcInstId, instDaycnt, instTime, instScore, resultInstRm}], targets[{edcUserId, edcUserBgnde, edcScore, atndncAt, complAt, resultUserRm}], docIds[] |
| 응답 형식 | JSP / RedirectView / 엑셀 void | 공통 응답 { code, message, data } / 파일 응답 |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds | page, size, totalCount |
| 날짜 형식 | 화면 'YYYY-MM-DD' ↔ DB 'YYYYMMDD' | API 'YYYY-MM-DD' |
| 기존 URL 호환 | | 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | URI 로깅, 메뉴 세션, 시스템 로그, 공통 모델 | *.do | Interceptor/AOP | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L94-160, L169-215 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | 배열 파라미터 바인딩 (병렬 배열 11개) | 전체 | JSON 객체 배열 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L31-32 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 금지 필드 없음 | 이 Controller | DTO로 제한 | EdcResultController.java:L163-168 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice |
| Controller try/catch 삼킴 | popubView 예외 시 빈 팝업 (EdcResultController.java:L60-64) | 예외 전파 |
| 엑셀 3종 | try/catch 없음 → 오류 JSP | 파일 API 오류 응답 정의 |
| 저장 실패 | Flash FAILURE + common.msg.save.fail (+예외 메시지 일부) | 400/409/500 + 메시지 코드 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부파일 업로드 | Regist `/file/fileUpload.do` import(pfileUnityId), 저장 시 super.insert/update → fileService.comFile("S"). 확정 + 대상유형≠COM_028_001이면 첨부 1건 이상 필수(화면 JS만) | 공통 파일 모듈 (확인 필요) | 공통 파일 API + 서버 검증 (EdcResultRegist.jsp:L153-155, L591-596) |
| 첨부파일 조회 | View·PopupView `/file/fileList.do` | - | 공통 파일 API |
| 첨부파일 삭제 | super.delete → comFile("D") | - | 공통 파일 삭제 연계 |
| 결과 목록 엑셀 | exceldown 오버라이드, service.list(entity) 전체, FILE_NAME=edcresult.info | 행 수 제한 없음 | POI 최신 + SXSSF (EdcResultController.java:L70-100) |
| 대상자 엑셀 다운로드 | target/exceldown.do, listTarget(edcResultId) — 개인정보 포함 | - | 다운로드 사유·이력 기록 여부 결정 (EdcResultController.java:L103-130) |
| 대상자 업로드 템플릿 | target/temp/exceldown.do, 메모리 생성 | - | 정적 템플릿 파일 또는 동일 API (EdcResultController.java:L132-161) |
| 대상자 엑셀 업로드 | 공통 /excel/upload.do (serviceNm=userUploadService) → 결과 slist를 화면 행으로 추가, DB 저장은 결과 저장 시 | 공통 모듈 | 공통 엑셀 업로드 API (파싱 결과 반환) 연계 (common.js:L1037-1049, EdcResultRegist.jsp:L390-393) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. target/exceldown.do가 세션 VO의 edcResultId에 의존하는지 확인 필요 → TO-BE는 경로 변수 {id} |
| 팝업 → 부모 화면 전달 | opener 콜백(fn_setEdcCrse, fn_setEdcPlan, fn_setEdcinst, fn_setUserInfo)을 React 모달 콜백으로 대체 (EdcResultRegist.jsp:L294, L340, L370, L397) |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security (공통) | blueit/cpms/src/main/resources/spring/context-security.xml:L28-99 |
| URL 권한 | DB 기반(TB_COSY_RSC 등, regex). /cped/result/* 등록 여부 확인 필요. 교육현황 권한자도 popup/view 호출 | /api/cped/results/** 권한 매핑 | context-security.xml:L93, L102-136 |
| 세션 사용자 조회 | CommonVO.suserId = CommonUtil.getUserId() → #{suserId} (RGS/UPD_USER_ID) | 서버 주입 | CommonVO.java:L126, CommonUtil.java:L37-44, EdcResultMapper.xml:L116, L139 |
| 사용자 ID 위조 가능성 | setSuserId public + 금지 필드 없음 (확인 필요) | DTO에서 제외 | CommonVO.java:L581-583, EdcResultController.java:L163-168 |
| 상태 기반 권한 | 확정(COM_027_002) 결과의 수정·삭제 금지가 JSP 버튼 숨김으로만 구현 | 서비스에서 차단 | EdcResultView.jsp:L109, EdcResultServiceImpl.java:L41-56 |
| 확정 시 필수 검증 | 강사 1명 이상 + 강사 일수·시간·점수 필수, 대상유형≠COM_028_002면 대상자 1명 이상 + 출석·이수·점수 필수, 대상유형≠COM_028_001이면 첨부 필수 — **모두 화면 JS에서만 검증** | 서버 검증으로 이관 | EdcResultRegist.jsp:L497-540, L546-590, L591-596 |
| 개인정보 | 대상자 사번·성명·부서·점수 조회(listTarget), 엑셀 다운로드 | 개인정보 접속기록·다운로드 사유 요건 확인 | EdcResultMapper.xml:L187-206, EdcResultController.java:L103-130 |
| 대상자 데이터 위조 | edcUserIdArr/edcUserBgndeArr를 클라이언트가 그대로 보냄 → 존재하지 않는 사용자·이력일자도 저장 가능 (listTarget INNER JOIN이라 조회 시 누락) | 서버에서 사용자·이력 존재 검증 | EdcResultServiceImpl.java:L77-89, EdcResultMapper.xml:L201-203 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로 확인 필요 (6.2)
- [ ] 확정 건 수정·삭제·필수값 검증이 화면에만 있음 (8.1)
- [ ] ajaxInsert/ajaxUpdate/ajaxDelete/ajaxView 상속 URL 노출 (7.1 B)
- [ ] 등록자 ID 위조 (8.1)
- [ ] 대상자 개인정보 엑셀 다운로드 통제·기록
- [ ] 병렬 배열 길이 불일치로 500 오류 유발 가능 (6.3)
- [ ] CSRF / HTTP 메서드 제한

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cped/result 패키지에 스케줄러·배치 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cped/result/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| GW문서 참조 | 그룹웨어 문서(TB_COCM_GWDOC) | 조회(DB) | DB 테이블 참조 | listGwdoc SQL 조인 | 실시간 | 동일 | EdcResultMapper.xml:L222-236. 이 프로그램에서 외부 호출 코드 없음 |
| 인사 이력 참조 | 인사(TB_COSY_PSN_USER_HIST) | 조회(DB) | DB 테이블 참조 | listTarget 조인 | 실시간 | 동일 | EdcResultMapper.xml:L201-203. 인사 연계 적재는 공통 소관 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (EdcResultController.java:L61, L63) | SLF4J |
| 접속·감사 로그 | CustomInterceptor SysLog (URL 접미어 기준, 엑셀 다운로드 기록 여부는 getUrls 매핑 확인 필요) | 이관 (CustomInterceptor.java:L127-160) |
| 개인정보 접속기록 | 별도 기록 코드 없음 (확인 필요) | 대상자 조회·다운로드 시 기록 (법적 요건 확인) |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR (공통) | 공통 문서 따름 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 교육결과 목록 API 응답 시간 (행마다 대상자 서브쿼리 3개) | AS-IS 이하 | 비교 테스트 |
| NF-002 | 성능 | 대상자 대량(예: 1,000명) 저장 시간 | AS-IS 이하 | 부하 테스트 |
| NF-003 | 성능 | 엑셀 다운로드 메모리 | 대량 시 OOM 없음 | 부하 테스트 |
| NF-004 | 정합성 | EDC_RESULT_ID 동시 채번 중복 없음 | 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | EdcResultService(등록·수정·삭제 + 하위 3종, 확정 검증), Mapper | 주요 분기 |
| API 비교 테스트 | 목록·상세(강사·대상자·GW문서)·엑셀 3종 결과 비교 | 데이터 일치 |
| SQL 결과 비교 | 14개 SQL (DECODE 집계 포함) | 100% 일치 |
| 통합 테스트 | 등록 화면에서 과정/계획/강사/대상자 선택·엑셀 업로드 후 저장, 교육현황 화면 결과 팝업 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | EdcResultController의 GenericController 상속과 훅 오버라이드를 제거하고 기본 연도·하위목록 조회를 명시적 API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EdcResultServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 첨부파일 처리를 공통 서비스 조합으로 호출한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | egovMessageSource(팝업 제목, 엑셀 파일명·헤더 키)를 Spring MessageSource로 바꾼다 | 5.1, 4.3 | TC-EGV-003 | |
| REQ-EGV-004 | BaseException/EgovBizException을 업무 예외로 대체하고 예외 삼킴을 없앤다 | 5.1, 7.4 | TC-EGV-004 | |
| REQ-EGV-005 | egov @Mapper·EgovMap(하위목록 결과·저장 파라미터, 템플릿 행)을 MyBatis 표준 @Mapper와 DTO로 대체한다 | 5.1, 6.2 | TC-EGV-005 | |
| REQ-EGV-006 | VO 상속 체인과 병렬 배열 11개를 요청 DTO의 객체 리스트(instructors, targets, docIds)로 바꾼다 | 5.3, 7.2 | TC-EGV-006 | |
| REQ-DAT-001 | EdcResultMapper.xml SQL 14개를 이관하고 결과(USER_CNT/ATNDNC_CNT/COMPL_CNT DECODE 집계 포함)가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | EDC_RESULT_ID 채번을 동시성이 보장되는 방식으로 바꾸고 'RGI_n' 형식을 유지한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 결과 본문·강사·대상자·GW문서·첨부파일 저장을 한 트랜잭션으로 처리하고, 수정 시 하위 목록은 전체 삭제 후 재삽입(SORT_SN=입력 순서)한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 대상자 대량 저장은 배치 insert로 처리해 AS-IS 이하 시간에 완료한다 | 6.3, 13 | TC-DAT-004 | |
| REQ-DAT-005 | 기간은 DB 'YYYYMMDD', API 'YYYY-MM-DD'로 주고받는다 | 6.4 | TC-DAT-005 | |
| REQ-DAT-006 | PageBounds 페이징을 TO-BE 페이징으로 바꾸고 결과가 같아야 한다 | 6.2 | TC-DAT-006 | |
| REQ-DAT-007 | list SQL의 UPD_DE 포맷 오타('YYYY-MM-MM')는 사용처 확인 후 수정 또는 제거한다 | 6.2 | TC-DAT-007 | |
| REQ-WEB-001 | 교육결과 목록 API는 연도(기본 현재 연도)·상태·검색유형(sj/cn/rgs)·검색어·페이징을 지원하고 대상자수·출석수·이수수를 포함한다 | 7.1 list/search | TC-WEB-001 | |
| REQ-WEB-002 | 교육결과 상세 API는 본문과 강사·대상자·GW문서 목록을 반환한다 (교육현황 화면 팝업에도 사용) | 7.1 view, popup/view | TC-WEB-002 | |
| REQ-WEB-003 | 교육결과 등록·수정 API는 계획 연계 여부(EDC_PLAN_AT, Y면 계획 ID 필수), 상태(임시/확정), 강사·대상자·GW문서 목록을 함께 받아 저장한다 | 7.1 insert/update, 7.2 | TC-WEB-003 | |
| REQ-WEB-004 | 교육결과 삭제 API는 하위 강사·대상자·GW문서와 첨부파일을 함께 삭제한다 | 7.1 delete | TC-WEB-004 | |
| REQ-WEB-005 | 교육결과 목록 엑셀 다운로드 API는 목록 검색조건과 같은 데이터를 11개 컬럼으로 내려준다 | 7.1 exceldown, 7.5 | TC-WEB-005 | |
| REQ-WEB-006 | 교육대상자 엑셀 다운로드 API(결과 ID 경로 변수)와 대상자 업로드 템플릿 다운로드 API를 제공한다 | 7.1 target/exceldown, target/temp/exceldown | TC-WEB-006 | |
| REQ-WEB-007 | 대상자 엑셀 업로드는 공통 엑셀 업로드 API(userUploadService) 결과를 대상자 목록으로 받아 저장 요청에 포함하는 방식으로 연계한다 | 5.2, 7.5 | TC-WEB-007 | |
| REQ-WEB-008 | 상속으로 생긴 미사용 URL(save, listAll, ajax*, updateSttus, ajaxDuplChk, exceldownJxls/Jsp)은 만들지 않는다 | 7.1 (B) | TC-WEB-008 | |
| REQ-WEB-009 | 검증 규칙(edcCrseId·edcTrgetTyCdId·edcResultYy·resultOdr 필수, resultBgnde/resultEndde 필수·날짜, resultSj 필수·maxByte, resultPlace·resultCn maxByte)을 Bean Validation으로 옮긴다 | validator/cped/result/EdcResult.xml:L8-51 | TC-WEB-009 | |
| REQ-WEB-010 | 첨부파일(UNITY_ID) 업로드·조회·삭제를 공통 파일 API와 연계한다 | 7.5 | TC-WEB-010 | |
| REQ-WEB-011 | GW문서 근거(docIdArr) 기능의 화면 사용 여부를 확인하고, 사용하면 docIds로 API에 포함한다 | 5.2 | TC-WEB-011 | |
| REQ-SEC-001 | 확정(COM_027_002) 결과의 수정·삭제를 서버에서 차단한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 확정 저장 시 필수 검증(강사 1명 이상과 강사 일수·시간·점수, 대상유형별 대상자 1명 이상과 출석·이수·점수, 대상유형별 첨부파일)을 서버에서도 수행한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 대상자(사용자 ID·이력 기준일)와 강사 ID의 존재 여부를 서버에서 검증한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 등록자/수정자 ID는 인증 정보에서만 설정한다 (suserId 바인딩 차단) | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 교육결과 API 권한을 메뉴(CPW_070104) 권한과 같게 매핑하고, 상세는 교육현황 권한자도 호출할 수 있게 한다 | 8.1 | TC-SEC-005 | |
| REQ-SEC-006 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2, 8.2 | TC-SEC-006 | |
| REQ-SEC-007 | 대상자 개인정보 조회·엑셀 다운로드는 개인정보 접속기록 요건에 따라 기록한다 (요건 확정 후) | 8.1, 11 | TC-SEC-007 | |
| REQ-LOG-001 | 시스템 접속 로그(SysLog)를 TO-BE API 호출(엑셀 다운로드 포함)에도 남긴다 | 7.3, 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 확정 검증·확정 건 보호가 화면에만 있어 API 전환 후 불완전한 확정 데이터 생성 | 상 | 중 | REQ-SEC-001/002 | |
| RSK-002 | 등록 화면이 과정·계획·강사·사용자·엑셀업로드 5개 외부 기능에 의존 → 하나라도 늦으면 등록 불가 | 상 | 중 | EdcCrse/EdcPlan/EdcInst/공통과 동시 전환 | |
| RSK-003 | 병렬 배열 → 객체 리스트 변환 시 매핑 누락으로 강사·대상자 값 불일치 | 중 | 중 | 저장 후 상세 비교 테스트 | |
| RSK-004 | 대상자 개인정보 다운로드 통제 요건 미확정 | 중 | 중 | 미결 4 | |
| RSK-005 | 대상자 대량 저장 성능 저하(단건 insert 반복) | 중 | 하 | 배치 insert | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 교육결과 GW문서 근거(docIdArr) 기능의 화면 사용 여부 (result JSP에서 사용 흔적 없음) | 5.2 | 업무 담당 | | 미결 | |
| 3 | 결재(sanctnService) 호출 필요 여부 | 5.2 | 업무 담당 | | 미결 | |
| 4 | 대상자 개인정보 접속기록·다운로드 사유 입력 요건 | 8.1, 11 | 보안 담당 | | 미결 | |
| 5 | COM_028(교육대상유형) 코드값 의미와 대상자/첨부 필수 조건 확인 | 1.4, 8.1 | 업무 담당 | | 미결 | |
| 6 | /cped/result/* 리소스·권한 DB 데이터 | 8.1 | 운영팀 | | 미결 | |
| 7 | target/exceldown.do의 edcResultId가 요청 파라미터인지 세션 VO 값인지 | 7.6 | 개발팀 | | 미결 | |
| 8 | 페이징 플러그인 소스 위치와 ORDER BY 처리, UPD_DE 사용처 | 6.2 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| EdcResultController extends GenericController | EdcResultRestController (/api/cped/results) |
| addReference/addViewReference 훅 | 서비스 메서드·API 기본값 |
| EdcResultServiceImpl extends GenericServiceImpl | EdcResultService (@Service, @Transactional) |
| EdcResultMapper (egov @Mapper, EgovMap) | MyBatis @Mapper + DTO |
| EdcResultVO (병렬 배열 11개, 4단 상속) | ResultSaveRequest {instructors[], targets[], docIds[]} / 응답 DTO |
| exceldown / target/exceldown / target/temp/exceldown (void) | 파일 다운로드 API 3종 |
| popup/view (Tiles) | 상세 API |
| JS 확정 검증 | 서버 검증 (서비스) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper, 오버라이드 확인
- [x] EgovMessageSource, EgovMap, EgovUserDetailsHelper(간접), EgovIdGnrService(간접)
- [x] EgovBizException, BaseException, PageBounds(부모)
- [x] import javax.servlet (Controller L8-9, ServiceImpl L5)
- [x] `${` 0건 / Oracle 함수: DECODE, NVL, SYSDATE, TO_CHAR, TO_DATE, REPLACE, TO_NUMBER, SUBSTR, `||`
- [x] 뷰 반환: list/view/regist/modify/popubView, 파일: exceldown 3종
- [x] 배치·외부 호출 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. DTO·Mapper 이관 (EgovMap 제거, 채번 변경, 하위 목록 DTO)
2. EdcResultService 작성 (하위 3종·첨부파일 트랜잭션, 확정 검증, 존재 검증)
3. REST Controller 작성 (목록·상세·등록·수정·삭제·엑셀 3종)
4. 과정·계획·강사 선택, 대상자 찾기·엑셀 업로드 연동 테스트
5. 교육현황 화면 결과 팝업 연동, AS-IS 비교 테스트
