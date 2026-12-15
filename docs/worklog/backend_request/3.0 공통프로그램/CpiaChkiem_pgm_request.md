# CpiaChkiem 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 매핑서 3장 No.20)

`CpiaChkiemController`(`/cpia/chkiem/*`)는 정보보호 자율점검의 **점검항목 기준정보**(3단계 계층: 대분류-중분류-점검항목, 점검항목별 유형·대상유형·대상부서)를 관리한다. CPI_080105가 진입 메뉴이고, CPI_080102(계획관리)는 Ajax로 목록을 호출하며, CPI_080104(현황)는 계획에 복사된 스냅샷과 VO 상속으로 간접 의존한다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPI_080105 | 정보보호점검 관리 > 정보보호 자율점검 > 정보자율점검 점검항목 | 기타 (정보보호 담당 CPI_ 메뉴, ROLE_INFPT 등) | 진입 (메인 RSC `CPI_080105_01` MAIN_AT=Y) + 팝업(구분관리·정렬) | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do, mngRegist.do, ajaxSaveList.do, sortRegist.do, ajaxSortSaveList.do, ajaxSelectLevelList.do | blueit/cpms/WebContent/WEB-INF/jsp/cpia/chkiem/CpiaChkiemList.jsp:L37, L47-48, L105, L111, L118 / CpiaChkiemView.jsp:L99-102 / CpiaChkiemRegist.jsp:L156, L158, L199, L343 / CpiaChkiemMngRegist.jsp:L115, L151, L255, L257 / CpiaChkiemSortRegist.jsp:L87, L123, L173, L175 |
| CPI_080102 | 정보보호점검 관리 > 정보보호 자율점검 > 정보자율점검 계획관리 | 기타 (정보보호 담당) | 호출 (Ajax — 계획 등록 시 대상 점검항목 미리보기) | ajaxListAll.do | blueit/cpms/WebContent/WEB-INF/jsp/cpia/plan/CpiaPlanRegist.jsp:L310-325 |
| CPI_080104 | 정보보호점검 관리 > 정보보호 자율점검 > 정보자율점검 현황 | 기타 (정보보호 담당) | 간접 (URL 호출 없음 — VO 상속 + 계획 스냅샷 데이터 의존) | 없음 (현황 화면은 /cpia/excmng/*, /cpia/plan/* 만 호출) | blueit/cpms/WebContent/WEB-INF/jsp/cpia/exc/CpiaExcMngView.jsp:L12, L186, L202 (JSP·JS 전수 검색 결과 /cpia/chkiem/ 호출 0건) |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L289(CPS_080000), L291(CPS_080100), L293, L295, L296. 부서 구분: CPI_ 메뉴는 MENU_TY_CD_ID=COM_005_003이며 ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT·ROLE_INFPT에만 부여(INSERT_CPSOL_MENU.sql:L3112-3123, L3135-3152) → 관리부서(CPW)·현업(CPS) 구분 밖의 "정보보호 담당"으로 분류.
- CPI_080104 "간접" 판단 근거
  - VO 상속: `CpiaExcChkiemVO extends CpiaChkiemVO` — 현황/수행 화면의 점검결과 VO가 이 프로그램 VO를 상속(blueit/cpms/src/main/java/com/tyli/cpms/cpia/exc/CpiaExcChkiemVO.java:L10, L14). CpiaChkiemVO 필드 변경 시 컴파일·바인딩 영향.
  - 데이터: 계획 등록·수정 시 CpiaPlanMapper.copyAllItem이 TB_CPIA_CHKIEM(+_TYPE, _TARGET, _DEPT)을 TB_CPIA_PLAN_CHKIEM*로 복사(USE_AT='Y', CONNECT BY로 상위 포함). 현황 팝업(CpiaExcMngPopupView.jsp)은 스냅샷만 조회(blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/plan/CpiaPlanMapper.xml:L191-276, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/exc/CpiaExcChkiemMapper.xml:L36-66).
  - 매핑서 기재 근거(URL 호출)는 소스에서 확인되지 않음 → 확인 필요.
- **매핑서에 없는 추가 사용처**
  - JSP가 Mapper SQL을 직접 실행: CpiaChkiemRegist.jsp의 공통코드 태그가 `queryKey="com.tyli.cpms.cpia.chkiem.CpiaChkiemMapper.selectLevelList"`로 대분류·중분류 셀렉트를 그린다(CpiaChkiemRegist.jsp:L30, L34). Controller를 거치지 않는 숨은 의존 — SQL id·파라미터명(srchUseAt, srchChkiemLevel, srchUpperChkiemId) 변경 금지.
  - CPS_080103(정보자율점검 수행, 현업 CPS 메뉴): CpiaExcRegist.jsp·CpiaExcView.jsp가 CpiaExcChkiemVO(이 VO의 하위 클래스)로 점검결과를 입력·표시(INSERT_CPSOL_MENU.sql:L294, blueit/cpms/WebContent/WEB-INF/jsp/cpia/exc/CpiaExcRegist.jsp:L70, CpiaExcView.jsp:L64).
  - 대상부서 선택 팝업 호출: 등록 화면이 `/cpia/targetdept/popup/list.do`(viewType=M)를 연다(CpiaChkiemRegist.jsp:L260-270) → CpiaTargetDept_pgm_request.md 공유 현황 참조.

### 메뉴별 프로그램 조합 (CpiaChkiem · CpiaRptiem · CpiaPlan · CpiaTargetDept 교차 참조)

| 메뉴ID | CpiaChkiemController | CpiaRptiemController | CpiaPlanController | CpiaTargetDeptController | 그 외 | 근거 |
|---|---|---|---|---|---|---|
| CPI_080102 계획관리 | ajaxListAll.do (srchUseAt=Y, srchTargetTyCdIdArr, srchDeptIdArr) | ajaxListAll.do (같은 파라미터) | 진입 (CRUD) | popup/list.do(M) + popup/ajaxList.do | - | CpiaPlanRegist.jsp:L310-325, L354, L391-401 |
| CPI_080104 현황 | 간접(VO 상속·스냅샷) | 간접(스냅샷) | ajaxUpdatePeriod.do, ajaxUpdateSttus.do, IncCpiaPlanView.jsp include, CpiaPlanService 직접 호출 | 간접 | CpiaExcMngController(진입) | CpiaExcMngView.jsp:L12, L186, L202, blueit/cpms/src/main/java/com/tyli/cpms/cpia/exc/CpiaExcMngController.java:L36, L48 |
| CPI_080105 점검항목 | 진입 (14개 URL) | - | - | popup/list.do(M) | 공통코드 태그(selectLevelList 직접 실행) | CpiaChkiemRegist.jsp:L30, L34, L260-270 |
| CPI_080106 보고항목 | - | 진입 | - | popup/list.do(M) | - | CpiaRptiem_pgm_request.md |
| (참고) CPS_080103 수행 | 간접(VO 상속) | 간접 | Java 직접 호출(view, listDept) | - | CpiaExcController | blueit/cpms/src/main/java/com/tyli/cpms/cpia/exc/CpiaExcController.java:L25, L39-40 |

### 같은 URL의 메뉴별 동작 분기

| URL | 분기 파라미터 | 호출 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|---|
| /cpia/chkiem/list.do, search.do | srchTargetTyCdId(단일), srchUseAt, srchTy(cn/bup/up/dept), srchWrd | CPI_080105 | 단일 대상유형 조건 + 페이징(PageBounds) | CpiaChkiemList.jsp:L9-37, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/chkiem/CpiaChkiemMapper.xml:L81-87, L170-177 |
| /cpia/chkiem/ajaxListAll.do | **srchTargetTyCdIdArr / srchDeptIdArr 배열**, srchUseAt=Y, srchTy=""·srchWrd="" | CPI_080102 | list SQL의 배열 분기(L88-169)는 계획 화면만 사용: ① 대상유형 직접 지정 ② 지정 부서가 그 대상유형에 속함 ③ 부서 직접 지정 ④ 부서의 대상유형으로 지정 — OR 결합. 페이징 없음(listAll). 화면이 배열이 비면 null, srchTy·srchWrd를 빈 값으로 보내 세션 VO 잔존 조건을 덮어씀(단일 srchTargetTyCdId는 덮어쓰지 않음 → 15.1 RSK-002) | CpiaPlanRegist.jsp:L302-316, Mapper XML:L88-169, blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericController.java:L494-505 |
| /cpia/chkiem/ajaxSelectLevelList.do | srchUseAt, srchChkiemLevel, srchUpperChkiemId | CPI_080105 (등록 화면 / 구분관리 / 정렬 팝업) | 등록 화면은 사용 항목만(Y), 구분관리·정렬은 미사용 포함 전체 | CpiaChkiemRegist.jsp:L199, CpiaChkiemMngRegist.jsp:L115, L151, CpiaChkiemSortRegist.jsp:L87, L123 |
| /cpia/chkiem/exceldown.do | 목록 검색조건 | CPI_080105 | list가 아닌 excelList(유형 행까지 펼침) 사용 | blueit/cpms/src/main/java/com/tyli/cpms/cpia/chkiem/CpiaChkiemController.java:L44-65, Mapper XML:L182-347 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 파일이 반복되면 파일명만 표기 |
| 경로 약어 | Controller = blueit/cpms/src/main/java/com/tyli/cpms/cpia/chkiem/CpiaChkiemController.java, ServiceImpl = .../cpia/chkiem/CpiaChkiemServiceImpl.java, Mapper = .../cpia/chkiem/CpiaChkiemMapper.java, Mapper XML = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/chkiem/CpiaChkiemMapper.xml, JSP = blueit/cpms/WebContent/WEB-INF/jsp/cpia/chkiem/*.jsp, MENU SQL = blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpiaChkiemController (사용 메뉴 3개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 5개(List, View, Regist, MngRegist, SortRegist)는 React로 별도 전환. 계획관리 화면(CpiaPlanRegist)이 목록 API를 재사용 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpiaChkiemController(177줄), CpiaChkiemService(27줄), CpiaChkiemServiceImpl(127줄), CpiaChkiemMapper(35줄), CpiaChkiemVO(408줄), CpiaChkiemMapper.xml(493줄, SQL 16개), validator/cpia/chkiem/CpiaChkiem.xml(31줄) |
| 제외 범위 | 공통 베이스(GenericController/GenericServiceImpl), 대상부서 팝업(CpiaTargetDept), 계획 스냅샷 처리(CpiaPlan), 수행·현황(cpia/exc — CpiaExcChkiem*는 이름만 비슷한 별개 프로그램) |
| 전환 원칙 | 업무 로직(3단계 계층, 유형·대상유형·대상부서 일괄 재등록)은 유지 / 내부통제 점검항목(cpca/chkiem)과 공통화 검토(5.3) |
| 전제 조건 | DB 스키마(TB_CPIA_CHKIEM, _TYPE, _TARGET, _DEPT) 변경 없음 |
| 제약 사항 | 계획관리(CPI_080102)의 ajaxListAll 응답 필드(bestUpperChkiemId/Cn, upperChkiemId/Cn, chkiemId/Cn, targetTyCdNm(Sum), targetCnt, deptNm(Sum), deptCnt)를 유지해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE / RTE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS / eGovFrame 실행환경 라이브러리 |
| 점검항목(CHKIEM) | CHKIEM_LEVEL 1(대분류)·2(중분류)·3(점검항목). 목록·계획은 레벨 3만 대상 |
| 점검항목 유형(TYPE) | 점검항목별 선택지(TYPE_NM)와 준수여부 코드(OBSRT_CD_ID, 코드그룹 CPW_046) |
| 대상유형(TARGET_TY_CD_ID) | 코드그룹 CPW_030. 대상부서(TB_CPIA_TARGET_DEPT)의 분류 |
| editTy | 구분관리 일괄저장 행 구분 I(입력)/U(수정)/D(삭제) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet 6.x | 변경 | Controller.java:L7-8, ServiceImpl.java:L6 |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트 (pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | Oracle XMLAGG·ROWNUM 사용 |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpiaChkiemVO.class)` — 점검항목 화면(CPI_080105)의 검색조건이 같은 세션의 계획관리 Ajax 호출(CPI_080102)에 남음 (Controller.java:L29, 15.1 RSK-002) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpia.chkiem | 정보보호 자율점검 점검항목 기준정보 | 5 | |
| com.tyli.cpms.cpca.chkiem | 내부통제 자율점검 점검항목 (복제 원본) | 5 | 5.3 공통화 대상 |
| com.tyli.cpms.cpia.exc | 수행·현황 (CpiaExcChkiemVO가 이 VO 상속) | - | 의존 대상, 범위 외 |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | 3 | 상속 대상 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 774줄 | Controller 177, Service 27, ServiceImpl 127, Mapper 35, VO 408 |
| Controller 수 / URL 수 | 1 / 직접 선언 5개(mngRegist, ajaxSaveList, ajaxSelectLevelList, sortRegist, ajaxSortSaveList) + 오버라이드 1개(exceldown) + 상속 URL 27개 | 화면 실사용 15개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 16 (select 6, insert 4, update 2, delete 4) | ${} 0건 |
| JSP 수 | 5 | List, View, Regist, MngRegist, SortRegist |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | Controller.java:L24-25 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | Mapper.java:L7-9 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds 페이징(부모) | PageHelper 또는 직접 페이징 | 최신 | 대체 | GenericController.java:L775-805 |
| 4 | Apache POI | 미확인 | 엑셀 다운로드(ExcelUtil.excelDownload) | POI 최신 (SXSSF) | 최신 | 변경 | Controller.java:L64 |
| 5 | commons-validator | 미확인 | insert/update 서버 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpia/chkiem/CpiaChkiem.xml |
| 6 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | 공통 기준선 |
| commons-validator (egov) | 미확인 | javax 기반 | Bean Validation | CpiaChkiem.xml |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 직접 import하는 비공개 jar 없음 (검색 결과 없음) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 (*.do) | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 — 점검항목 내용(chkiemCn, 4000byte) 입력 | 출력 이스케이프(React) | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean(typeAliasesPackage com.tyli.cpms — resultType="CpiaChkiemVO" 별칭), MapperConfigurer | Mapper 스캔 | @MapperScan, type-aliases-package | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut *Impl.* | ServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| context-security.xml | secured-object-config sqlRolesAndUrl (TB_COSY_RSC 기반 regex `RSC_PTTRN.*`) | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-133 |
| context-validator.xml | beanValidator (validator/**/*.xml) | 폼 검증 `cpiaChkiemVO` | Bean Validation | 대체 | CpiaChkiem.xml:L7 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, AnnotationCommandArrayArgumentResolver(@CommandArray) | 뷰·JSON·배열 바인딩 | @RestController, @RequestBody List<DTO> | 변경 | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L32, L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.ia.chkiem.* | 라벨·메시지 | 엑셀 헤더·팝업 제목(info, upperMng, bestUpperChkiemId 등) | messages.properties | Controller.java:L48-60, L80. **현황·수행 화면(IncCpiaPlanView.jsp:L23, CpiaExc*.jsp)도 같은 키 사용** |
| message-common.properties | common.sortSn, common.useAt, common.msg.save.* | 공통 | 엑셀 헤더, 결과 메시지 | messages.properties | Controller.java:L53-54, L96, L101 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | context-datasource.xml profile | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpiaChkiemVO, CpiaChkiemService> | 상속 | Controller.java:L30 | 상속 URL 27개 + addViewReference/exceldown 오버라이드 | 상속 제거, 실사용 기능만 REST 메서드로 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | ServiceImpl.java:L18, GenericServiceImpl.java:L27 | insert/update/delete 오버라이드 후 super 호출(fileService·sanctnService 경유) | 상속 제거, 파일·결재 호출 제거(대상 아님) | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | Mapper.java:L11-12 | 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 사용 | ServiceImpl.java:L55-79, Mapper.java:L14-22 | 목록 결과, 하위 테이블 insert 파라미터 | DTO/record | 하 |
| EgovMessageSource | 주입(부모) | Controller.java:L48-60, L80, L96, L101, L138 | 메시지·엑셀 라벨 | MessageSource | 하 |
| BaseException / EgovBizException | throws / catch | Controller.java:L75-79, L102-106, L124-128, L160-164 | 예외 삼킴 | 업무 예외 + @RestControllerAdvice | 하 |
| @CommandArray (AnnotationCommandArrayArgumentResolver) | 사내 확장 | Controller.java:L94, L152 | 같은 이름 파라미터 배열 → ArrayList<VO> | @RequestBody List<DTO> | 중 |
| EgovUserDetailsHelper | 정적 호출(간접) | CommonVO.suserId = CommonUtil.getUserId() (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126) | RGS/UPD_USER_ID | SecurityContextHolder 유틸 | 중 |
| ComDefaultBeanValidator | 부모 호출 | GenericController.java:L997-1011 (insert/update) | 입력 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 공통코드 태그 | ct:comm (CommTag) | Y | 대상유형(CPW_030), 준수여부(CPW_046), **이 Mapper의 selectLevelList 직접 실행** | 공통코드 API + 점검항목 레벨 조회 API | CpiaChkiemList.jsp:L11, CpiaChkiemRegist.jsp:L30, L34, L48, L119 |
| 결재 | SanctnService | Y | GenericServiceImpl.insert/update/delete가 getSanctnId·comSanctn 호출 — sanctnVriablNm 파라미터를 보내는 화면이 없어 동작 안 함 | 호출 제거 | GenericServiceImpl.java:L110-146, blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L73-74, L104-109 |
| 첨부파일 | FileService | Y | 같은 이유로 comFile 동작 안 함(fileVriablNm 없음) | 호출 제거 | GenericServiceImpl.java:L112, L143, blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileServiceImpl.java:L56-62 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (시스템 공통) | 발주 기관 확인 필요 |
| **내부통제(cpca/chkiem)와 공통화** | ① 각각 전환 ② 공통 서비스 + 도메인 구분(INTERNAL/INFOSEC) 파라미터 ③ 공통 추상 클래스 + 테이블별 Mapper | **② 또는 ③ 권장 (미결)** | 아래 diff 결과: 로직은 동일하고 차이는 업무구분(JOB_TYPE_CD_ID) 유무·테이블 접두어·메시지 키뿐 |
| 목록 API 위치 | 점검항목 API에 유지 / 계획 화면 전용 API | 점검항목 API에 대상조건(targetTypes[], deptIds[]) 쿼리 지원, 계획 화면은 이를 재사용 | 공유 현황 |

**cpca/chkiem ↔ cpia/chkiem 소스 diff 결과** (비교 방법: `diff -w --strip-trailing-cr <(sed 's/Cpca/Cpia/g;s/cpca/cpia/g;s/CPCA/CPIA/g' cpca/...) cpia/...`)

| 파일 | 차이 | cpca 쪽 위치 | 공통화 시 처리 |
|---|---|---|---|
| Controller | ① mngRegist·sortRegist에서 `service.selectJobTypeCodeView("CPW_201")`로 업무구분을 구해 srchJobTypeCdId 설정 ② 엑셀 첫 컬럼 jobTypeCdNm(라벨 cpw.ca.planstdr.jobType) ③ 메시지 키 접두어 cpw.ca.* ↔ cpw.ia.* | blueit/cpms/src/main/java/com/tyli/cpms/cpca/chkiem/CpcaChkiemController.java:L46-49, L72-75, L140-142 | 도메인별 설정(업무구분 사용 여부, 메시지 접두어)으로 분기 |
| Service / ServiceImpl / Mapper.java | cpca에만 selectJobTypeCodeView | CpcaChkiemMapper.java:L18, CpcaChkiemServiceImpl.java:L29-32 | 공통 서비스에 optional 메서드 |
| VO | cpca에만 jobTypeCdId, jobTypeCdNm (+serialVersionUID) | CpcaChkiemVO.java:L12-13 | 공통 DTO에 nullable 필드 |
| Mapper XML | cpca: JOB_TYPE_CD_ID 컬럼 select/insert/update, `AND A.JOB_TYPE_CD_ID = #{srchJobTypeCdId}` 조건(selectLevelList는 **무조건**, list/excelList는 if), 정렬에 JOB_TYPE_CD_ID 선두, selectJobTypeCodeView SQL. 테이블 TB_CPCA_* ↔ TB_CPIA_*. 채번 접두어는 둘 다 'CGI_'(테이블이 달라 충돌 없음) | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/chkiem/CpcaChkiemMapper.xml:L9, L17, L24-35, L104-106, L424-434 | 테이블명 동적 치환(${})은 금지 → Mapper XML 2벌 유지 + 공통 Java 서비스, 또는 MyBatis databaseId/namespace 분리 |
| JSP | 경로·키만 다름 (확인 필요: 화면 문구·버튼 차이 전수 비교 안 함) | jsp/cpca/chkiem/* | React 공통 컴포넌트 + 도메인 props |

- 결론: cpia/chkiem은 cpca/chkiem에서 업무구분(JOB_TYPE_CD_ID)을 제거한 **복제본**이다. 버그도 함께 복제되어 있다(예: 7.1(B)의 상속 URL 실패, 8.1의 서버 검증 누락). TO-BE에서는 Java 계층을 하나로 합치고 SQL만 도메인별로 두는 안을 권장한다. CpcaChkiem_pgm_request.md(작성 완료본)와 같은 요구사항 ID 체계로 추적할 것.

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 DataSource 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpia/chkiem/CpiaChkiemMapper.xml | MyBatis | CpiaChkiemMapper | 16 | XMLAGG/XMLELEMENT/EXTRACT 문자열 집계, ROWNUM=1 스칼라 서브쿼리, NVL, SYSDATE, TO_CHAR, `||` | MyBatis 유지, XMLAGG→LISTAGG 검토(4000byte 제한 주의) | 중 | Mapper XML 전체 |

SQL id별 목록

| SQL id | 종류 | 호출 경로 | 테이블 | Oracle 종속 문법 | ${} | 출처 |
|---|---|---|---|---|---|---|
| selectLevelList | select | mngRegist, ajaxSelectLevelList, **JSP ct:comm 직접** | TB_CPIA_CHKIEM | 스칼라 서브쿼리 | 없음 | Mapper XML:L6-23 |
| list | select | list/search(페이징), ajaxListAll(계획관리), listAll | TB_CPIA_CHKIEM(자기조인 3단), _TARGET, _DEPT, TB_CPIA_TARGET_DEPT, TB_COSY_PSN_DEPT(_HIST), TB_COSY_CODE | XMLAGG, ROWNUM, UPPER LIKE `'%'||…||'%'` | 없음 | Mapper XML:L26-179 |
| excelList | select | exceldown | list + TB_CPIA_CHKIEM_TYPE | 동일 | 없음 | Mapper XML:L182-347 |
| view | select | view, modify | TB_CPIA_CHKIEM, _TARGET, TB_COSY_CODE | XMLAGG, TO_CHAR | 없음 | Mapper XML:L349-381 |
| insert | insert (selectKey) | insert.do, ajaxSaveList(I) | TB_CPIA_CHKIEM | `'CGI_'||(NVL(MAX(TO_NUMBER(SUBSTR(...))),0)+1)`, SYSDATE | 없음 | Mapper XML:L383-392 |
| update | update | update.do, ajaxSaveList(U) | TB_CPIA_CHKIEM | SYSDATE | 없음 | Mapper XML:L394-404 |
| delete | delete | delete.do, ajaxSaveList(D) | TB_CPIA_CHKIEM | - | 없음 | Mapper XML:L406-409 |
| listType / insertType / deleteType | select/insert/delete | addViewReference / saveChkiem / deleteChkiem | TB_CPIA_CHKIEM_TYPE | - | 없음 | Mapper XML:L412-436 |
| insertTarget / deleteTarget | insert/delete | saveChkiem / deleteChkiem | TB_CPIA_CHKIEM_TARGET | - | 없음 | Mapper XML:L439-450 |
| listDept / insertDept / deleteDept | select/insert/delete | addViewReference / saveChkiem / deleteChkiem | TB_CPIA_CHKIEM_DEPT, TB_CPIA_TARGET_DEPT, TB_COSY_PSN_DEPT | - (listDept의 TB_CPIA_TARGET_DEPT 조인에 DEL_AT 조건 없음) | 없음 | Mapper XML:L453-484 |
| sortUpdate | update | ajaxSortSaveList | TB_CPIA_CHKIEM | - (UPD_DT/UPD_USER_ID 갱신 안 함) | 없음 | Mapper XML:L487-491 |

- **GenericMapper 메서드 중 XML에 없는 id**: duplchk, save, updateSttus → 상속 URL ajaxDuplChk.do, save.do, ajaxSave.do, updateSttus.do, ajaxUpdateSttus.do 호출 시 MyBatis BindingException(7.1(B)). 출처: blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericMapper.java:L17-25.
- **SQL Injection (${})**: 0건 (Mapper XML 전수 검색). 정렬은 GenericServiceImpl의 sortString → PageBounds(Order.formString) 경로로 paginator가 ORDER BY를 만든다(GenericServiceImpl.java:L63-77) — 파라미터 sortString 검증 여부는 확인 필요(시스템 공통).
- 단일 String 파라미터: deleteType/deleteTarget/deleteDept는 `String chkiemId`를 넘기고 XML에서 `#{chkiemId}`로 받음(단일 파라미터라 이름 무관하게 동작) — TO-BE에서 @Param 명시 (ServiceImpl.java:L120-124).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, *Impl.* | insert(본체 + 유형N + 대상유형M + 부서K), update(하위 3종 삭제→재등록→본체 수정), delete(하위 3종 삭제→본체), saveList(행별 I/U/D), saveSortList 각 1 트랜잭션 | @Transactional | ServiceImpl.java:L59-124 |
| 어노테이션 | GenericServiceImpl @Transactional (중복) | 동일 | 하나로 통일 | GenericServiceImpl.java:L26 |
| 예외 삼킴 | Controller가 예외를 잡아 메시지로 응답. ajaxSaveList/ajaxSortSaveList는 EgovBizException이면 메시지 미설정(실패 기본 메시지) | 서비스 경계에서는 전파되어 롤백됨 | @RestControllerAdvice | Controller.java:L102-106, L160-164 |
| 순서 의존 | update는 하위 테이블을 먼저 지우고 다시 넣은 뒤 본체 update | 본체 update 0건이어도 하위는 재생성 | 존재 검사 후 처리 | ServiceImpl.java:L72-77 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 점검항목 ID | selectKey `'CGI_' || MAX(숫자부)+1` (BEFORE) | TB_CPIA_CHKIEM | 동시 등록 시 PK 충돌 가능 → DB 시퀀스 또는 채번 테이블(EgovTableIdGnr 대체). 기존 ID 형식 'CGI_n' 유지 (Mapper XML:L384-386) |
| 유형 순번 | 화면 배열 순서 i+1 | TB_CPIA_CHKIEM_TYPE.TYPE_SN | 유지 (ServiceImpl.java:L74-78) |
| 내부통제와 접두어 | cpca도 'CGI_' (테이블 별도) | TB_CPCA_CHKIEM | 공통화 시 테이블 분리 유지하면 충돌 없음 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpia/chkiem/*")` (Controller.java:L28). 뷰 규칙: `tilessub/cpia/chkiem/CpiaChkiem{List|View|Regist}`, 팝업 `tilespopup/cpia/chkiem/CpiaChkiem{MngRegist|SortRegist}` (GenericController.java:L836-854, Controller.java:L81, L139).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cpia/chkiem/list.do | GET/POST | String(뷰) | CpiaChkiemList (list, 페이징) | 메뉴 진입, 팝업 저장 후 opener 이동 (CPI_080105) | GET /api/cpia/check-items?targetType&useAt&srchTy&srchWrd&page&size | 변경 | GenericController.java:L143-164, MngRegist.jsp:L257 |
| 상속 search | /cpia/chkiem/search.do | GET/POST | String(뷰) | 동일 | List.jsp:L37, View.jsp:L99 | 위와 동일 | 변경 | GenericController.java:L143 |
| 상속 view | /cpia/chkiem/view.do | GET/POST | String(뷰) | CpiaChkiemView (+dlist 대상부서, ilist 유형) | List.jsp:L118, insert/update 후 리다이렉트 | GET /api/cpia/check-items/{chkiemId} (types[], targetTypes[], depts[] 포함) | 변경 | GenericController.java:L203-218, Controller.java:L37-41 |
| 상속 regist | /cpia/chkiem/regist.do | GET/POST | String(뷰) | CpiaChkiemRegist | List.jsp:L47, View.jsp:L100 | 제거 (React 라우팅) | 제거 | GenericController.java:L228-236 |
| 상속 modify | /cpia/chkiem/modify.do | GET/POST | String(뷰) | CpiaChkiemRegist (+dlist, ilist) | View.jsp:L101 | 상세 API 재사용 | 제거 | GenericController.java:L246-261 |
| 상속 insert | /cpia/chkiem/insert.do | POST | ModelAndView(Redirect) | validateCheck(cpiaChkiemVO) → insert(본체+유형+대상유형+부서) → redirect view.do | Regist.jsp:L343 | POST /api/cpia/check-items | 변경 | GenericController.java:L308-332, ServiceImpl.java:L65-70 |
| 상속 update | /cpia/chkiem/update.do | POST | ModelAndView(Redirect) | validateCheck → 하위 재등록 + 본체 수정 → redirect view.do | Regist.jsp:L343 | PUT /api/cpia/check-items/{chkiemId} | 변경 | GenericController.java:L343-367, ServiceImpl.java:L72-77 |
| 상속 delete | /cpia/chkiem/delete.do | POST | ModelAndView(Redirect) | 하위 3종 + 본체 물리 삭제 → redirect list.do | View.jsp:L102, Regist.jsp:L158 | DELETE /api/cpia/check-items/{chkiemId} | 변경 | GenericController.java:L407-424, ServiceImpl.java:L79-83 |
| **오버라이드** exceldown | /cpia/chkiem/exceldown.do | GET/POST | void(엑셀) | excelList → POI 9컬럼 | List.jsp:L48 | GET /api/cpia/check-items/excel | 변경 | Controller.java:L44-65 |
| **추가** mngRegist | /cpia/chkiem/mngRegist.do | GET/POST | String(팝업 뷰) | CpiaChkiemMngRegist (레벨1 목록, POPUP_TITLE) | List.jsp:L105 | 제거 (React 모달) + 레벨 목록 API 재사용 | 제거 | Controller.java:L67-82 |
| **추가** ajaxSaveList | /cpia/chkiem/ajaxSaveList.do | POST | jsonView | {resultCd, message} — editTy I/U/D 일괄 | MngRegist.jsp:L255 | PUT /api/cpia/check-items/categories (body: [{id, cn, level, upperId, useAt, sortSn, op}]) | 변경 | Controller.java:L93-110, ServiceImpl.java:L33-49 |
| **추가** ajaxSelectLevelList | /cpia/chkiem/ajaxSelectLevelList.do | POST | jsonView | {list} | Regist.jsp:L199, MngRegist.jsp:L115, L151, SortRegist.jsp:L87, L123 | GET /api/cpia/check-items/levels?level&upperId&useAt | 변경 | Controller.java:L115-131 |
| **추가** sortRegist | /cpia/chkiem/sortRegist.do | GET/POST | String(팝업 뷰) | CpiaChkiemSortRegist | List.jsp:L111 | 제거 (React 모달) | 제거 | Controller.java:L134-140 |
| **추가** ajaxSortSaveList | /cpia/chkiem/ajaxSortSaveList.do | POST | jsonView | {resultCd, message} | SortRegist.jsp:L173 | PATCH /api/cpia/check-items/sort (body: [{id, sortSn}]) | 변경 | Controller.java:L151-168, ServiceImpl.java:L51-62 |
| 상속 ajaxListAll | /cpia/chkiem/ajaxListAll.do | POST | jsonView | {list} (페이징 없음) | **CPI_080102** CpiaPlanRegist.jsp:L325 | **메뉴 공통** GET /api/cpia/check-items?useAt=Y&targetTypes[]&deptIds[] (페이징 선택) | 변경 | GenericController.java:L494-505 |

**(B) 상속·선언으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxList.do, ajaxView.do | 목록/상세 | 동작함 | 제거 |
| save.do, ajaxSave.do | save | XML `save` id 없음 → 실패 | 제거 |
| ajaxInsert.do, ajaxUpdate.do | 입력/수정 | 동작(검증 포함) | 제거 |
| updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | 상태/중복 | XML id 없음 → 실패 | 제거 |
| ajaxDelete.do | 삭제 | 동작, URL 권한 미등록(8.1) | 제거, 즉시 차단 권장 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿/JSP 없음 | 제거 |
| popup/list.do, popup/search.do | (RSC 등록만) | TB_COSY_RSC CPI_080105_12·13에 등록되어 있으나 **Controller에 매핑 없음 → 404**. cpca 쪽에도 없음 | 권한 데이터 정리 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpia/chkiem/{동작}.do | /api/cpia/check-items REST (공통화 시 /api/{domain}/check-items) |
| 요청 파라미터 | @ModelAttribute VO + @SessionAttributes, @CommandArray 배열 | JSON DTO, 조회는 Query Param, 세션 상태 없음 |
| 응답 형식 | Tiles JSP, Redirect+Flash, jsonView | 공통 응답 { code, message, data } |
| 오류 응답 | 예외 삼킴 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds(list), 없음(ajaxListAll) | page, size (계획 미리보기는 전체) |
| 날짜 | UPD_DT 'YYYY-MM-DD' | 유지 여부 프론트 합의 |
| API 문서화 | 없음 | springdoc-openapi |
| 기존 URL 호환 | | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | URI 로깅, 메뉴ID 세션 저장, SysLog | *.do | HandlerInterceptor/AOP | dispatcher-servlet.xml:L40 |
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | @CommandArray ArrayList<CpiaChkiemVO> | ajaxSaveList, ajaxSortSaveList | @RequestBody List<DTO> | dispatcher-servlet.xml:L32, Controller.java:L94, L152 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 금지 필드 없음 → suserId 등 모든 필드 바인딩 | 이 Controller | DTO로 제한 | Controller.java:L170-175 |
| @SessionAttributes | 세션 | VO 세션 보관 | 이 Controller | 제거 | Controller.java:L29 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice (dispatcher-servlet.xml:L79) |
| Controller try/catch 삼킴 | mngRegist·ajaxSelectLevelList 실패 시 빈 목록으로 정상 응답 (Controller.java:L75-79, L124-128) | 예외 전파 + 공통 처리 |
| 검증 실패 | insert/update는 VALIDATE + Regist 뷰 재표시. ajaxSaveList/ajaxSortSaveList는 **서버 검증 없음** | 400 + 필드 오류 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | exceldown 오버라이드, ExcelUtil.excelDownload(POI). 컬럼 9개: bestUpperChkiemCn, upperChkiemCn, chkiemCn, targetTyCdNmSum, deptNmSum, sortSn, useAtNm, typeNm, obsrtCdNm (유형 행 단위로 펼침) | 전체 건 | POI SXSSF 스트리밍 (Controller.java:L44-65) |
| 첨부파일 | 해당 없음 (fileVriablNm 파라미터 없음) | - | - |
| 엑셀 업로드 | 해당 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거. 계획 화면 미리보기는 매 요청 독립 조회 |
| 팝업 | 구분관리·정렬 팝업은 React 모달, 저장 후 opener 새로고침 대신 상태 갱신 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 (공통) | context-security.xml |
| URL 권한 등록 (CPI_080105) | TB_COSY_RSC CPI_080105_01~14: list, search, view, regist, modify, insert, update, delete, exceldown, mngRegist, ajaxSaveList, popup/list, popup/search, ajaxListAll. MENU_RSC는 CPI_080105에만 01~14 연결 | REST 경로별 권한 재매핑 | MENU SQL:L673-686, L2053-2066 |
| **미등록 URL** | ajaxSelectLevelList.do, sortRegist.do, ajaxSortSaveList.do 및 미사용 상속 URL(ajaxDelete.do, ajaxUpdate.do, ajaxInsert.do 등)은 TB_COSY_RSC에 없음. sqlRolesAndUrl은 등록된 RSC_PTTRN만 regex로 보호 → 미등록 URL은 로그인 사용자 누구나 호출 가능(확인 필요: egov-security 미매칭 URL 기본 정책) | 모든 API 명시 권한, 기본 거부 | context-security.xml:L106-133 |
| 메뉴 간 권한 의존 | CPI_080102(계획관리)가 호출하는 ajaxListAll.do(CPI_080105_14)는 CPI_080105 메뉴에만 연결. CPI_ 메뉴를 가진 역할(ADMIN·MANAGE·CNFIT·INFPT)이 두 메뉴를 모두 갖기 때문에 동작 | TO-BE에서 목록 API를 계획관리 권한에도 명시 연결 | MENU SQL:L2024-2033, L2066, L3112-3123 |
| 세션 사용자 | VO 생성 시 suserId = CommonUtil.getUserId() → RGS/UPD_USER_ID | 서버에서 인증 정보로 설정 | CommonVO.java:L126, Mapper XML:L390, L402 |
| **사용자 ID 위조 가능성** | DISALLOWED_FIELDS 빈 배열 + CommonVO.setSuserId public → insert/update 요청에 `suserId` 파라미터를 넣으면 RGS/UPD_USER_ID 변조 가능 (확인 필요: 바인딩 순서) | DTO에서 제외 | Controller.java:L170-175, CommonVO.java:L581-583 |
| **화면 제어만 있는 검증** | ① 구분관리 팝업에서 하위가 있는 대분류·중분류 삭제를 JS로만 막음(lowerCnt>0이면 삭제 버튼 숨김·alert) — 서버 saveList는 검사 없이 delete → 고아 항목 발생 가능 ② 하위가 있는 항목의 사용여부 변경을 select disabled로만 막음 ③ ajaxSaveList/ajaxSortSaveList 입력값 서버 검증 없음 | 서버에서 하위 존재·필수값 검증 | CpiaChkiemMngRegist.jsp:L54, L60-61, L207-213, ServiceImpl.java:L33-49 |
| 데이터 권한 | 없음 (부서·사용자별 제한 없음) | 요건 확인 필요 | - |

### 8.2 보안 취약점 점검

- [x] SQL Injection: Mapper XML `${}` 0건 (6.2)
- [ ] XSS: 점검항목 내용·유형명은 HTMLTagFilter 치환 의존. TO-BE React 출력 이스케이프
- [ ] CSRF: 상태 변경 URL이 GET도 허용(@RequestMapping 메서드 미지정)
- [ ] 미등록 URL(ajaxSortSaveList.do, ajaxDelete.do 등) 권한 우회 (8.1)
- [ ] suserId 바인딩 (8.1)
- [ ] 오류 메시지에 예외 문구 노출 (GenericController.java:L971-982, Controller.java:L105)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 (직접) | - | - | 이 패키지에 @Scheduled·Quartz·배치 Bean 없음 (검색 결과 0건) | - | - | - | - |
| (간접) 정보보호점검 정기 월별 점검계획 생성 | cpiaPlanBatchController → CpiaPlanService.batchInsert → copyAllItem이 TB_CPIA_CHKIEM* 복사 | 배치 등록 정보(USE_AT='N') | 사용 중인 점검항목을 월 계획에 스냅샷 | TB_CPIA_PLAN_CHKIEM* | CpiaPlan 문서 9장 | 점검항목 테이블 구조 변경 시 배치 SQL 동시 수정 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L443, CpiaPlanMapper.xml:L191-276 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | HttpURLConnection/RestTemplate/메일/결재 업무 연동 없음 (검색 결과 0건). GenericServiceImpl이 형식상 comSanctn을 호출하나 sanctnVriablNm을 보내는 화면 없음 | - | 호출 제거 | GenericServiceImpl.java:L110-146 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (Controller.java:L76-78, L103, L125-127) | SLF4J, 공통 예외 처리 |
| 접속·감사 로그 | CustomInterceptor SysLog | 감사 로그 이관 |
| 변경 이력 | 없음 (물리 삭제, sortUpdate는 UPD_DT도 갱신 안 함) | 기준정보 변경 이력 요건 확인 필요 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse, WAR, 수동 (공통 기준선) | 시스템 공통 문서 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 목록 SQL은 행마다 XMLAGG 스칼라 서브쿼리 4~6개 실행 — 점검항목 수 증가 시 응답 저하 | AS-IS 이하 | 운영 건수로 실행계획 비교 |
| NF-002 | 호환 | 계획관리(CPI_080102) 미리보기 결과가 계획 저장 후 스냅샷(copyAllItem)과 같은 항목 집합이어야 함 | 100% 일치 | 14.1 비교 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | ServiceImpl insert/update/delete/saveList/saveSortList, Mapper 16개 | 하위 테이블 재등록 정합성 |
| API 비교 테스트 | list(단일 대상유형), ajaxListAll(배열 4분기 조합: 유형만/부서만/둘 다)를 AS-IS·TO-BE에 같은 요청 | 결과 행 일치 |
| 공유 회귀 | CPI_080105 수정 후 CPI_080102 미리보기·계획 저장, CPI_080104/CPS_080103 화면(CpiaExcChkiemVO) 동작 | 시나리오 통과 |
| 공통화 회귀 | cpca/chkiem과 공통 서비스로 합칠 경우 양쪽 결과 비교 | 일치 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController/GenericServiceImpl 상속을 제거하고 화면 실사용 URL 15개만 REST API로 제공한다 | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | @CommandArray 배열 바인딩을 @RequestBody List<DTO>로 대체한다 | 5.1, 7.3 | TC-EGV-002 | |
| REQ-EGV-003 | 내부통제(cpca/chkiem)와 Java 계층을 공통화하고 도메인(업무구분 사용 여부, 테이블, 메시지 접두어)만 분기한다. 공통화 여부는 15.2-1에서 결정 | 5.3 | TC-EGV-003 | |
| REQ-DAT-001 | Mapper SQL 16개를 MyBatis 3.5로 이관하고 AS-IS와 결과가 같아야 한다 (XMLAGG 결과 문자열 포함) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 점검항목 ID 채번(MAX+1)을 동시성 안전한 방식으로 바꾸되 'CGI_n' 형식을 유지한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | insert/update/delete/saveList는 하위 3종(유형·대상유형·부서)과 한 트랜잭션으로 처리한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | JSP ct:comm이 직접 실행하던 selectLevelList를 레벨 조회 API로 대체하고 SQL id 의존을 제거한다 | 공유 현황, 5.2 | TC-DAT-004 | |
| REQ-WEB-001 | 목록 API는 단일 대상유형(점검항목 메뉴)과 대상유형·부서 배열(계획관리 메뉴)을 모두 지원하는 **메뉴 공통 API**로 설계하고 응답 필드를 유지한다 | 공유 현황 분기표, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | XML id가 없는 상속 URL(save, updateSttus, duplchk 계열)과 미사용 URL을 제공하지 않는다 | 7.1(B) | TC-WEB-002 | |
| REQ-WEB-003 | @SessionAttributes를 제거해 메뉴 간 검색조건 잔존을 없앤다 | 2.2, 15.1 RSK-002 | TC-WEB-003 | |
| REQ-WEB-004 | 엑셀 다운로드 9컬럼(유형 행 펼침)을 유지한다 | 7.5 | TC-WEB-004 | |
| REQ-SEC-001 | 모든 API에 권한 규칙을 명시하고, 목록 API는 점검항목·계획관리 두 메뉴 권한에 모두 연결한다(메뉴별 권한 분리) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | RGS/UPD_USER_ID는 요청 파라미터가 아닌 인증 정보로 설정한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 하위가 있는 구분 삭제 금지·필수값 검증을 서버에서 수행한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | Controller 매핑이 없는 RSC(popup/list, popup/search)를 권한 데이터에서 정리한다 | 7.1(B), 8.1 | TC-SEC-004 | |
| REQ-NF-001 | 목록 SQL 성능이 AS-IS 이하여야 한다 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향** — list SQL·응답 필드를 점검항목 화면(CPI_080105) 기준으로 바꾸면 계획관리(CPI_080102) 미리보기가 깨짐. 특히 배열 분기(L88-169)는 계획 화면만 쓰므로 점검항목 화면 테스트로는 회귀가 드러나지 않음. 또 미리보기 조건과 CpiaPlanMapper.copyAllItem의 START WITH 조건(4개 UNION)이 같아야 하는데 두 곳에 따로 구현되어 있어 한쪽만 고치면 "미리보기와 실제 계획 항목 불일치" 발생 | 상 | 중 | 대상 항목 선정 조건을 한 곳(서비스 메서드 또는 SQL 조각)으로 모으고 두 메뉴 회귀 테스트를 묶음 | |
| RSK-002 | **공유로 인한 변경 영향(세션)** — @SessionAttributes로 CPI_080105에서 고른 단일 대상유형(srchTargetTyCdId)·srchUseAt이 세션 VO에 남아 CPI_080102 ajaxListAll에 함께 적용될 수 있음. 계획 화면은 srchTy·srchWrd·srchUseAt만 덮어씀 (확인 필요: jQuery null 배열 직렬화와 Spring String[] 바인딩 결과) | 중 | 중 | TO-BE에서 세션 제거, AS-IS 운영 중에는 계획 화면에서 srchTargetTyCdId도 초기화 | |
| RSK-003 | **공유로 인한 변경 영향(VO)** — CpiaExcChkiemVO가 이 VO를 상속하므로 필드명 변경·삭제 시 현황(CPI_080104)·수행(CPS_080103) 화면 바인딩이 깨짐 | 중 | 중 | DTO 분리 시 exc 쪽 DTO를 별도로 정의 | |
| RSK-004 | **공유로 인한 변경 영향(메시지 키)** — cpw.ia.chkiem.* 키를 IncCpiaPlanView.jsp(현황·수행 include)도 사용 | 하 | 중 | 키 변경 금지 또는 동시 변경 | |
| RSK-005 | 구분 삭제 서버 검증 부재로 고아 점검항목 발생 → 목록 INNER JOIN에서 사라짐 | 중 | 하 | REQ-SEC-003 | |
| RSK-006 | cpca와 복제 관계를 모른 채 한쪽만 수정 → 두 도메인 동작 불일치 | 중 | 상 | 5.3 공통화 결정, 수정 시 양쪽 diff 확인 절차 | |
| RSK-007 | 채번 MAX+1 동시성 → PK 충돌 | 하 | 하 | REQ-DAT-002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | cpca/cpia 점검항목 공통화 방식(공통 서비스 + 도메인 파라미터 / 별도 유지) | 5.3 | 아키텍트·업무 담당 | | 미결 | |
| 2 | 매핑서의 CPI_080104 사용 근거 (소스상 URL 호출 없음) | 공유 현황 | 매핑서 작성자 | | 미결 | |
| 3 | egov-security에서 TB_COSY_RSC 미등록 URL 기본 정책(허용/거부) | 8.1 | 보안 담당 | | 미결 | |
| 4 | 정보보호 점검항목에 업무구분(JOB_TYPE_CD_ID)이 정말 불필요한지(의도적 제거인지) | 5.3 | 업무 담당 | | 미결 | |
| 5 | 전자정부 표준프레임워크 유지 의무 | 5.3 | 발주 기관 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 + @SessionAttributes | @RestController (세션 없음) |
| GenericServiceImpl(EgovAbstractServiceImpl) | @Service + @Transactional (cpca와 공통 서비스 검토) |
| @CommandArray ArrayList<VO> | @RequestBody List<DTO> |
| EgovMap | DTO/record |
| ExcelUtil(POI) | POI SXSSF |
| commons-validator(CpiaChkiem.xml) | Bean Validation (@NotBlank chkiemCn ≤4000byte, @NotNull sortSn 정수 등) |
| ct:comm queryKey=…selectLevelList | GET /api/cpia/check-items/levels |
| javax.servlet | jakarta.servlet |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController/GenericServiceImpl(EgovAbstractServiceImpl) — 5.1
- [x] egov @Mapper, EgovMap, BaseException/EgovBizException — 5.1
- [x] EgovIdGnrService 미사용, selectKey MAX+1 — 6.4
- [x] ${} 0건, ROWNUM·NVL·XMLAGG 사용 — 6.2
- [x] HttpSession 직접 사용 없음, @SessionAttributes 사용 — 7.3
- [x] 배치·외부연계 없음 — 9, 10
- [x] cpca/chkiem diff — 5.3

## 부록 C. 전환 작업 단계 (이 프로그램)

1. cpca/cpia 공통화 방식 결정(15.2-1)
2. DTO 정의(점검항목, 유형, 대상유형, 대상부서, 구분 일괄저장, 정렬) — CpiaExcChkiemVO 상속 관계 분리
3. Mapper 이관(16개) + 결과 비교
4. REST API 구현(목록은 메뉴 공통 파라미터), 권한 매핑
5. 계획관리(CPI_080102) 미리보기·계획 저장, 현황·수행 화면 회귀 테스트
