# QustnrQestn 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 88 | CPW_070601 | 준법활동 관리(관리부서) > 설문 관리 > 질문 관리 | /cobz/qustnrqestn/list.do | 첨부파일 | 진입: QustnrQestnController / QustnrQestnService └ QustnrQestnServiceImpl / QustnrQestnMapper, QustnrExtyMapper + QustnrExtyService └ QustnrExtyServiceImpl / QustnrExtyMapper |
| (참고) 89 | CPW_070602 | 설문 관리 > 설문 계획 | /cobz/qustnrplan/list.do | - | 설문 계획 화면이 이 Controller의 `/cobz/qustnrqestn/popup/list.do`(질문 선택 팝업), `/cobz/qustnrqestn/preview.do`(미리보기)를 호출함 (QustnrPlan_pgm_request.md 참조) |

---

## 0. 템플릿 사용 안내

### 표기 규칙

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV, LIB, CFG, EGV, DAT, WEB, SEC, BAT, INT, LOG, BLD, NF) |
| 출처 약어 | `{JAVA}` = blueit/cpms/src/main/java/com/tyli/cpms, `{Q}` = {JAVA}/cobz/qustnr, `{GEN}` = {JAVA}/cosy/generic, `{XML}` = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/qustnr, `{RES}` = blueit/cpms/src/main/resources, `{JSP}` = blueit/cpms/WebContent/WEB-INF/jsp, `{CFG}` = blueit/cpms/WebContent/WEB-INF/config |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수) · 중(오픈 전) · 하(오픈 후) |
| 난이도 | 상(설계 변경) · 중(코드 수정 다수) · 하(설정·치환) |
| 확인 필요 | 소스만으로 확정할 수 없는 사항 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 준법활동 관리(관리부서) > 설문 관리 > 질문 관리 (CPW_070601) / 프로그램: QustnrQestn (QustnrQestn*, QustnrExty*) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*), Spring 3.2 XML 스키마, Java 1.8, Tomcat 8.5/9.0 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 LTS (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 5개(QustnrQestnList/Regist/View/PopupList/Preview)는 React로 별도 전환, 백엔드는 REST API 제공 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | QustnrQestnController, QustnrQestnService/Impl, QustnrQestnMapper(.java/.xml), QustnrExtyService/Impl, QustnrExtyMapper(.java/.xml), QustnrQestnVO, QustnrExtyVO |
| 제외 범위 | 공통 첨부파일(FileController/FileService), 공통 베이스(GenericController 등), 설문 계획(QustnrPlan*) — 각각 별도 문서 |
| 전환 원칙 | 업무 로직 유지, 프레임워크·설정·라이브러리만 전환, eGov 의존 최소화 |
| 전제 조건 | DB 스키마(TB_COBZ_QUSTNR_QESTN, TB_COBZ_QUSTNR_EXTY) 변경 없음 |
| 제약 사항 | 설문 계획(No.89)이 이 프로그램의 질문 선택 팝업·미리보기·질문/보기 테이블을 사용하므로 계획 쪽과 API 계약을 맞춰야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS | 현재 운영 중인 eGovFrame 기반 시스템 |
| TO-BE | 전환 후 Spring Boot 기반 시스템 |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 질문(QESTN) | 설문에 쓰는 질문 마스터 (TB_COBZ_QUSTNR_QESTN, ID 접두사 `QSI_`) |
| 보기(EXTY) | 질문별 보기 항목 (TB_COBZ_QUSTNR_EXTY). 유형 COM_907_001=텍스트, COM_907_002=이미지(첨부파일) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 LTS | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame 2.x~3.x / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 (`{Q}/QustnrQestnController.java:L8`, `{Q}/QustnrQestnServiceImpl.java:L6`) | jakarta.servlet 6.x | 변경 | |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트(pom.xml 없음) | Maven 3.9+ / Gradle | 변경 | |
| 퍼시스턴스 | MyBatis + eGov MapperConfigurer + com.paginator(PageBounds) | MyBatis 3.5+ starter | 변경 | |
| 뷰 | JSP + Tiles3 (tilessub/tilespopup) + jsonView | REST API + React | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성
공통 기준선과 동일 (WAR 1개, 컨텍스트 경로·서버 구성 확인 필요, session-timeout 60분 — blueit/cpms/WebContent/WEB-INF/web.xml:L149).

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cobz.qustnr (이 프로그램 해당분) | 설문 질문·보기 관리 | 9 (Controller 1, Service 2, ServiceImpl 2, Mapper 2, VO 2) | 같은 패키지에 QustnrPlan*, QustnrSttus*, QustnrPrstn* 공존 |
| com.tyli.cpms.cosy.generic | 공통 베이스(GenericController/ServiceImpl/Mapper) | - | 상속 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 9 | Controller 1(135줄), Service 2, ServiceImpl 2(90/14줄), Mapper 2, VO 2(264/178줄) |
| Controller 수 / URL 수 | 1 / 실사용 11 (상속 포함 매핑 25) | 7.1 참조 |
| SQL Mapper XML 파일 / SQL 문 수 | 2 / 13 (QustnrQestnMapper.xml 9, QustnrExtyMapper.xml 4) | MyBatis |
| JSP 수 | 5 | {JSP}/cobz/qustnr/QustnrQestn*.jsp |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte.fdl.cmmn | 미확인 | BaseException/EgovBizException/EgovAbstractServiceImpl | 자체 예외·일반 @Service | - | 대체 | `{Q}/QustnrQestnController.java:L22-23` |
| 2 | egovframework.rte.fdl.idgnr | 미확인 | EgovIdGnrService(unityIdGnrService) | 자체 채번 또는 시퀀스 | - | 대체 | `{Q}/QustnrQestnServiceImpl.java:L14,L24-25` |
| 3 | egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap | @org.apache.ibatis.annotations.Mapper, Map/DTO | - | 대체 | `{Q}/QustnrQestnMapper.java:L8`, `{Q}/QustnrQestnVO.java:L42` |
| 4 | com.github.miemiedev mybatis-paginator / com.paginator | 미확인 (jar 미보유) | PageBounds 페이징 | PageHelper 또는 자체 LIMIT/OFFSET | - | 대체 | `{GEN}/GenericController.java:L25-27`, `{RES}/sqlmap/config/sql-mapper-config.xml:L23-28` |

### 3.2 지원 종료·보안 취약 라이브러리
공통 기준선 참조. 이 프로그램 고유 항목 없음.

### 3.3 사내·외부 비공개 라이브러리
해당 없음 (이 프로그램 소스에서 비공개 jar 직접 호출 없음, `{Q}/QustnrQestn*.java`·`QustnrExty*.java` import 검색 결과).

## 4. 설정 분석

### 4.1 web.xml 분석
공통 기준선 참조 (encodingFilter, HTMLTagFilter(XSS), DispatcherServlet *.do, springSecurityFilterChain). 이 프로그램 고유 설정 없음.

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | QustnrQestnServiceImpl·QustnrExtyServiceImpl 전 메서드 트랜잭션 | @Transactional(rollbackFor=Exception.class) | 변경 | `{RES}/spring/context-transaction.xml:L26,L37` |
| context-idgen.xml | unityIdGnrService (TB_COCM_IDGEN, UNITY_ID, prefix UI_) | 첨부파일 통합ID 채번 | 자체 채번 서비스 | 대체 | `{RES}/spring/context-idgen.xml:L8-16` |
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | Mapper 등록 | @MapperScan | 변경 | 공통 기준선 |
| dispatcher-servlet.xml | jsonView, TilesViewResolver, SimpleMappingExceptionResolver | 응답 뷰 | @RestController | 변경 | 공통 기준선 |
| globals.properties | Globals.FileImgExtsn=jpg, jpeg, gif, png, bmp | 이미지 확장자(보기 이미지 판단) | application.yml app.file.img-extsn | 변경 | `{RES}/egovProps/globals.properties:L141`, `{Q}/QustnrExtyVO.java:L29` |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| globals.properties | Globals.FileImgExtsn | jpg, jpeg, gif, png, bmp | VO 필드 초기값으로 `EgovProperties.getProperty` 정적 호출 | @ConfigurationProperties 주입 | VO에서 정적 설정 조회 제거 필요 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<QustnrQestnVO, QustnrQestnService> (사내 공통, eGov 의존 포함) | 상속 | `{Q}/QustnrQestnController.java:L28` | 상속만으로 list/view/regist/insert/update/delete/ajax* 등 25개 URL 자동 생성 | 상속 제거, 실사용 URL만 명시적 REST 메서드로 재작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | `{Q}/QustnrQestnServiceImpl.java:L17`, `{Q}/QustnrExtyServiceImpl.java:L8`, `{GEN}/GenericServiceImpl.java:L27` | 서비스 공통 CRUD + 파일/결재 공통 호출 | 일반 @Service + 명시적 의존 주입 | 중 |
| GenericMapper<T> | 상속 | `{Q}/QustnrQestnMapper.java:L11`, `{Q}/QustnrExtyMapper.java:L11` | 공통 CRUD 시그니처 | 업무별 Mapper 인터페이스로 명시 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | `{Q}/QustnrQestnMapper.java:L8,L10`, `{Q}/QustnrExtyMapper.java:L8,L10` | Mapper 스캔 마커 | org.apache.ibatis.annotations.Mapper | 하 |
| BaseException / EgovBizException | throws·catch | `{Q}/QustnrQestnController.java:L70,L104,L121`, 모든 Service/Mapper 시그니처 | 업무 예외. Controller에서 catch 후 로그만 남기고 삼킴 | 자체 BusinessException + @RestControllerAdvice | 중 |
| EgovMessageSource (com.tyli.com.cmm) | 주입(부모) | `{Q}/QustnrQestnController.java:L76,L110` (qustnr.qestnPopupTitle, qustnr.qestnPreviewTitle) | 팝업 제목 메시지 | Spring MessageSource (팝업 제목은 프론트로 이전) | 하 |
| EgovIdGnrService (unityIdGnrService) | 주입 | `{Q}/QustnrQestnServiceImpl.java:L24-25` | 선언만 있고 이 클래스에서 사용 안 함(미사용 필드). 실제 채번은 FileServiceImpl.comFileArr 내부에서 수행 | 미사용 필드 제거, 파일 ID 채번은 공통 파일 서비스에서 대체 | 하 |
| EgovMap | resultType·필드 | `{XML}/QustnrQestnMapper.xml:L49,L131,L164`, `{XML}/QustnrExtyMapper.xml:L5,L35`, `{Q}/QustnrQestnVO.java:L42` | 조회 결과 Map | DTO 또는 Map<String,Object> (camelCase 키 동작 차이 확인) | 중 |
| PageBounds / PageList (paginator) | 사용(부모) | `{GEN}/GenericController.java:L775-828`, `{Q}/QustnrQestnController.java:L66-67` | 페이징·전체건수 | Pageable/자체 PageRequest DTO | 하 |
| EgovProperties | 정적 호출 | `{Q}/QustnrExtyVO.java:L29` | VO 초기값으로 이미지 확장자 조회 | 설정 주입 후 서비스에서 세팅 | 하 |
| ComDefaultBeanValidator(commons-validator) | 부모에서 호출 | `{GEN}/GenericController.java:L997-1012` (insert/update 시 validateCheck) | 서버 검증 | Bean Validation(@Valid) | 중 |
| @SessionAttributes(types=QustnrQestnVO.class) | 애노테이션 | `{Q}/QustnrQestnController.java:L27` | VO를 세션에 보관 | 제거 (Stateless REST) | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 (배열형) | com.tyli.cpms.cocm.file.FileService.comFileArr | Y(사내) | 보기 이미지 저장 | 공통 파일 업로드 API + 파일ID 전달 방식 | `{Q}/QustnrQestnServiceImpl.java:L62-64`, `{JAVA}/cocm/file/FileServiceImpl.java:L334-412` |
| 첨부파일 조회/이미지 | /file/fileList.do, /file/imageView.do, /file/imageFileList.do, /file/fileUploadArr.do | Y | 등록·상세·미리보기 화면 | 공통 파일 API | `{JSP}/cobz/qustnr/QustnrQestnRegist.jsp:L90,L120,L350`, `QustnrQestnView.jsp:L161-209`, `QustnrQestnPreview.jsp:L35-42` |
| 공통코드 | TB_COSY_CODE 조인 | - | 질문종류·답변유형·보기유형명 | 유지 | `{XML}/QustnrQestnMapper.xml:L43-46`, `{XML}/QustnrExtyMapper.xml:L15-16` |
| 결재 | - | - | 해당 없음 | - | Generic save/insert/update는 sanctnService를 호출하지만 이 프로그램은 insert/update/delete를 모두 오버라이드하여 결재 호출 없음 (`{Q}/QustnrQestnServiceImpl.java:L31-56`) |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Boot ③ 혼합 | 미결 (프로젝트 공통 결정) | 공통 기준선 |
| GenericController 상속 | 유지 / 해체 | 해체 권고 | 상속으로 생기는 25개 URL 중 11개만 실사용, 나머지는 노출만 되는 엔드포인트 |

## 6. 데이터 접근 계층

### 6.1 DataSource
공통 기준선 참조 (prod/dev JNDI, local DBCP). 이 프로그램 고유 DataSource 없음.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cobz/qustnr/QustnrQestnMapper.xml | MyBatis | QustnrQestnMapper | 9 (+sql 1, resultMap 2) | NVL, `\|\|`, SYSDATE, TO_NUMBER/SUBSTR, MAX+1 채번 | 유지(Oracle) + 채번 방식 개선 | 중 | `{XML}/QustnrQestnMapper.xml` |
| cobz/qustnr/QustnrExtyMapper.xml | MyBatis | QustnrExtyMapper | 4 | TO_NUMBER | 유지 | 하 | `{XML}/QustnrExtyMapper.xml` |

#### SQL id별 상세

| Mapper | SQL id | 유형 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| QustnrQestnMapper | list | select(EgovMap) | TB_COBZ_QUSTNR_QESTN, TB_COSY_CODE | Generic list/ajaxList, popupList | `UPPER(..) LIKE '%' \|\| UPPER(#{srchWrd}) \|\| '%'`, 페이징은 paginator OracleDialect가 ROWNUM 래핑(확인 필요) | srchPage=planPopup이면 USE_AT='Y' | `{XML}/QustnrQestnMapper.xml:L49-72` |
| QustnrQestnMapper | view | select(VO) | 동일 | Generic view/modify | - | sql fragment qestnColumns 사용 | `{XML}/QustnrQestnMapper.xml:L28-47,L74-77` |
| QustnrQestnMapper | insert | insert + selectKey | TB_COBZ_QUSTNR_QESTN | ServiceImpl.insert | `'QSI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(QESTN_ID,5))),0)+1)`, SYSDATE | MAX+1 채번: 동시 등록 시 PK 중복 위험 | `{XML}/QustnrQestnMapper.xml:L79-89` |
| QustnrQestnMapper | update | update | TB_COBZ_QUSTNR_QESTN | ServiceImpl.update | SYSDATE | | `{XML}/QustnrQestnMapper.xml:L91-101` |
| QustnrQestnMapper | delete | delete | TB_COBZ_QUSTNR_QESTN | ServiceImpl.delete | - | | `{XML}/QustnrQestnMapper.xml:L103-106` |
| QustnrQestnMapper | qestnList | select(resultMap qustnrQestnMap + 중첩 select) | TB_COBZ_QUSTNR_QESTN | addViewReference, ajaxQestnList | - | foreach IN(qestnIdArr) / 단건 | `{XML}/QustnrQestnMapper.xml:L6-14,L109-128` |
| QustnrQestnMapper | selectQestnExtyList | select(EgovMap, 중첩) | TB_COBZ_QUSTNR_EXTY, TB_COCM_FILE | qestnList collection | `\|\|`, LOWER, TO_NUMBER(EXTY_SN) | N+1 조회 구조 | `{XML}/QustnrQestnMapper.xml:L131-147` |
| QustnrQestnMapper | qestnPlanList | select(resultMap qustnrPlanQestnMap) | TB_COBZ_QUSTNR_PLAN_QESTN | preview(srchTy=view) | - | 설문계획 상세 미리보기용 | `{XML}/QustnrQestnMapper.xml:L17-26,L150-161` |
| QustnrQestnMapper | selectPlanQestnExtyList | select(EgovMap, 중첩) | TB_COBZ_QUSTNR_PLAN_EXTY, TB_COCM_FILE | qestnPlanList collection | `\|\|`, LOWER, TO_NUMBER | | `{XML}/QustnrQestnMapper.xml:L164-181` |
| QustnrExtyMapper | list | select(EgovMap) | TB_COBZ_QUSTNR_EXTY, TB_COSY_CODE | addViewReference(extyService.list) | TO_NUMBER | | `{XML}/QustnrExtyMapper.xml:L5-19` |
| QustnrExtyMapper | insert | insert | TB_COBZ_QUSTNR_EXTY | insertExty 루프 | - | 보기 건수만큼 단건 반복 | `{XML}/QustnrExtyMapper.xml:L21-27` |
| QustnrExtyMapper | delete | delete | TB_COBZ_QUSTNR_EXTY | update/delete | - | QESTN_ID 기준 전체 삭제 | `{XML}/QustnrExtyMapper.xml:L29-32` |
| QustnrExtyMapper | unityList | select(EgovMap) | TB_COBZ_QUSTNR_EXTY | QustnrPlanServiceImpl.insertPlanQestn (설문계획) | TO_NUMBER | 이 프로그램에서는 미호출, 계획 쪽에서 사용 | `{XML}/QustnrExtyMapper.xml:L35-44`, `{Q}/QustnrPlanServiceImpl.java:L200` |

#### `${}` 사용 위치 (SQL Injection 위험)

| 파일 | 위치 | 내용 | 조치 |
|---|---|---|---|
| QustnrQestnMapper.xml / QustnrExtyMapper.xml | 없음 | `${` 검색 결과 0건 (`{XML}/*.xml` 전수 grep) | - |
| (간접) paginator 정렬 | `{GEN}/GenericController.java:L798,L805` | 요청 파라미터 sortString을 `Order.formString`으로 ORDER BY 생성. 라이브러리(com.paginator, jar 미보유)의 이스케이프 여부 확인 필요 | TO-BE에서 정렬 컬럼 화이트리스트 |

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception + pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | QustnrQestnServiceImpl, QustnrExtyServiceImpl 전체 | 서비스 클래스에 @Transactional(rollbackFor=Exception.class) | `{RES}/spring/context-transaction.xml:L26,L37` |
| 클래스 @Transactional | GenericServiceImpl에 @Transactional (중복 적용) | 상속 서비스 전체 | 하나로 정리 | `{GEN}/GenericServiceImpl.java:L26` |
| 다중 Mapper 묶음(등록) | insert: QustnrQestnMapper.insert → fileService.comFileArr(파일 저장) → QustnrExtyMapper.insert × N | 한 트랜잭션 | 동일 경계 유지. 단 파일 물리 저장은 롤백되지 않으므로 보상 처리 필요 | `{Q}/QustnrQestnServiceImpl.java:L32-40,L59-80` |
| 다중 Mapper 묶음(수정) | update: QustnrQestnMapper.update → QustnrExtyMapper.delete(전체) → insertExty | 한 트랜잭션 | 동일. 삭제 후 재입력 방식 유지 여부 결정 | `{Q}/QustnrQestnServiceImpl.java:L43-49` |
| 다중 Mapper 묶음(삭제) | delete: QustnrQestnMapper.delete → QustnrExtyMapper.delete | 한 트랜잭션 | 동일. 보기 이미지 파일(TB_COCM_FILE) 삭제 누락 → 정리 로직 추가 검토 | `{Q}/QustnrQestnServiceImpl.java:L52-56` |
| 예외 삼킴 | Controller가 EgovBizException/Exception을 catch하고 성공/실패 메시지만 flash로 전달 | insert/update/delete | 서비스 경계에서 롤백 후 @RestControllerAdvice로 오류 응답 | `{GEN}/GenericController.java:L320-331,L355-366,L412-423` |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 질문ID (QSI_n) | selectKey `MAX(TO_NUMBER(SUBSTR(QESTN_ID,5)))+1` | TB_COBZ_QUSTNR_QESTN | DB 시퀀스 또는 채번 테이블(동시성 보장) — 기존 ID 형식 `QSI_` 유지 (`{XML}/QustnrQestnMapper.xml:L80-83`) |
| 보기 순번 (EXTY_SN) | 화면 배열 순서 i+1 | TB_COBZ_QUSTNR_EXTY | 유지 (`{Q}/QustnrQestnServiceImpl.java:L68`) |
| 보기 첨부 통합ID (UNITY_ID) | unityIdGnrService.getNextStringId() + EgovFileScrty.getEncryptFile 암호화 | TB_COCM_IDGEN(UNITY_ID, prefix UI_) | 공통 파일 서비스 결정에 따름 (`{JAVA}/cocm/file/FileServiceImpl.java:L364`) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

Controller 매핑: `@RequestMapping("/cobz/qustnrqestn/*")` (`{Q}/QustnrQestnController.java:L26`). 뷰 이름은 `tilessub` + `/cobz/qustnr/` + `/QustnrQestn{List|View|Regist}` (`{GEN}/GenericController.java:L840-842,L906-915`).

#### (1) 화면에서 실제 호출하는 URL

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| QustnrQestnController(상속) | /cobz/qustnrqestn/list.do | GET/POST | String(뷰) | QustnrQestnList.jsp, model: list, ivo, qustnrQestnVO | 메뉴 진입, Regist 목록 버튼 | GET /api/qustnr/questions?page&size&srchQestnKndCdId&srchAnswerTyCdId&srchUseAt&srchTy&srchWrd | 변경 | `{GEN}/GenericController.java:L143`, `{JSP}/cobz/qustnr/QustnrQestnRegist.jsp:L233` |
| (상속) | /cobz/qustnrqestn/search.do | GET/POST | String(뷰) | QustnrQestnList.jsp | 목록 검색, 상세 목록 버튼 | (위와 동일) | 변경 | `{JSP}/cobz/qustnr/QustnrQestnList.jsp:L35`, `QustnrQestnView.jsp:L236` |
| (상속+오버라이드 addViewReference) | /cobz/qustnrqestn/view.do | GET/POST | String(뷰) | QustnrQestnView.jsp, model: elist(보기), qlist(질문+보기) | 목록 행 클릭 | GET /api/qustnr/questions/{qestnId} (질문+보기+이미지 파일ID) | 변경 | `{GEN}/GenericController.java:L203`, `{Q}/QustnrQestnController.java:L37-46`, `QustnrQestnList.jsp:L84` |
| (상속) | /cobz/qustnrqestn/regist.do | GET/POST | String(뷰) | QustnrQestnRegist.jsp | 목록·상세 등록 버튼 | 제거(React 라우트) | 제거 | `{GEN}/GenericController.java:L228`, `QustnrQestnList.jsp:L41`, `QustnrQestnView.jsp:L238` |
| (상속+addViewReference) | /cobz/qustnrqestn/modify.do | GET/POST | String(뷰) | QustnrQestnRegist.jsp | 상세 수정 버튼 | 제거(React, 상세 API 재사용) | 제거 | `{GEN}/GenericController.java:L246`, `QustnrQestnView.jsp:L240` |
| (상속, Service 오버라이드) | /cobz/qustnrqestn/insert.do | POST | ModelAndView(RedirectView → view.do) + Flash(resultCd, message) | redirect | Regist 저장(registFlag=insert) | POST /api/qustnr/questions (JSON + 보기 이미지 파일ID 배열) | 변경 | `{GEN}/GenericController.java:L308-332`, `{Q}/QustnrQestnServiceImpl.java:L32`, `QustnrQestnRegist.jsp:L321` |
| (상속, Service 오버라이드) | /cobz/qustnrqestn/update.do | POST | ModelAndView(Redirect) | redirect | Regist 저장(registFlag=update) | PUT /api/qustnr/questions/{qestnId} | 변경 | `{GEN}/GenericController.java:L343-367`, `{Q}/QustnrQestnServiceImpl.java:L43`, `QustnrQestnRegist.jsp:L321` |
| (상속, Service 오버라이드) | /cobz/qustnrqestn/delete.do | POST | ModelAndView(Redirect → list.do) | redirect | 상세 삭제 버튼 | DELETE /api/qustnr/questions/{qestnId} | 변경 | `{GEN}/GenericController.java:L407-424`, `{Q}/QustnrQestnServiceImpl.java:L52`, `QustnrQestnView.jsp:L242` |
| (상속) | /cobz/qustnrqestn/ajaxList.do | POST | ModelAndView(jsonView) | JSON {list, 페이징} | 질문 선택 팝업 페이징 | GET /api/qustnr/questions?useAt=Y | 변경 | `{GEN}/GenericController.java:L472`, `QustnrQestnPopupList.jsp:L308` |
| QustnrQestnController(추가) | /cobz/qustnrqestn/popup/list.do, /popup/search.do | POST(goPopupPost) | String(뷰) | tilespopup/cobz/qustnr/QustnrQestnPopupList, srchPage=planPopup, 10건 페이징 | 설문 계획 등록(질문 선택 팝업) | GET /api/qustnr/questions?useAt=Y&size=10 (React 모달) | 변경 | `{Q}/QustnrQestnController.java:L48-78`, `{JSP}/cobz/qustnr/QustnrPlanRegist.jsp:L326` |
| QustnrQestnController(추가) | /cobz/qustnrqestn/preview.do | POST | String(뷰) | tilespopup/cobz/qustnr/QustnrQestnPreview; srchTy=view면 qlist(계획 질문), 아니면 arrList(질문ID·순번) | 질문 목록, 설문 계획 등록·상세 | GET /api/qustnr/questions/preview?qestnIds=…  / GET /api/qustnr/plans/{planId}/questions | 변경 | `{Q}/QustnrQestnController.java:L80-112`, `QustnrQestnList.jsp:L87`, `QustnrPlanRegist.jsp:L496`, `QustnrPlanView.jsp:L238` |
| QustnrQestnController(추가) | /cobz/qustnrqestn/ajaxQestnList.do | POST | ModelAndView(jsonView) | JSON {qlist, qustnrQestnVO} | 미리보기 팝업 | GET /api/qustnr/questions/details?qestnIds=… | 변경 | `{Q}/QustnrQestnController.java:L114-127`, `QustnrQestnPreview.jsp:L151` |

#### (2) 상속으로 매핑만 되어 있고 화면에서 호출하지 않는 URL (TO-BE 미구현 대상)

| URL | 출처 | 비고 |
|---|---|---|
| listAll.do, searchAll.do, save.do, updateSttus.do, ajaxDuplChk.do, ajaxListAll.do, ajaxView.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxDelete.do, exceldown.do, exceldownJxls.do, exceldownJsp.do | `{GEN}/GenericController.java:L174,L273,L378,L436,L494,L515,L537,L572,L607,L642,L669,L697,L710,L739` | {JSP} 전체 grep 결과 `/cobz/qustnrqestn/` 호출 없음. 특히 save.do·ajaxSave.do·ajaxInsert.do 는 오버라이드되지 않은 GenericServiceImpl.save/insert(보기 저장 누락)로 동작하므로 TO-BE에서 노출 금지 |

#### (3) 화면 결함

| 내용 | 출처 | 조치 |
|---|---|---|
| 등록/수정 화면의 삭제 버튼이 `/cpsol/cm/targetdept/delete.do`(다른 업무 URL)를 호출 | `{JSP}/cobz/qustnr/QustnrQestnRegist.jsp:L238` | TO-BE에서 DELETE /api/qustnr/questions/{id} 로 바로잡음 (확인 필요: 의도된 동작 여부) |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cobz/qustnrqestn/{동작}.do | /api/qustnr/questions REST |
| 요청 파라미터 | @ModelAttribute QustnrQestnVO + 배열 파라미터(extyNmArr, extyTyCdIdArr, unityIdArr, inputBoxAtArr, qestnIdArr, qestnSnArr) | JSON @RequestBody (questions + extys[] 객체 배열) |
| 응답 형식 | Tiles JSP / jsonView(resultCd, message) | 공통 응답 { code, message, data } |
| 오류 응답 | Flash 메시지, 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds(pageNo, pageUnit 기본 20, 팝업 10) | page, size, total |
| 기존 URL 호환 | - | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver
공통 기준선 참조 (CustomInterceptor 로그인 체크·파라미터 로깅, EgovBindingInitializer, AnnotationCommandArrayArgumentResolver). 이 Controller는 `@InitBinder`에서 빈 DISALLOWED_FIELDS만 설정 (`{Q}/QustnrQestnController.java:L129-134`) → 실질적 바인딩 제한 없음(Mass Assignment 위험, TO-BE DTO로 해소).

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| Controller try-catch 후 StringUtil.exceptionMsg 로그, 화면에는 빈 목록/실패 메시지 | `{Q}/QustnrQestnController.java:L70-74,L104-108,L121-125` | @RestControllerAdvice + 업무 예외 코드 |
| SimpleMappingExceptionResolver → error.jsp | 공통 기준선 | 공통 오류 응답 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 보기 이미지 업로드 | 화면에서 `/file/fileUploadArr.do`로 업로드 후, 저장 시 `fileService.comFileArr(request, entity, "S")`가 fileVriablNmArr별로 UNITY_ID 생성(암호화)·fileSave 수행 → unityIdArr 갱신 후 TB_COBZ_QUSTNR_EXTY.UNITY_ID에 저장 (보기유형 COM_907_002일 때만) | 이미지 판단: Globals.FileImgExtsn(jpg, jpeg, gif, png, bmp). 용량 제한은 공통 Multipart 설정(확인 필요) | 공통 파일 업로드 API 선업로드 → 파일ID를 보기 DTO에 포함. `{Q}/QustnrQestnServiceImpl.java:L59-80`, `{JAVA}/cocm/file/FileServiceImpl.java:L334-412`, `{JSP}/cobz/qustnr/QustnrQestnRegist.jsp:L90,L120,L154,L166,L350` |
| 보기 이미지 조회 | /file/imageView.do?unityId=…, /file/imageFileList.do, /file/fileList.do | - | GET /api/files/{unityId} (`QustnrQestnView.jsp:L161-209`, `QustnrQestnPreview.jsp:L35-42,L193-236`) |
| 이미지 여부 판정 | SQL에서 `#{allowFile} LIKE '%'\|\|LOWER(F.FILE_EXTSN)\|\|'%'` → IMAGE_AT | - | 서비스 계층에서 확장자 비교로 이동 권장 (`{XML}/QustnrQestnMapper.xml:L139-140,L172-173`) |
| comFileArr 결함 | `vriablNmArr` null 체크 전에 `new String[vriablNmArr.length]`, 조건 `!= null \|\| !("").equals(..)` 오류 | - | 공통 파일 서비스 재작성 시 수정 (`{JAVA}/cocm/file/FileServiceImpl.java:L340,L352`) |
| 엑셀 | 해당 없음 — exceldown*.do 상속 매핑만 존재, 화면 호출 없음 | - | 미구현 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 프로젝트 공통 결정 따름 |
| 인증 전달 방식 | 공통 결정(세션 쿠키 유지 또는 JWT) |
| CSRF | 상태 변경 API(POST/PUT/DELETE)에 CSRF 토큰 적용 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 + LoginVO, CustomInterceptor가 미인증 시 /login.do forward | Spring Security 7 세션/JWT | `{JAVA}/cosy/util/CustomInterceptor.java:L169-199` |
| URL 권한 | DB 기반 URL-권한(TB_COSY_RSC, TB_COSY_MENU_RSC, TB_COSY_AUTH_MENU_RSC) → `/cobz/qustnrqestn/*` 패턴 등록 여부는 DB 데이터 확인 필요 | AuthorizationManager로 DB 권한 로딩 | `{RES}/spring/context-security.xml:L102-130` |
| 세션 사용자 조회 | VO 필드 초기화 시 `CommonVO.suserId = CommonUtil.getUserId()` → `EgovUserDetailsHelper.getAuthenticatedUser()`의 LoginVO.userId. insert/update SQL의 RGS_USER_ID/UPD_USER_ID에 #{suserId} 사용 | SecurityContextHolder 기반 현재사용자 주입(서비스 계층) — 요청 파라미터 suserId로 덮어쓰기 불가하게 | `{JAVA}/cocm/com/CommonVO.java:L126`, `{JAVA}/cosy/util/CommonUtil.java:L37-44`, `{XML}/QustnrQestnMapper.xml:L87,L99` |
| 세션 VO 보관 | @SessionAttributes(types=QustnrQestnVO.class), SessionStatus.setComplete 호출 없음 | 제거 | `{Q}/QustnrQestnController.java:L27` |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. paginator 정렬(sortString) 경로는 확인 필요 (6.2)
- [ ] Mass Assignment: DISALLOWED_FIELDS 비어 있음 → `suserId` 등 세션 유래 필드를 요청 파라미터로 덮어쓸 수 있는지 확인 필요 (`{Q}/QustnrQestnController.java:L129`, `{JAVA}/cocm/com/CommonVO.java:L126`)
- [ ] XSS: 질문명·비고·보기명 저장 후 출력. HTMLTagFilter(공통) 의존 → TO-BE에서 출력 이스케이프 책임 결정
- [ ] 파일 업로드 확장자 검증: 보기 이미지 업로드가 이미지 확장자만 허용하는지 서버 검증 확인 필요
- [ ] 오류 응답에 스택트레이스 노출 여부: 예외를 삼키므로 노출은 없으나 실패 원인 불명확
- [ ] CustomInterceptor가 모든 요청 파라미터를 INFO 로그로 남김 (`{JAVA}/cosy/util/CustomInterceptor.java:L180-185`)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | `{Q}/QustnrQestn*.java`, `QustnrExty*.java`에서 @Scheduled/Quartz/JobLauncher 검색 결과 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | HttpURLConnection/RestTemplate/메일/TrsmUtil 호출 없음 (검색 결과) |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 라이브러리 | log4j2.xml (`{RES}/log4j2.xml`) | Logback 또는 Log4j2 최신 |
| 예외 로그 | StringUtil.exceptionMsg로 로그 후 삼킴 | 공통 예외 처리 + 로그 레벨 정리 |
| 감사 로그 | 이 프로그램 고유 없음 | 공통 정책 |

## 12. 빌드·배포·운영 환경
공통 기준선 참조 (Eclipse 동적 웹 프로젝트 → Maven/Gradle, WAR → JAR/WAR 결정, Profile 분리). 이 프로그램 고유 항목 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 질문 목록 조회 응답 | AS-IS 이하 | API 비교 테스트 |
| NF-002 | 성능 | 질문 상세(qestnList 중첩 select N+1) 응답 | 보기 수 증가 시에도 AS-IS 이하 | 부하 테스트 |
| NF-003 | 정합성 | 동시 등록 시 질문ID 중복 없음 | 중복 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | QustnrQestnService insert/update/delete(보기 포함), Mapper 13개 SQL | 주요 분기(텍스트/이미지 보기, 답변유형 COM_906_003) 커버 |
| API 비교 테스트 | 목록·상세·팝업·미리보기 AS-IS/TO-BE 응답 비교 | 데이터 일치 |
| SQL 결과 비교 | 13개 SQL 결과 건수·값 비교 | 100% 일치 |
| 통합 테스트 | 설문 계획(No.89)에서 질문 선택·미리보기 연동 | 시나리오 통과 |
| 보안 점검 | 8.2 체크리스트 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | QustnrQestnController의 GenericController 상속을 제거하고 실사용 URL 11개만 명시적 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | QustnrQestnServiceImpl·QustnrExtyServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 일반 @Service로 전환한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | egovframework @Mapper를 MyBatis @Mapper로 바꾸고 EgovMap 결과를 DTO(또는 camelCase Map)로 바꾼다 | 5.1, 6.2 | TC-EGV-003 | |
| REQ-EGV-004 | BaseException/EgovBizException을 업무 예외로 대체하고 Controller의 예외 삼킴을 공통 예외 처리로 바꾼다 | 5.1, 7.4 | TC-EGV-004 | |
| REQ-EGV-005 | QustnrQestnServiceImpl의 미사용 EgovIdGnrService(unityIdGnrService) 주입을 제거한다 | 5.1 | TC-EGV-005 | |
| REQ-EGV-006 | QustnrExtyVO의 EgovProperties 정적 조회(Globals.FileImgExtsn)를 설정 주입으로 바꾼다 | 4.3, 5.1 | TC-EGV-006 | |
| REQ-DAT-001 | QustnrQestnMapper.xml 9건, QustnrExtyMapper.xml 4건 SQL을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 질문ID(QSI_n) 채번을 MAX+1에서 동시성이 보장되는 방식으로 바꾸되 ID 형식은 유지한다 | 6.2, 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 질문 등록·수정·삭제 시 질문과 보기(TB_COBZ_QUSTNR_EXTY)를 한 트랜잭션으로 처리하고 실패 시 함께 롤백한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | 질문 삭제 시 보기 이미지 첨부파일(TB_COCM_FILE) 정리 정책을 정하고 구현한다 | 6.3 | TC-DAT-004 | |
| REQ-DAT-005 | qestnList/qestnPlanList 중첩 select(N+1)를 유지하거나 조인 조회로 바꾸고 결과 구조(typeList)를 유지한다 | 6.2, 13 | TC-DAT-005 | |
| REQ-WEB-001 | 질문 목록 API(GET /api/qustnr/questions)를 페이징·검색조건(종류/답변유형/사용여부/검색어)과 함께 제공한다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 질문 상세 API는 질문, 보기 목록(elist), 질문+보기(qlist, 이미지 여부 포함)를 반환한다 | 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 질문 등록·수정·삭제 API(POST/PUT/DELETE)를 제공하고 보기는 객체 배열로 받는다 | 7.1, 7.2 | TC-WEB-003 | |
| REQ-WEB-004 | 설문 계획용 질문 선택 API(사용여부 Y만, 10건 페이징)를 제공한다 (popup/list.do, ajaxList.do 대체) | 7.1 | TC-WEB-004 | |
| REQ-WEB-005 | 미리보기 API를 질문ID 목록 기준과 계획ID 기준(PLAN_QESTN) 두 가지로 제공한다 (preview.do, ajaxQestnList.do 대체) | 7.1 | TC-WEB-005 | |
| REQ-WEB-006 | 화면에서 쓰지 않는 상속 URL 15개(save.do, ajaxSave.do, exceldown*.do 등)는 TO-BE에 노출하지 않는다 | 7.1(2) | TC-WEB-006 | |
| REQ-WEB-007 | 등록 화면 삭제 버튼의 잘못된 URL(/cpsol/cm/targetdept/delete.do)을 바로잡는다 | 7.1(3) | TC-WEB-007 | |
| REQ-WEB-008 | 보기 이미지는 공통 파일 업로드 API로 먼저 올리고 파일ID를 질문 저장 요청에 포함한다 | 7.5 | TC-WEB-008 | |
| REQ-SEC-001 | 등록자/수정자 ID는 인증 컨텍스트에서 서버가 채우며 요청 값으로 덮어쓸 수 없어야 한다 | 8.1, 8.2 | TC-SEC-001 | |
| REQ-SEC-002 | @SessionAttributes 세션 VO 보관을 제거한다 | 5.1, 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2, 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | 보기 이미지 업로드는 서버에서 이미지 확장자(jpg, jpeg, gif, png, bmp)만 허용한다 | 7.5, 8.2 | TC-SEC-004 | |
| REQ-CFG-001 | 트랜잭션 AOP(*Impl 포인트컷)를 @Transactional(rollbackFor=Exception.class)로 전환한다 | 4.2, 6.3 | TC-CFG-001 | |
| REQ-NF-001 | 동시 등록 시 질문ID 중복 0건 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 설문 계획(No.89)이 TB_COBZ_QUSTNR_EXTY·QustnrExtyMapper.unityList와 팝업/미리보기 URL에 의존 → API 변경 시 계획 기능 장애 | 상 | 중 | 계획 문서와 API 계약 동시 확정 | |
| RSK-002 | MAX+1 채번으로 동시 등록 시 PK 충돌 | 중 | 하 | 시퀀스/채번 테이블 | |
| RSK-003 | 보기 이미지 파일 저장(물리 파일)은 DB 롤백과 무관 → 고아 파일 | 하 | 중 | 선업로드+정리 배치 또는 보상 처리 | |
| RSK-004 | EgovMap→DTO 전환 시 JSON 키(camelCase) 변경으로 React 화면 불일치 | 중 | 중 | 응답 스키마 고정 및 비교 테스트 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | `/cobz/qustnrqestn/*` URL의 DB 권한(TB_COSY_RSC 등) 등록 내용 | 8.1 | 운영팀 | | 미결 | |
| 2 | 등록 화면 삭제 버튼 URL(/cpsol/cm/targetdept/delete.do)이 의도된 것인지 | 7.1 | 업무 담당 | | 미결 | |
| 3 | 질문 삭제 시 이미 설문 계획에 복사된 질문(PLAN_QESTN) 영향·삭제 허용 정책 | 6.3 | 업무 담당 | | 미결 | |
| 4 | com.paginator(OracleDialect) 라이브러리 버전과 정렬 문자열 처리 방식 (jar 미보유) | 6.2 | 개발팀 | | 미결 | |
| 5 | 보기 이미지 업로드 용량 제한 값 (공통 Multipart 설정) | 7.5 | 개발팀 | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표
템플릿 부록 A와 동일. 이 프로그램 해당: GenericController/GenericServiceImpl 상속 → 일반 @RestController/@Service, egov @Mapper → MyBatis @Mapper, EgovMap → DTO, EgovIdGnrService → 자체 채번, tx:advice → @Transactional, jsonView/Tiles → REST.

## 부록 B. 소스 분석 체크리스트 (이 프로그램 수행 결과)

- [x] extends GenericServiceImpl(EgovAbstractServiceImpl) 2건, extends GenericMapper 2건, extends GenericController 1건
- [x] EgovIdGnrService 1건(미사용), EgovMessageSource(부모) 사용, EgovProperties 1건(VO)
- [x] `${` 0건
- [x] Oracle 문법: NVL 1, SYSDATE 3, TO_NUMBER 5, `||` 다수, ROWNUM 직접 사용 0 (paginator가 생성)
- [x] tx pointcut *Impl 적용
- [x] 뷰 반환 메서드: list/search/view/regist/modify/popup/preview
- [x] javax.servlet / javax.annotation import → jakarta 전환

## 부록 C. 전환 작업 단계 (참고)
템플릿 부록 C와 동일.
