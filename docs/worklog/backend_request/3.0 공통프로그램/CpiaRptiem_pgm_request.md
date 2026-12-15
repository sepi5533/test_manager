# CpiaRptiem 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 매핑서 3장 No.21)

`CpiaRptiemController`(`/cpia/rptiem/*`)는 정보보호 자율점검의 **보고항목 기준정보**(3단계 계층: 대분류-중분류-보고항목, 보고항목별 세부항목·의무여부·첨부여부·대상유형·대상부서)를 관리한다. 구조는 CpiaChkiemController와 같다(아래 diff). CPI_080106이 진입 메뉴, CPI_080102(계획관리)는 Ajax 목록 호출, CPI_080104(현황)는 계획 스냅샷으로 간접 의존한다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPI_080106 | 정보보호점검 관리 > 정보보호 자율점검 > 정보자율점검 보고항목 | 기타 (정보보호 담당 CPI_ 메뉴, ROLE_INFPT 등) | 진입 (메인 RSC `CPI_080106_01` MAIN_AT=Y) + 팝업(구분관리·정렬) | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do, mngRegist.do, ajaxSaveList.do, sortRegist.do, ajaxSortSaveList.do, ajaxSelectLevelList.do | blueit/cpms/WebContent/WEB-INF/jsp/cpia/rptiem/CpiaRptiemList.jsp:L38, L48-49, L113, L119, L125 / CpiaRptiemView.jsp:L108-111 / CpiaRptiemRegist.jsp:L159, L161, L201, L345 / CpiaRptiemMngRegist.jsp:L114, L150, L254, L256 / CpiaRptiemSortRegist.jsp:L87, L123, L173, L175 |
| CPI_080102 | 정보보호점검 관리 > 정보보호 자율점검 > 정보자율점검 계획관리 | 기타 (정보보호 담당) | 호출 (Ajax — 계획 등록 시 대상 보고항목 미리보기) | ajaxListAll.do | blueit/cpms/WebContent/WEB-INF/jsp/cpia/plan/CpiaPlanRegist.jsp:L310-316, L354 |
| CPI_080104 | 정보보호점검 관리 > 정보보호 자율점검 > 정보자율점검 현황 | 기타 (정보보호 담당) | 간접 (URL 호출 없음 — 계획 스냅샷 데이터·메시지 키 의존) | 없음 | blueit/cpms/WebContent/WEB-INF/jsp/cpia/exc/CpiaExcMngView.jsp (JSP·JS 전수 검색 결과 /cpia/rptiem/ 호출 0건), CpiaExcMngPopupView.jsp:L45, L100-114 |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L293, L295, L297. 부서 구분 근거는 CpiaChkiem_pgm_request.md와 같음(CPI_ 메뉴는 ROLE_ADMIN·MANAGE·CNFIT·INFPT 전용, INSERT_CPSOL_MENU.sql:L3112-3123).
- CPI_080104 "간접" 판단 근거: 계획 등록·수정 시 CpiaPlanMapper.copyAllItem이 TB_CPIA_RPTIEM(+_DETAIL, _TARGET, _DEPT)을 TB_CPIA_PLAN_RPTIEM*로 복사하고(USE_AT='Y', CONNECT BY, ATCH_AT 포함), 현황 팝업은 그 스냅샷(TB_CPIA_PLAN_RPTIEM, _DETAIL)과 수행 결과(TB_CPIA_EXC_RPTIEM*)만 조회한다. 화면 라벨은 이 프로그램의 메시지 키 cpw.ia.rptiem.*를 그대로 사용. 출처: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/plan/CpiaPlanMapper.xml:L278-361, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/exc/CpiaExcRptiemMapper.xml:L15-16, L31, L62-66. 매핑서의 URL 사용 근거는 확인 필요.
- **매핑서에 없는 추가 사용처**
  - JSP가 Mapper SQL 직접 실행: CpiaRptiemRegist.jsp의 공통코드 태그 `queryKey="com.tyli.cpms.cpia.rptiem.CpiaRptiemMapper.selectLevelList"` (CpiaRptiemRegist.jsp:L30, L34).
  - CPS_080103(정보자율점검 수행, 현업 CPS): 수행 화면이 보고항목 스냅샷의 ATCH_AT(첨부 필요 여부)·DETAIL(세부항목)로 입력 폼을 구성(CpiaExcRegist.jsp, blueit/cpms/src/main/java/com/tyli/cpms/cpia/exc/CpiaExcServiceImpl.java:L64-83). 기준정보의 ATCH_AT·DLTY_CD_ID 의미를 바꾸면 수행 화면 동작이 바뀜.
  - 대상부서 선택 팝업: CpiaRptiemRegist.jsp:L262-272 → CpiaTargetDept_pgm_request.md 참조.
  - Java 직접 참조: 다른 패키지에서 CpiaRptiemService/Mapper/VO 참조 없음 (검색 결과 0건). CpiaChkiem과 달리 VO 상속도 없음.

### 메뉴별 프로그램 조합 (교차 참조)

| 메뉴ID | CpiaRptiemController | CpiaChkiemController | CpiaPlanController | CpiaTargetDeptController | 근거 |
|---|---|---|---|---|---|
| CPI_080102 계획관리 | ajaxListAll.do (srchUseAt=Y, srchTargetTyCdIdArr, srchDeptIdArr) | ajaxListAll.do (같은 params 객체 재사용) | 진입 | popup/list.do(M) | CpiaPlanRegist.jsp:L310-316, L325, L354, L391-401 |
| CPI_080104 현황 | 간접(스냅샷·메시지 키) | 간접(VO 상속·스냅샷) | ajaxUpdatePeriod/ajaxUpdateSttus, include | 간접 | CpiaExcMngView.jsp:L12, L186, L202 |
| CPI_080106 보고항목 | 진입 (14개 URL) | - | - | popup/list.do(M) | CpiaRptiemRegist.jsp:L30, L34, L262-272 |

### 같은 URL의 메뉴별 동작 분기

| URL | 분기 파라미터 | 호출 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|---|
| /cpia/rptiem/list.do, search.do | srchTargetTyCdId(단일), srchUseAt, srchTy(cn/bup/up/**dn**/dept), srchWrd | CPI_080106 | 페이징. **목록이 세부항목(DETAIL) 행 단위로 펼쳐져** 페이지 크기가 보고항목 수가 아닌 세부항목 행 수 기준 | CpiaRptiemList.jsp:L9-38, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/rptiem/CpiaRptiemMapper.xml:L66-69, L91-94, L178-186 |
| /cpia/rptiem/ajaxListAll.do | srchTargetTyCdIdArr / srchDeptIdArr 배열, srchUseAt=Y, srchTy="", srchWrd="" | CPI_080102 | 배열 4분기 OR 조건(대상유형/대상부서의 유형/부서/부서의 유형). 페이징 없음. 화면이 detailNm·dltyCdNm까지 표시 | CpiaPlanRegist.jsp:L354-380, Mapper XML:L100-176 |
| /cpia/rptiem/ajaxSelectLevelList.do | srchUseAt, srchRptiemLevel, srchUpperRptiemId | CPI_080106 (등록/구분관리/정렬) | 등록 화면은 사용 항목만 | CpiaRptiemRegist.jsp:L201, CpiaRptiemMngRegist.jsp:L114, L150 |
| /cpia/rptiem/exceldown.do | 목록 검색조건 | CPI_080106 | Chkiem과 달리 별도 excelList 없이 **list SQL 재사용**(이미 세부항목 행 포함) | blueit/cpms/src/main/java/com/tyli/cpms/cpia/rptiem/CpiaRptiemController.java:L61 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 파일이 반복되면 파일명만 표기 |
| 경로 약어 | Controller = blueit/cpms/src/main/java/com/tyli/cpms/cpia/rptiem/CpiaRptiemController.java, ServiceImpl = .../cpia/rptiem/CpiaRptiemServiceImpl.java, Mapper = .../cpia/rptiem/CpiaRptiemMapper.java, Mapper XML = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpia/rptiem/CpiaRptiemMapper.xml, JSP = blueit/cpms/WebContent/WEB-INF/jsp/cpia/rptiem/*.jsp, MENU SQL = blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상 · 중 · 하 (템플릿 정의) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpiaRptiemController (사용 메뉴 3개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 5개(List, View, Regist, MngRegist, SortRegist) React 전환. 계획관리 화면이 목록 API 재사용 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpiaRptiemController(177줄), CpiaRptiemService(24줄), CpiaRptiemServiceImpl(123줄), CpiaRptiemMapper(33줄), CpiaRptiemVO(379줄), CpiaRptiemMapper.xml(339줄, SQL 15개), validator/cpia/rptiem/CpiaRptiem.xml(34줄) |
| 제외 범위 | 공통 베이스, 대상부서 팝업(CpiaTargetDept), 계획 스냅샷(CpiaPlan), 수행·현황(cpia/exc — CpiaExcRptiem*는 별개 프로그램) |
| 전환 원칙 | 업무 로직 유지 / CpiaChkiem·내부통제(cpca/rptiem)와 공통화 검토(5.3) |
| 전제 조건 | DB 스키마(TB_CPIA_RPTIEM, _DETAIL, _TARGET, _DEPT) 변경 없음 |
| 제약 사항 | 계획관리 미리보기 응답 필드(…, detailNm, dltyCdNm) 유지 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 보고항목(RPTIEM) | RPTIEM_LEVEL 1·2·3. 목록·계획은 레벨 3만 |
| 세부항목(DETAIL) | 보고항목별 하위 항목(DETAIL_SN, DETAIL_NM)과 의무여부(DLTY_CD_ID, 코드그룹 CPW_041) |
| 첨부여부(ATCH_AT) | 보고항목 제출 시 첨부파일 필요 여부(Y/N). 파일 업로드 기능이 아니라 기준값 |
| 대상유형 | 코드그룹 CPW_030 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet 6.x | 변경 | Controller.java:L7-8 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | Oracle XMLAGG·ROWNUM |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 / 세션 | WAR 1개, WAS 세션 60분 (공통 기준선, web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpiaRptiemVO.class)` (Controller.java:L29) — CPI_080106 검색조건이 CPI_080102 Ajax 호출에 잔존 가능 (15.1 RSK-002) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpia.rptiem | 정보보호 자율점검 보고항목 기준정보 | 5 | |
| com.tyli.cpms.cpca.rptiem | 내부통제 자율점검 보고항목 (복제 원본) | 5 | 5.3 |
| com.tyli.cpms.cpia.chkiem | 점검항목 (같은 구조) | 5 | 5.3 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 736줄 | Controller 177, Service 24, ServiceImpl 123, Mapper 33, VO 379 |
| Controller 수 / URL 수 | 1 / 직접 선언 5개 + 오버라이드 1개(exceldown) + 상속 URL 27개 | 화면 실사용 15개 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 15 (select 5, insert 4, update 2, delete 4) | ${} 0건 |
| JSP 수 | 5 | |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | 예외, @Mapper, EgovMap | 업무 예외, MyBatis @Mapper, DTO | Boot 관리 | 대체 | Controller.java:L24-25, Mapper.java |
| 2 | mybatis-paginator | 미확인 | 페이징(부모) | PageHelper/직접 | 최신 | 대체 | |
| 3 | Apache POI | 미확인 | 엑셀 | POI SXSSF | 최신 | 변경 | Controller.java:L64 |
| 4 | commons-validator | 미확인 | 서버 검증 | Bean Validation | Boot 관리 | 대체 | validator/cpia/rptiem/CpiaRptiem.xml |
| 5 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 검색 결과 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | CharacterEncodingFilter / com.tyli.com.cmm.filter.HTMLTagFilter | UTF-8, XSS 치환(rptiemCn, detailNm) | Boot 기본 / 출력 이스케이프 | web.xml:L31, L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | typeAliasesPackage(resultType="CpiaRptiemVO"), MapperConfigurer | Mapper | @MapperScan | 변경 | context-mapper.xml |
| context-transaction.xml | tx:advice *Impl.* | 트랜잭션 | @Transactional | 변경 | context-transaction.xml |
| context-security.xml | sqlRolesAndUrl | URL 권한 | AuthorizationManager | 변경 | context-security.xml:L102-133 |
| dispatcher-servlet.xml | TilesViewResolver, jsonView, @CommandArray resolver | 뷰·JSON·배열 | @RestController | 변경 | dispatcher-servlet.xml:L32, L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.ia.rptiem.* | 라벨 | 엑셀 헤더(Controller.java:L48-60), 팝업 제목(L80) | messages.properties | **현황 팝업(CpiaExcMngPopupView.jsp:L100-105)·수행 화면도 같은 키 사용** |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpiaRptiemVO, CpiaRptiemService> | 상속 | Controller.java:L30 | 상속 URL 27개 + addViewReference/exceldown 오버라이드 | 상속 제거 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | ServiceImpl.java (insert/update/delete 오버라이드 후 super) | fileService·sanctnService 경유(실동작 없음) | 상속 제거 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | Mapper.java:L11-12 | 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 사용 | ServiceImpl.java (saveRptiem map), Mapper.java:L14-30 | 결과·파라미터 | DTO | 하 |
| EgovMessageSource | 주입(부모) | Controller.java:L48-60, L80, L96, L101 | 메시지 | MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | Controller.java:L75-79, L102-106, L124-128, L160-164 | 예외 삼킴 | @RestControllerAdvice | 하 |
| @CommandArray | 사내 확장 | Controller.java:L94, L152 | 배열 바인딩 | @RequestBody List<DTO> | 중 |
| EgovUserDetailsHelper(간접) | CommonVO.suserId | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126 | 등록·수정자 | SecurityContextHolder | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 공통코드 태그 | ct:comm | Y | 대상유형(CPW_030), 의무여부(CPW_041), selectLevelList 직접 실행 | 공통코드 API + 레벨 API | CpiaRptiemRegist.jsp:L30, L34, L48, L135 |
| 결재·첨부 | SanctnService, FileService | Y | GenericServiceImpl 경유 호출만 있고 파라미터(sanctnVriablNm, fileVriablNm) 미전송 → 동작 안 함 | 호출 제거 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L110-146 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (시스템 공통) | |
| **cpca/rptiem과 공통화** | ① 각각 ② 공통 서비스 + 도메인 파라미터 ③ 공통 추상 + 도메인별 Mapper | **② 또는 ③ 권장 (미결)** | 아래 diff |
| **cpia/chkiem과 공통화** | 점검항목·보고항목 공통 "계층형 기준항목" 모듈 | 검토 (미결) | Controller·ServiceImpl은 이름 치환 수준 차이(아래) |

**diff 결과 1: cpca/rptiem ↔ cpia/rptiem** (방법: `diff -w --strip-trailing-cr <(sed 's/Cpca/Cpia/g;s/cpca/cpia/g;s/CPCA/CPIA/g' cpca/...) cpia/...`)

| 파일 | 차이 | cpca 쪽 위치 |
|---|---|---|
| Controller | mngRegist·sortRegist의 업무구분(selectJobTypeCodeView("CPW_201") → srchJobTypeCdId), 엑셀 jobTypeCdNm 컬럼, 메시지 접두어 cpw.ca.* | blueit/cpms/src/main/java/com/tyli/cpms/cpca/rptiem/CpcaRptiemController.java:L46-49, L72-75, L140-142 |
| Service/ServiceImpl/Mapper.java/VO | cpca에만 selectJobTypeCodeView, jobTypeCdId/Nm | CpcaRptiemMapper.java:L16, CpcaRptiemServiceImpl.java:L25-28, CpcaRptiemVO.java:L12-13 |
| Mapper XML | cpca: JOB_TYPE_CD_ID 컬럼·조건·정렬, selectJobTypeCodeView. 테이블 접두어만 다름. 채번 접두어 'RGI_' 동일 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/rptiem/CpcaRptiemMapper.xml:L9, L17, L24-35, L117-119, L259-268 |

**diff 결과 2: cpia/chkiem ↔ cpia/rptiem** (방법: Chkiem→Rptiem 이름 치환 후 diff)

| 위치 | 점검항목(Chkiem) | 보고항목(Rptiem) |
|---|---|---|
| addViewReference | ilist = listType | ilist = listDetail (Controller.java:L39) |
| 엑셀 | excelList 전용 SQL, typeNm/obsrtCdNm | list 재사용, detailNm/dltyCdNm (Controller.java:L46, L55-56, L61) |
| ajaxSaveList EgovBizException | 메시지 미설정 | getExceptionMsg로 메시지 설정 (Controller.java:L103) |
| 하위 테이블 | _TYPE(TYPE_SN, TYPE_NM, OBSRT_CD_ID) | _DETAIL(DETAIL_SN, DETAIL_NM, DLTY_CD_ID) |
| 본체 컬럼 | - | ATCH_AT 추가 |
| 목록 SQL | 유형 미포함(엑셀만 포함) | 세부항목 LEFT JOIN으로 행 펼침 |

- 결론: cpia/rptiem은 cpca/rptiem에서 업무구분을 제거한 복제본이며, cpia/chkiem과도 하위 테이블 이름만 다른 동형 구조다. TO-BE에서 "계층형 기준항목(점검/보고) × 도메인(내부통제/정보보호)" 4개 조합을 하나의 Java 모듈 + 도메인별 SQL로 구성하는 안을 권장한다. CpcaChkiem_pgm_request.md, CpiaChkiem_pgm_request.md와 함께 결정할 것(15.2-1).

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI / DBCP | 공통 기준선 | Hikari | |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpia/rptiem/CpiaRptiemMapper.xml | MyBatis | CpiaRptiemMapper | 15 | XMLAGG/XMLELEMENT/EXTRACT, ROWNUM=1, NVL, SYSDATE, TO_CHAR, `||` | MyBatis 유지, LISTAGG 검토 | 중 | Mapper XML |

| SQL id | 종류 | 호출 경로 | 테이블 | Oracle 종속 문법 | ${} | 출처 |
|---|---|---|---|---|---|---|
| selectLevelList | select | mngRegist, ajaxSelectLevelList, JSP ct:comm 직접 | TB_CPIA_RPTIEM | 스칼라 서브쿼리 | 없음 | Mapper XML:L6-23 |
| list | select | list/search, ajaxListAll(계획관리), exceldown | TB_CPIA_RPTIEM(자기조인), _DETAIL, _TARGET, _DEPT, TB_CPIA_TARGET_DEPT, TB_COSY_PSN_DEPT(_HIST), TB_COSY_CODE | XMLAGG, ROWNUM, UPPER LIKE | 없음 | Mapper XML:L26-191 |
| view | select | view, modify | TB_CPIA_RPTIEM, _TARGET | XMLAGG, TO_CHAR | 없음 | Mapper XML:L193-226 |
| insert | insert (selectKey) | insert.do, ajaxSaveList(I) | TB_CPIA_RPTIEM | `'RGI_'||NVL(MAX(...))+1`, SYSDATE | 없음 | Mapper XML:L228-237 |
| update / delete | update/delete | update.do·delete.do·ajaxSaveList | TB_CPIA_RPTIEM | SYSDATE | 없음 | Mapper XML:L239-255 |
| listDetail / insertDetail / deleteDetail | select/insert/delete | addViewReference / saveRptiem / deleteRptiem | TB_CPIA_RPTIEM_DETAIL | - | 없음 | Mapper XML:L258-282 |
| insertTarget / deleteTarget | insert/delete | 동일 | TB_CPIA_RPTIEM_TARGET | - | 없음 | Mapper XML:L285-296 |
| listDept / insertDept / deleteDept | select/insert/delete | 동일 | TB_CPIA_RPTIEM_DEPT, TB_CPIA_TARGET_DEPT(DEL_AT 조건 없음) | - | 없음 | Mapper XML:L299-330 |
| sortUpdate | update | ajaxSortSaveList | TB_CPIA_RPTIEM | - (UPD_DT 미갱신) | 없음 | Mapper XML:L333-337 |

- XML에 없는 GenericMapper id: duplchk, save, updateSttus → 해당 상속 URL 실패 (GenericMapper.java:L17-25).
- Mapper.java에 excelList 없음(Chkiem과 차이) — exceldown은 list 사용.
- ${}: 0건.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception | insert(본체+세부N+대상유형M+부서K), update(하위 삭제→재등록→본체), delete, saveList, saveSortList | @Transactional | CpiaChkiem과 동일 구조 |
| 배열 인덱스 의존 | saveRptiem이 detailNmArr[i]와 dltyCdIdArr[i]를 같은 인덱스로 사용 — 길이가 다르면 ArrayIndexOutOfBounds로 롤백 | 등록·수정 | DTO 리스트(세부항목 객체 배열)로 변경 | ServiceImpl.java:L85-95 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 보고항목 ID | selectKey `'RGI_'||MAX+1` | TB_CPIA_RPTIEM | 동시성 안전 채번, 형식 유지 (Mapper XML:L229-231) |
| 세부항목 순번 | 배열 순서 i+1 | TB_CPIA_RPTIEM_DETAIL.DETAIL_SN | 유지 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpia/rptiem/*")` (Controller.java:L28). 뷰: `tilessub/cpia/rptiem/CpiaRptiem{List|View|Regist}`, 팝업 `tilespopup/cpia/rptiem/CpiaRptiem{MngRegist|SortRegist}` (Controller.java:L81, L139).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list/search | /cpia/rptiem/list.do, search.do | GET/POST | String(뷰) | CpiaRptiemList | List.jsp:L38, View.jsp:L108 (CPI_080106) | GET /api/cpia/report-items?targetType&useAt&srchTy&srchWrd&page&size | 변경 | GenericController.java:L143-164 |
| 상속 view | /cpia/rptiem/view.do | GET/POST | String(뷰) | CpiaRptiemView (+dlist, ilist=세부항목) | List.jsp:L125 | GET /api/cpia/report-items/{rptiemId} | 변경 | GenericController.java:L203-218, Controller.java:L37-41 |
| 상속 regist/modify | /cpia/rptiem/regist.do, modify.do | GET/POST | String(뷰) | CpiaRptiemRegist | List.jsp:L48, View.jsp:L109-110 | 제거 (React 라우팅) | 제거 | GenericController.java:L228-261 |
| 상속 insert/update | /cpia/rptiem/insert.do, update.do | POST | Redirect | validateCheck(cpiaRptiemVO: atchAt 필수 포함) → 저장 → view.do | Regist.jsp:L345 | POST/PUT /api/cpia/report-items | 변경 | GenericController.java:L308-367 |
| 상속 delete | /cpia/rptiem/delete.do | POST | Redirect | 하위 3종+본체 물리 삭제 → list.do | View.jsp:L111, Regist.jsp:L161 | DELETE /api/cpia/report-items/{rptiemId} | 변경 | GenericController.java:L407-424 |
| **오버라이드** exceldown | /cpia/rptiem/exceldown.do | GET/POST | void(엑셀) | service.list → 9컬럼(…, detailNm, dltyCdNm) | List.jsp:L49 | GET /api/cpia/report-items/excel | 변경 | Controller.java:L44-65 |
| **추가** mngRegist | /cpia/rptiem/mngRegist.do | GET/POST | String(팝업) | CpiaRptiemMngRegist | List.jsp:L113 | 제거(모달) | 제거 | Controller.java:L67-82 |
| **추가** ajaxSaveList | /cpia/rptiem/ajaxSaveList.do | POST | jsonView | {resultCd, message} | MngRegist.jsp:L254 | PUT /api/cpia/report-items/categories | 변경 | Controller.java:L93-110 |
| **추가** ajaxSelectLevelList | /cpia/rptiem/ajaxSelectLevelList.do | POST | jsonView | {list} | Regist.jsp:L201, MngRegist.jsp:L114, L150, SortRegist.jsp:L87, L123 | GET /api/cpia/report-items/levels | 변경 | Controller.java:L115-131 |
| **추가** sortRegist | /cpia/rptiem/sortRegist.do | GET/POST | String(팝업) | CpiaRptiemSortRegist | List.jsp:L119 | 제거(모달) | 제거 | Controller.java:L134-140 |
| **추가** ajaxSortSaveList | /cpia/rptiem/ajaxSortSaveList.do | POST | jsonView | {resultCd, message} | SortRegist.jsp:L173 | PATCH /api/cpia/report-items/sort | 변경 | Controller.java:L151-168 |
| 상속 ajaxListAll | /cpia/rptiem/ajaxListAll.do | POST | jsonView | {list} 세부항목 행 포함 | **CPI_080102** CpiaPlanRegist.jsp:L354 | **메뉴 공통** GET /api/cpia/report-items?useAt=Y&targetTypes[]&deptIds[] | 변경 | GenericController.java:L494-505 |

**(B) 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxList.do, ajaxView.do, ajaxInsert.do, ajaxUpdate.do | 목록/상세/저장 | 동작함 | 제거 |
| save.do, ajaxSave.do, updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | - | XML id 없음 → 실패 | 제거 |
| ajaxDelete.do | 삭제 | 동작, 권한 미등록 | 제거, 즉시 차단 권장 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 미사용 | 제거 |
| popup/list.do, popup/search.do | (RSC만 등록) | CPI_080106_12·13 등록, Controller 매핑 없음 → 404 | 권한 데이터 정리 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpia/rptiem/{동작}.do | /api/cpia/report-items (공통화 시 /api/{domain}/report-items) |
| 요청/응답 | VO+세션, jsonView, JSP | JSON DTO, 공통 응답 포맷 |
| 페이징 | 세부항목 행 기준 | 보고항목 기준 페이징으로 바꿀지 결정(15.2-3) |
| 기존 URL 호환 | | 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로깅·메뉴ID·SysLog | *.do | AOP | dispatcher-servlet.xml:L40 |
| @CommandArray resolver | ArgumentResolver | ArrayList<CpiaRptiemVO> | ajaxSaveList, ajaxSortSaveList | @RequestBody List | Controller.java:L94, L152 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 모든 필드 바인딩 | 이 Controller | DTO 제한 | Controller.java:L170-175 |
| @SessionAttributes | 세션 | VO 보관 | 이 Controller | 제거 | Controller.java:L29 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice |
| try/catch 삼킴 | mngRegist·ajaxSelectLevelList 빈 목록 반환 | 예외 전파 |
| 일괄저장 검증 | 없음 | 400 + 필드 오류 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | list 결과 9컬럼(bestUpperRptiemCn, upperRptiemCn, rptiemCn, targetTyCdNmSum, deptNmSum, sortSn, useAtNm, detailNm, dltyCdNm) | 전체 건 | POI SXSSF (Controller.java:L44-65) |
| 첨부파일 | 해당 없음. ATCH_AT는 수행 단계 첨부 필요 여부 플래그일 뿐 이 화면에 업로드 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 |
| 세션 상태 | @SessionAttributes 제거 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션 | Spring Security 7 | context-security.xml |
| URL 권한 등록 (CPI_080106) | TB_COSY_RSC CPI_080106_01~14(list, search, view, regist, modify, insert, update, delete, exceldown, mngRegist, ajaxSaveList, popup/list, popup/search, ajaxListAll), MENU_RSC CPI_080106에만 연결 | REST 권한 재매핑 | MENU SQL:L689-702, L2069-2082 |
| **미등록 URL** | ajaxSelectLevelList.do, sortRegist.do, ajaxSortSaveList.do, 미사용 상속 URL → 권한 검사 대상 밖(확인 필요) | 기본 거부 | context-security.xml:L106-133 |
| 메뉴 간 권한 의존 | CPI_080102가 쓰는 ajaxListAll.do(CPI_080106_14)는 CPI_080106 메뉴에만 연결. CPI_ 역할이 두 메뉴를 다 가져서 동작 | 계획관리 권한에 명시 연결 | MENU SQL:L2024-2033, L2082 |
| 사용자 ID 위조 가능성 | DISALLOWED_FIELDS 빈 배열 → suserId 바인딩 가능(확인 필요) | DTO 제외 | Controller.java:L170-175, CommonVO.java:L581-583 |
| **화면 제어만 있는 검증** | 하위 있는 구분 삭제·사용여부 변경을 JS로만 막음, 일괄저장 서버 검증 없음 | 서버 검증 | CpiaRptiemMngRegist.jsp:L53, L59-60 |
| 데이터 권한 | 없음 | 요건 확인 | - |

### 8.2 보안 취약점 점검

- [x] SQL Injection: ${} 0건
- [ ] XSS: HTMLTagFilter 의존
- [ ] CSRF: GET 허용
- [ ] 미등록 URL 권한 우회
- [ ] suserId 바인딩
- [ ] 예외 문구 노출 (Controller.java:L103, L105)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 (직접) | - | - | 검색 결과 0건 | - | - | - | - |
| (간접) 정보보호점검 정기 월별 계획 생성 | cpiaPlanBatchController → copyAllItem이 TB_CPIA_RPTIEM* 복사 | 배치 등록(USE_AT='N') | 스냅샷 | TB_CPIA_PLAN_RPTIEM* | CpiaPlan 문서 | 구조 변경 시 동시 수정 | INSERT_CPSOL_BASIS.sql:L443, CpiaPlanMapper.xml:L278-361 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | 외부 연계·메일·결재 업무 연동 없음 (검색 결과 0건) | - | - | GenericServiceImpl의 형식적 comSanctn 호출만 존재 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg | SLF4J |
| 감사 로그 | CustomInterceptor SysLog | 이관 |
| 변경 이력 | 없음(물리 삭제) | 요건 확인 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 시스템 공통 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 행(세부항목 단위)마다 XMLAGG 스칼라 서브쿼리 실행 — 세부항목 수만큼 반복 | AS-IS 이하 | 실행계획 비교 |
| NF-002 | 호환 | 계획 미리보기와 계획 스냅샷 항목 집합 일치 | 100% | 비교 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | ServiceImpl 5개 흐름, Mapper 15개 | 하위 재등록 정합성 |
| API 비교 | list(단일 유형), ajaxListAll(배열 4분기) | 행 일치 |
| 공유 회귀 | CPI_080106 변경 후 CPI_080102 미리보기·저장, CPI_080104 현황 팝업·CPS_080103 수행 입력(ATCH_AT·세부항목) | 통과 |
| 공통화 회귀 | cpca/rptiem, cpia/chkiem과 공통 모듈 적용 시 결과 비교 | 일치 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | 상속 제거, 실사용 URL 15개만 REST로 제공 | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | @CommandArray를 @RequestBody List<DTO>로 대체 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | cpca/rptiem·cpia/chkiem과 공통 "계층형 기준항목" 모듈로 통합 검토(도메인·항목종류별 SQL만 분리) | 5.3 | TC-EGV-003 | |
| REQ-DAT-001 | SQL 15개 이관, 결과 동일 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 'RGI_n' 형식 유지한 동시성 안전 채번 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 세부항목은 이름·의무여부를 한 객체로 받는 리스트 DTO로 바꿔 배열 길이 불일치를 없앤다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | JSP의 selectLevelList 직접 실행을 레벨 API로 대체 | 공유 현황 | TC-DAT-004 | |
| REQ-WEB-001 | 목록 API를 보고항목·계획관리 **메뉴 공통**으로 설계(단일 유형/배열 조건 모두 지원, detailNm·dltyCdNm 포함) | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 실패하는 상속 URL·미사용 URL 미제공 | 7.1(B) | TC-WEB-002 | |
| REQ-WEB-003 | @SessionAttributes 제거 | 2.2 | TC-WEB-003 | |
| REQ-WEB-004 | 목록 페이징 기준(세부항목 행 / 보고항목) 결정 후 반영 | 공유 현황 분기표, 15.2-3 | TC-WEB-004 | |
| REQ-SEC-001 | 모든 API 권한 명시, 목록 API는 보고항목·계획관리 메뉴 권한 모두에 연결(메뉴별 권한 분리) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 등록·수정자는 인증 정보로 설정 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 하위 있는 구분 삭제 금지·필수값 서버 검증 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 매핑 없는 RSC(popup/list, popup/search) 정리 | 7.1(B) | TC-SEC-004 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향** — list SQL은 보고항목 화면(목록·엑셀)과 계획관리 미리보기가 함께 쓴다. 엑셀·목록 요구로 세부항목 JOIN을 빼거나 컬럼을 바꾸면 계획 화면의 세부항목·의무여부 열(CpiaPlanRegist.jsp:L376-377)이 비고, 배열 분기를 고치면 미리보기와 copyAllItem 스냅샷 조건이 어긋남 | 상 | 중 | 대상 선정 조건 단일화, 두 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향(세션)** — @SessionAttributes로 CPI_080106의 srchTargetTyCdId가 CPI_080102 Ajax에 잔존 가능 (확인 필요) | 중 | 중 | 세션 제거 | |
| RSK-003 | **공유로 인한 변경 영향(데이터 의미)** — ATCH_AT·DLTY_CD_ID는 계획에 복사되어 수행(CPS_080103)·현황(CPI_080104)에서 첨부 필수·세부항목 입력 여부를 정함. 기준정보 화면 기준으로 의미를 바꾸면 수행 화면이 달라짐 | 중 | 하 | 코드 의미 변경 시 exc 프로그램 동시 검토 | |
| RSK-004 | **공유로 인한 변경 영향(메시지 키)** — cpw.ia.rptiem.* 키를 현황 팝업·수행 화면도 사용 | 하 | 중 | 키 유지 | |
| RSK-005 | cpca·cpia·chkiem 복제 4벌 중 하나만 수정 → 도메인 간 불일치 | 중 | 상 | 5.3 공통화 | |
| RSK-006 | 세부항목 배열 길이 불일치 시 저장 실패(ArrayIndexOutOfBounds) | 하 | 하 | REQ-DAT-003 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 점검항목·보고항목 × 내부통제·정보보호 공통화 방식 | 5.3 | 아키텍트·업무 담당 | | 미결 | |
| 2 | 매핑서의 CPI_080104 사용 근거(URL 호출 없음) | 공유 현황 | 매핑서 작성자 | | 미결 | |
| 3 | 목록 페이징 기준(세부항목 행 vs 보고항목) | 7.2 | 업무 담당 | | 미결 | |
| 4 | egov-security 미등록 URL 기본 정책 | 8.1 | 보안 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController + @SessionAttributes | @RestController |
| GenericServiceImpl | @Service + @Transactional (공통 모듈 검토) |
| @CommandArray | @RequestBody List<DTO> |
| detailNmArr[] + dltyCdIdArr[] | details: [{name, dutyCode}] |
| commons-validator(CpiaRptiem.xml: atchAt 필수 등) | Bean Validation |
| ct:comm queryKey=…selectLevelList | 레벨 조회 API |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] 상속(GenericController/GenericServiceImpl) — 5.1
- [x] ${} 0건, XMLAGG·ROWNUM·NVL — 6.2
- [x] 채번 MAX+1 — 6.4
- [x] @SessionAttributes, DISALLOWED_FIELDS 빈 배열 — 7.3
- [x] 배치·외부연계 없음 — 9, 10
- [x] cpca/rptiem, cpia/chkiem diff — 5.3

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 공통화 방식 결정(15.2-1), 페이징 기준 결정(15.2-3)
2. DTO(보고항목, 세부항목, 대상유형, 대상부서, 구분 일괄저장, 정렬)
3. Mapper 이관 + 결과 비교
4. REST API + 권한 매핑(계획관리 메뉴 포함)
5. CPI_080102·CPI_080104·CPS_080103 회귀 테스트
