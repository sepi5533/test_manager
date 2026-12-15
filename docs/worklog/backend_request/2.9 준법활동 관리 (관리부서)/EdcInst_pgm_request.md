# EdcInst 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 76 | CPW_070102 | 준법활동 관리(관리부서) > 교육관리 > 교육강사 관리 | /cped/inst/list.do | 첨부파일 | 진입: EdcInstController / EdcInstService / EdcInstServiceImpl / EdcInstMapper (호출 프로그램 없음) |

- 이 프로그램을 **호출하는** 다른 프로그램: EdcResult(교육결과 등록 화면의 강사 추가 팝업 `/cped/inst/popup/list.do`). 출처: blueit/cpms/WebContent/WEB-INF/jsp/cped/result/EdcResultRegist.jsp:L364-366
- 데이터 의존: 강사 사용 건수를 TB_CPED_RESULT_INST(교육결과 강사)에서 계산함. 출처: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/inst/EdcInstMapper.xml:L45

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인` |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요"로 표기 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 준법활동 관리(관리부서) > 교육관리 > 교육강사 관리 (CPW_070102) / 프로그램: EdcInst (EdcInstController, EdcInstService, EdcInstServiceImpl, EdcInstMapper, EdcInstVO, EdcInstMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 화면 4개는 React로 별도 전환 (JSP→React 요구사항 정의서 참조) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | EdcInstController(71줄), EdcInstService(7줄), EdcInstServiceImpl(14줄), EdcInstMapper(10줄), EdcInstVO(47줄), EdcInstMapper.xml(79줄, SQL 5개 + selectKey 1개), 검증 규칙(validator/cped/inst/EdcInst.xml) |
| 제외 범위 | 공통 베이스(GenericController/GenericServiceImpl), 첨부파일 공통(FileController/FileService), 페이지네이션(/goPagination.do) |
| 전환 원칙 | 업무 로직(강사 CRUD, 교육결과에서 사용 중인 강사 삭제 금지)은 유지하고 프레임워크·설정·라이브러리만 전환 |
| 전제 조건 | DB 스키마(TB_CPED_INST) 변경 없음 |
| 제약 사항 | 교육결과 등록 화면이 강사 선택 팝업(다중 선택)을 호출하므로 해당 API를 함께 제공해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현행 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 교육강사(INST) | 교육 강사 기준정보. 교육결과 강사(TB_CPED_RESULT_INST)가 EDC_INST_ID로 참조 |
| UNITY_ID | 첨부파일 묶음 ID |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cped/inst/EdcInstController.java:L5 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ starter | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | @SessionAttributes(types=EdcInstVO.class) (blueit/cpms/src/main/java/com/tyli/cpms/cped/inst/EdcInstController.java:L26) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cped.inst | 교육강사 관리 | 5 | blueit/cpms/src/main/java/com/tyli/cpms/cped/inst/ |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | 3 | 상속 대상 |
| sqlmap/mappers/oracle/cped/inst | MyBatis XML | 1 | EdcInstMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 149줄 | Controller 1, Service 1, ServiceImpl 1, Mapper 1, VO 1 |
| Controller 수 / URL 수 | 1 / 직접 선언 2개(popup/list, popup/search) + delete 오버라이드 + 상속 URL 28개 | 화면 실사용 URL 9개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 5 (select 2, insert 1, update 1, delete 1) + selectKey 1 | MyBatis |
| JSP 수 | 4 | EdcInstList, EdcInstView, EdcInstRegist, EdcInstPopupList(241줄) |
| 배치 Job 수 / 외부 라이브러리 | 0 / 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 자체 업무 예외 | - | 대체 | EdcInstController.java:L21-22 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cped/inst/EdcInstMapper.java:L6-8 |
| 3 | mybatis-paginator | 미확인 | PageBounds/PageList | PageHelper 또는 직접 페이징 | 최신 | 대체 | EdcInstController.java:L52-53 |
| 4 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |
| 5 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cped/inst/EdcInst.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단, 정렬 파라미터 처리 확인 필요 | PageHelper 또는 직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 이 프로그램 import 중 비공개 jar 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련 항목)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | 강사명·소속·비고 입력 XSS 치환 | 출력 이스케이프(React) | blueit/cpms/WebContent/WEB-INF/web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | blueit/cpms/WebContent/WEB-INF/web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | blueit/cpms/WebContent/WEB-INF/web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 항목)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | EdcInstMapper 스캔 | @MapperScan, mybatis.* | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml:L6-17 |
| sql-mapper-config.xml | EgovMap alias, OffsetLimitInterceptor(OracleDialect) | 목록 결과·페이징 | DTO, 페이징 교체 | 대체 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L11, L16-17 |
| context-transaction.xml | tx:advice + *Impl 포인트컷 | EdcInstServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, CustomInterceptor | 뷰·JSON·로그 | 제거 / Interceptor | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L40, L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | edcinst.msg.instUse | "사용중인 강사정보입니다." | 삭제 차단 메시지 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L992 |
| message-common.properties | edcinst.choise.info | (팝업 제목) | 팝업 제목 | messages.properties | EdcInstController.java:L61 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<EdcInstVO, EdcInstService> | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cped/inst/EdcInstController.java:L27 | 28개 상속 URL (GenericController.java:L143-L739) | 상속 제거, 실사용 기능만 REST로 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | blueit/cpms/src/main/java/com/tyli/cpms/cped/inst/EdcInstServiceImpl.java:L8, blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L27 | CRUD + 첨부파일 + 결재 호출 | 상속 제거, 조합 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | blueit/cpms/src/main/java/com/tyli/cpms/cped/inst/EdcInstMapper.java:L6-9 | MapperConfigurer 스캔 | MyBatis @Mapper | 하 |
| EgovMessageSource (com.tyli.com.cmm) | 주입(부모) | EdcInstController.java:L38, L61 | 메시지 | MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | EdcInstController.java:L34, L46, L55-59 | 예외 선언·삼킴 | 업무 예외 + @RestControllerAdvice | 하 |
| PageBounds / PageList | 사용 | EdcInstController.java:L52-53, GenericController.java:L775-828 | 페이징 | 페이징 DTO | 하 |
| EgovMap | resultType | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/inst/EdcInstMapper.xml:L5 | 목록 | 목록 DTO | 하 |
| EgovUserDetailsHelper | 간접(CommonVO.suserId) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CommonUtil.java:L37-44 | 등록·수정자 ID | SecurityContextHolder 유틸 | 중 |
| EgovIdGnrService | 간접(첨부파일 UNITY_ID) | blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileServiceImpl.java:L32-33, L82 | 파일 묶음 ID | 공통 파일 모듈 | 중 |
| ComDefaultBeanValidator | 부모 호출 | GenericController.java:L997-1012 | 입력 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file | Y | 등록 fileUpload.do, 상세 fileList.do | 공통 파일 API | blueit/cpms/WebContent/WEB-INF/jsp/cped/inst/EdcInstRegist.jsp:L43, EdcInstView.jsp:L32 |
| 결재 | com.tyli.cpms.cosy.sanctn.SanctnService | Y | GenericServiceImpl이 무조건 호출 | 강사 정보에 결재 필요 여부 확인 필요 | GenericServiceImpl.java:L113-117, L144 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (공통) | 발주 기관 기준 |
| Generic 베이스 | 유지(재작성) / 제거 | 미결 (공통) | |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI / DBCP (공통) | 공통 기준선 | Hikari | 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cped/inst/EdcInstMapper.xml | MyBatis | EdcInstMapper | 5 (+selectKey 1) | NVL, SYSDATE, TO_CHAR, TO_NUMBER/SUBSTR, `\|\|` | EgovMap→DTO, 채번 변경 | 하 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/inst/EdcInstMapper.xml |

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` 사용 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPED_INST A, TB_COSY_PSN_USER B | list/search.do, popup/*.do, ajaxList.do | TO_CHAR(UPD_DT), `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` | 없음 | 조건 srchTy(nm=강사명/cn=소속/rm=비고), srchUseAt. 정렬 UPD_DT DESC | EdcInstMapper.xml:L5-32 |
| view | select (EdcInstVO) | TB_CPED_INST, TB_COSY_PSN_USER, COUNT 서브쿼리 TB_CPED_RESULT_INST | view.do, modify.do | TO_CHAR | 없음 | RESULT_INST_CNT로 삭제 가능 판단 | EdcInstMapper.xml:L34-50 |
| insert (selectKey) | selectKey BEFORE | TB_CPED_INST | insert.do | `'IGI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(EDC_INST_ID,5))),0)+1)` | 없음 | MAX+1 채번 | EdcInstMapper.xml:L53-55 |
| insert | insert | TB_CPED_INST | insert.do | SYSDATE | 없음 | #{suserId} | EdcInstMapper.xml:L52-61 |
| update | update | TB_CPED_INST | update.do | SYSDATE | 없음 | | EdcInstMapper.xml:L63-73 |
| delete | delete | TB_CPED_INST | delete.do | - | 없음 | 물리 삭제 | EdcInstMapper.xml:L75-78 |

- GenericMapper에 있으나 XML에 없는 id: `save`, `duplchk`, `updateSttus` → 해당 상속 URL 호출 시 오류 (blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java).
- **SQL Injection 위험 (`${}`)**: 0건.
- **잠재 위험 (확인 필요)**: 목록 화면 컬럼 헤더가 `orderNm="컬럼명"`으로 정렬 컬럼명을 클라이언트에서 보냄(EdcInstList.jsp:L53-57, blueit/cpms/WebContent/js/common.js:L54-90). 정렬 파라미터 orderSegment/orderExpr → getSortString() → PageBounds ORDER BY (CommonVO.java:L175-177, L225-241). 페이징 플러그인 소스가 저장소에 없어 이스케이프 여부 확인 불가. 특히 이 프로그램은 팝업 검색에 ajaxList.do를 쓰므로 getPageBounds(entity) 경로가 화면에서 실제로 쓰임 (GenericController.java:L472-484, L775-806).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, execution(* com.tyli.cpms..*Impl.*(..)) | EdcInstServiceImpl 전체(상속 메서드 포함) | @Transactional, 조회 readOnly | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| 어노테이션 | GenericServiceImpl @Transactional | 중복 | 하나로 통일 | GenericServiceImpl.java:L26 |
| 경계 내 작업 | insert/update: 첨부파일 저장 + 결재 + mapper / delete: 첨부파일 삭제 + 결재 삭제 + mapper | 파일(디스크)은 롤백 안 됨 | 보상 처리 검토 | GenericServiceImpl.java:L110-146 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 강사 ID (EDC_INST_ID) | selectKey `'IGI_' \|\| MAX+1` | TB_CPED_INST | 시퀀스 등 동시성 보장, 'IGI_n' 형식 유지 (EdcInstMapper.xml:L53-55) |
| UNITY_ID | unityIdGnrService | 확인 필요 | 공통 파일 모듈 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cped/inst/*")` (EdcInstController.java:L25). 뷰: `tilessub/cped/inst/EdcInst{List|View|Regist}`, 팝업 `tilespopup/cped/inst/EdcInstPopupList`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| EdcInstController (상속 list) | /cped/inst/list.do | GET/POST | String (뷰) | tilessub/cped/inst/EdcInstList | 메뉴 진입, EdcInstRegist.jsp:L52 | GET /api/cped/instructors?page&size&srchTy&srchWrd&srchUseAt | 변경 | GenericController.java:L143-164 |
| EdcInstController (상속 search) | /cped/inst/search.do | GET/POST | String (뷰) | 동일 | EdcInstList.jsp:L33, EdcInstView.jsp:L41 | 위와 동일 | 변경 | GenericController.java:L143 |
| EdcInstController (상속 view) | /cped/inst/view.do | GET/POST | String (뷰) | tilessub/cped/inst/EdcInstView | EdcInstList.jsp:L81, 저장 후 리다이렉트 | GET /api/cped/instructors/{edcInstId} (resultInstCnt 포함) | 변경 | GenericController.java:L203-218 |
| EdcInstController (상속 regist) | /cped/inst/regist.do | GET/POST | String (뷰) | tilessub/cped/inst/EdcInstRegist | EdcInstList.jsp:L39, EdcInstView.jsp:L42 | 제거 (React 라우팅) | 제거 | GenericController.java:L228 |
| EdcInstController (상속 modify) | /cped/inst/modify.do | GET/POST | String (뷰) | tilessub/cped/inst/EdcInstRegist | EdcInstView.jsp:L43 | 상세 API 재사용 | 제거 | GenericController.java:L246 |
| EdcInstController (상속 insert) | /cped/inst/insert.do | POST | ModelAndView (RedirectView) | redirect /cped/inst/view.do + Flash(resultCd, message) | EdcInstRegist.jsp:L65 | POST /api/cped/instructors | 변경 | GenericController.java:L308-332 |
| EdcInstController (상속 update) | /cped/inst/update.do | POST | ModelAndView (RedirectView) | redirect view.do | EdcInstRegist.jsp:L65 | PUT /api/cped/instructors/{id} | 변경 | GenericController.java:L343-367 |
| EdcInstController (**오버라이드** delete) | /cped/inst/delete.do | POST | ModelAndView (RedirectView) | resultInstCnt>0 → 실패 + redirect view.do, 아니면 super.delete → redirect list.do | EdcInstView.jsp:L56 (화면 사전 체크 L50-55) | DELETE /api/cped/instructors/{id} → 사용 중이면 409 | 변경 | EdcInstController.java:L33-42 |
| EdcInstController (**추가**) | /cped/inst/popup/list.do | GET/POST | String (뷰) | tilespopup/cped/inst/EdcInstPopupList (srchUseAt="Y" 강제, pageUnit 10, POPUP_TITLE=edcinst.choise.info) | EdcResultRegist.jsp:L365 (goPopupPost) | GET /api/cped/instructors/selectable?page&size (useAt=Y 고정) | 변경 | EdcInstController.java:L45-63 |
| EdcInstController (상속 ajaxList) | /cped/inst/ajaxList.do | POST (goAjaxSubmit) | ModelAndView (jsonView) | JSON {list, edcInstVO(pageTotalCnt 등)} — 팝업 내 검색·페이지 이동 | EdcInstPopupList.jsp:L137 (ajaxPageUnit=10 hidden L6) | 위 selectable API로 통합 | 변경 | GenericController.java:L472-484 |

- `/cped/inst/popup/search.do`는 매핑돼 있으나(EdcInstController.java:L45) 팝업 JSP는 검색에 ajaxList.do를 씀 → 화면 미사용.
- **확인 필요**: ajaxList.do는 srchUseAt="Y"를 강제하지 않음. 팝업 JSP에 srchUseAt hidden 필드가 없으므로, 미사용 강사가 검색되지 않는 것은 @SessionAttributes로 세션에 남은 VO(popupList에서 Y 설정)에 의존하는 것으로 보임 (EdcInstController.java:L26, L51 / EdcInstPopupList.jsp:L6-7). TO-BE에서는 서버에서 useAt=Y를 고정.
- 공통 include: /goPagination.do (EdcInstList.jsp:L72, EdcInstPopupList.jsp:L56), /file/fileUpload.do (EdcInstRegist.jsp:L43), /file/fileList.do (EdcInstView.jsp:L32).
- 팝업 선택 결과는 opener.fn_setEdcinst(list)로 교육결과 화면에 전달(다중 선택) (EdcInstPopupList.jsp:L234-235).

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| /cped/inst/listAll.do, searchAll.do | 전체 목록 | | 제거 |
| /cped/inst/save.do, ajaxSave.do | save | XML에 `save` 없음 → 오류 | 제거 |
| /cped/inst/updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | XML에 없음 | 제거 |
| /cped/inst/ajaxDuplChk.do | 중복 체크 | XML에 없음 | 제거 |
| /cped/inst/ajaxListAll.do, ajaxView.do | JSON | | 제거 |
| /cped/inst/ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON 저장/삭제 | ajaxDelete는 사용중 체크 우회 | 제거, **즉시 차단 권장** |
| /cped/inst/exceldown.do, exceldownJxls.do, exceldownJsp.do | 엑셀 | exceldown 구현 비어 있음 (GenericController.java:L697-701) | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cped/inst/{동작}.do | /api/cped/instructors |
| 요청 파라미터 | @ModelAttribute EdcInstVO + @SessionAttributes | JSON DTO, 조회는 Query Param |
| 응답 형식 | JSP / RedirectView+Flash / jsonView(ModelMap 전체 직렬화) | 공통 응답 { code, message, data } — 모델 전체 직렬화 금지 |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds, ajaxPageUnit/pageUnit | page, size, totalCount |
| API 문서화 | 없음 | springdoc-openapi |
| 기존 URL 호환 | | 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | URI 로깅, 메뉴ID 세션 저장, 시스템 로그 저장, 공통 모델 추가, 캐시 헤더 | *.do | Interceptor 또는 AOP | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L94-160, L169-215 |
| EgovBindingInitializer / AnnotationCommandMapArgumentResolver | Binder/Resolver | 바인딩 | 전체 | @InitBinder | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L25-32 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 금지 필드 없음 | 이 Controller | DTO로 제한 | EdcInstController.java:L65-70 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| Controller try/catch 삼킴 | popupList에서 예외 시 빈 목록 표시 (EdcInstController.java:L55-59) | 예외 전파 + 공통 처리 |
| 사용 중 삭제 차단 | Flash FAILURE + edcinst.msg.instUse | 409 + 메시지 코드 유지 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부파일 업로드 | Regist 화면 `/file/fileUpload.do` import(pfileUnityId=unityId), 저장 시 fileService.comFile(request, entity, "S") | 공통 파일 모듈 (확인 필요) | 공통 파일 API + unityId 전달 (EdcInstRegist.jsp:L43, FileServiceImpl.java:L56-128) |
| 첨부파일 조회 | View 화면 `/file/fileList.do` import | - | 공통 파일 조회 API (EdcInstView.jsp:L32) |
| 첨부파일 삭제 | delete 시 comFile(..., "D") | - | 공통 파일 삭제 연계 (GenericServiceImpl.java:L143) |
| 엑셀 | 해당 없음 (exceldown.do 비어 있음, 화면 호출 없음) | - | 제공하지 않음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. 팝업 검색 조건(useAt=Y)과 삭제 사용중 체크를 서버에서 매번 판단 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션, LoginVO | Spring Security (공통) | blueit/cpms/src/main/resources/spring/context-security.xml:L28-99 |
| URL 권한 | DB 기반 TB_COSY_RSC + 메뉴·권한 매핑(regex). /cped/inst/* 등록 여부 DB 확인 필요. 교육결과 화면에서 이 팝업을 열므로 교육결과 권한자에게도 popup/list·ajaxList 권한 필요(확인 필요) | /api/cped/instructors/** 권한 매핑 | context-security.xml:L93, L102-136 |
| 세션 사용자 조회 | CommonVO.suserId = CommonUtil.getUserId() (EgovUserDetailsHelper) → #{suserId} | 서버 주입 | CommonVO.java:L126, CommonUtil.java:L37-44, EdcInstMapper.xml:L59, L71 |
| 사용자 ID 위조 가능성 | setSuserId public + 금지 필드 없음 → suserId 파라미터 바인딩 가능 (확인 필요) | DTO에서 제외 | CommonVO.java:L581-583, EdcInstController.java:L65-70 |
| 데이터 권한 | 없음 | 동일 (요건 확인 필요) | |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로 확인 필요 (6.2)
- [ ] XSS: 팝업 JS가 clearXSS로 출력 처리 (EdcInstPopupList.jsp:L150-160 부근). TO-BE React 출력 이스케이프
- [ ] CSRF / HTTP 메서드 제한 (현재 @RequestMapping 메서드 미지정)
- [ ] ajaxDelete.do로 사용중 체크 우회 가능 (7.1 B)
- [ ] 등록자 ID 위조 (8.1)
- [ ] 강사 정보(성명·소속)는 개인정보에 해당할 수 있음 — 접속기록 대상 여부 확인 필요

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cped/inst 패키지에 스케줄러·배치 사용 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cped/inst/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | 외부 호출 코드 없음 (검색 0건) | - | - | |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (EdcInstController.java:L56, L58) | SLF4J + 공통 예외 처리 |
| 접속·감사 로그 | CustomInterceptor.postHandle SysLog 저장 | 이관 (CustomInterceptor.java:L127-160) |
| 개인정보 접속기록 | 확인 필요 (강사 성명) | 요건 확인 후 결정 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR (공통 기준선) | 공통 문서 따름 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 강사 목록·선택 팝업 API 응답 시간 | AS-IS 이하 | API 비교 테스트 |
| NF-002 | 정합성 | 동시 등록 시 EDC_INST_ID 중복 없음 | 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | EdcInstService(등록·수정·삭제·사용중 차단), Mapper | 주요 분기 |
| API 비교 테스트 | 목록·상세·선택 팝업 결과 비교 | 데이터 일치 |
| SQL 결과 비교 | 5개 SQL | 100% 일치 |
| 통합 테스트 | React 강사 화면 + 교육결과 화면 강사 추가(다중 선택) | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | EdcInstController의 GenericController 상속을 제거하고 화면 사용 기능(목록·상세·등록·수정·삭제·선택 목록)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EdcInstServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | egovMessageSource(edcinst.msg.instUse, edcinst.choise.info)를 Spring MessageSource로 바꾸고 키를 유지한다 | 5.1, 4.3 | TC-EGV-003 | |
| REQ-EGV-004 | BaseException/EgovBizException을 업무 예외로 대체하고 예외 삼킴을 없앤다 | 5.1, 7.4 | TC-EGV-004 | |
| REQ-EGV-005 | egov @Mapper·EgovMap을 MyBatis 표준 @Mapper와 DTO로 대체한다 | 5.1, 6.2 | TC-EGV-005 | |
| REQ-DAT-001 | EdcInstMapper.xml SQL 5개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | EDC_INST_ID 채번을 동시성이 보장되는 방식으로 바꾸고 'IGI_n' 형식을 유지한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | PageBounds 페이징을 TO-BE 페이징으로 바꾸고 총 건수·페이지 결과가 같아야 한다 | 6.2 | TC-DAT-003 | |
| REQ-DAT-004 | 등록·수정·삭제는 첨부파일 처리와 함께 한 트랜잭션으로 처리한다 | 6.3 | TC-DAT-004 | |
| REQ-WEB-001 | 강사 목록 API는 검색유형(nm/cn/rm)·검색어·사용여부와 페이징을 지원한다 | 7.1 list/search | TC-WEB-001 | |
| REQ-WEB-002 | 강사 상세 API는 강사 정보와 교육결과 사용 건수(resultInstCnt)를 반환한다 | 7.1 view | TC-WEB-002 | |
| REQ-WEB-003 | 강사 등록·수정 API를 제공하고 RGS/UPD 사용자·일시를 서버에서 설정한다 | 7.1 insert/update | TC-WEB-003 | |
| REQ-WEB-004 | 강사 삭제 API는 교육결과에서 사용 중이면 DB를 다시 조회해 409와 "사용중인 강사정보입니다."를 반환한다 | 7.1 delete 오버라이드 | TC-WEB-004 | |
| REQ-WEB-005 | 교육결과 화면용 강사 선택 목록 API를 제공한다 (사용여부 Y를 서버에서 고정, 페이지 크기 10 기본, 다중 선택 결과에 edcInstId·instNm·instCmpnyNm 포함) | 7.1 popup/list, ajaxList | TC-WEB-005 | |
| REQ-WEB-006 | 상속으로 생긴 미사용 URL(save, listAll, ajaxListAll/View/Insert/Update/Delete, updateSttus, ajaxDuplChk, exceldown*)은 만들지 않는다 | 7.1 (B) | TC-WEB-006 | |
| REQ-WEB-007 | 검증 규칙(instNm 필수·maxByte, useAt 필수, instCmpnyNm·instRm maxByte)을 Bean Validation으로 옮긴다 | validator/cped/inst/EdcInst.xml:L8-28 | TC-WEB-007 | |
| REQ-WEB-008 | 첨부파일(UNITY_ID) 업로드·조회·삭제를 공통 파일 API와 연계한다 | 7.5 | TC-WEB-008 | |
| REQ-SEC-001 | 등록자/수정자 ID는 인증 정보에서만 설정한다 (suserId 바인딩 차단) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 강사 관리 API 권한을 메뉴(CPW_070102) 권한과 같게, 선택 목록 API는 교육결과 권한자도 호출 가능하게 매핑한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2, 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | 상태 변경 API는 POST/PUT/DELETE로만 허용하고 세션 상태(@SessionAttributes)에 의존하지 않는다 | 7.6, 8.2 | TC-SEC-004 | |
| REQ-LOG-001 | 시스템 접속 로그(SysLog)를 TO-BE API 호출에도 남긴다 | 7.3, 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 팝업 검색 결과가 세션 VO 상태에 의존 → 세션 제거 후 미사용 강사가 노출될 수 있음 | 중 | 중 | 서버에서 useAt=Y 고정 (REQ-WEB-005) | |
| RSK-002 | 교육결과 화면이 강사 선택 팝업에 의존 | 상 | 중 | EdcResult와 동시 전환 | |
| RSK-003 | MAX+1 채번 PK 충돌 | 중 | 하 | 시퀀스 전환 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 결재(sanctnService) 호출 필요 여부 | 5.2 | 업무 담당 | | 미결 | |
| 3 | /cped/inst/* 리소스·권한 DB 데이터, 교육결과 권한자의 팝업 접근 권한 | 8.1 | 운영팀 | | 미결 | |
| 4 | 강사 성명이 개인정보 접속기록 대상인지 | 8.2, 11 | 보안 담당 | | 미결 | |
| 5 | 페이징 플러그인 소스 위치와 ORDER BY 처리 | 6.2 | 개발팀 | | 미결 | |
| 6 | suserId 바인딩이 세션 값을 덮어쓰는지 | 8.1 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| EdcInstController extends GenericController | EdcInstRestController (/api/cped/instructors) |
| EdcInstServiceImpl extends GenericServiceImpl | EdcInstService (@Service, @Transactional) |
| EdcInstMapper (egov @Mapper) | MyBatis @Mapper |
| EdcInstVO extends CommonVO | 요청/응답/검색 DTO 분리 |
| ajaxList.do (jsonView, ModelMap 전체) | 선택 목록 API (DTO 응답) |
| Tiles 뷰 | 제거 (React) |
| validator/cped/inst/EdcInst.xml | Bean Validation |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovUserDetailsHelper(간접), EgovIdGnrService(간접)
- [x] PageBounds, EgovBizException, BaseException
- [x] import javax.servlet (Controller L5)
- [x] `${` 0건 / Oracle 함수: NVL, SYSDATE, TO_CHAR, TO_NUMBER, SUBSTR, `||`
- [x] 뷰 반환: list/view/regist/modify/popupList, JSON: ajaxList
- [x] 배치·연계 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. DTO·Mapper 이관 (EgovMap 제거, 채번 변경)
2. EdcInstService 작성 (첨부파일 연계, 사용중 삭제 체크)
3. REST Controller 작성 (목록·상세·등록·수정·삭제·선택목록)
4. 교육결과 화면 강사 추가 연동 테스트
5. AS-IS 비교 테스트
