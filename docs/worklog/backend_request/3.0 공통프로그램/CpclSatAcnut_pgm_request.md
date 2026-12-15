# CpclSatAcnut 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (화면-프로그램 매핑서 3장 No.40)

`CpclSatAcnutController` (`@RequestMapping("/cpcl/satacnut/*")`)는 투자상품 거래관리의 **계좌신고(현업)** 프로그램이다. 임직원이 본인·배우자·자녀·부모 명의 증권계좌와 보유 종목을 신고하고 결재(결재종류 CPW_00306)를 받는다. 사용 메뉴는 2개이며 진입 메뉴는 CPS_060401, CPS_060404(거래 사후신고)는 등록 화면에서 이 프로그램의 ajax URL과 SQL을 직접 호출한다.

> 참고: 작업 지시에는 Controller가 약 850줄로 적혀 있으나 실제 `CpclSatAcnutController.java`는 209줄이다(blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satacnut/CpclSatAcnutController.java). 같은 패키지 전체 Java는 11개 파일 약 870줄이다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_060401 | 현업 > 이해상충방지 > 투자상품 거래관리 > 계좌신고 | 현업 CPS | 진입 (메뉴 메인 RSC `CPS_060401_01` = /cpcl/satacnut/list.do) | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do, ajaxDuplChk.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/satacnut/CpclSatAcnutList.jsp:L43, L53-54, L112 / CpclSatAcnutView.jsp:L110-114 / CpclSatAcnutRegist.jsp:L129-132, L221, L292 |
| CPS_060404 | 현업 > 이해상충방지 > 투자상품 거래관리 > 거래 사후신고 | 현업 CPS | 호출(ajax) + SQL 직접 호출(커스텀 태그) — 사후신고(CpclSatExc) 등록 화면 | /cpcl/satacnut/ajaxAcnutItemlistListAll.do (계좌별 보유 종목 불러오기), SQL `CpclSatAcnutMapper.selectAcnutIdList`(완료된 보유 계좌 콤보) | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/satexc/CpclSatExcRegist.jsp:L10, L102, L207, L268, L375-394 |

메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L251-255. URL 리소스 등록: 같은 파일 L1373-1381(CPS_060401_01~09), 메뉴-리소스 연결 L2809-2817. CPS_060404의 리소스(L1401-1406, /cpcl/satexc/*)에는 이 프로그램 URL이 없고, **ajaxDuplChk.do·ajaxAcnutItemlistListAll.do는 어느 메뉴에도 등록되어 있지 않다**.

### 메뉴별 동작 분기 (같은 URL·SQL을 다른 조건으로 사용)

| 구분 | 진입 메뉴 | 분기 지점 | 동작 차이 | 출처 |
|---|---|---|---|---|
| 보유 종목 조회 `itemList` 공유 | CPS_060401 상세(addViewReference) / CPS_060404 사후신고 등록(ajaxAcnutItemlistListAll.do) | 조회 키 `aplcntUserId`의 출처 | 상세는 `view` SQL 결과(DB 값) 사용. 사후신고 화면은 **hidden 필드 `#aplcntUserId`(= 세션 suserId로 렌더링) 값을 그대로 전송** → 서버 검증 없이 해당 사용자의 종목·보유수량·취득가액 반환 (범위 위조 가능) | CpclSatAcnutController.java:L39-43, L156-168, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satacnut/CpclSatAcnutMapper.xml:L135-143, CpclSatExcRegist.jsp:L10, L375-380 |
| 계좌 콤보 `selectAcnutIdList` | CPS_060404 (이 프로그램 화면은 미사용) | `<ct:comm queryKey="…CpclSatAcnutMapper.selectAcnutIdList" paramVal="${cpclSatExcVO.aplcntUserId}">` — JSP 렌더링 시 서버에서 SqlSession 직접 실행 | Mapper 인터페이스에 메서드가 없고 XML에만 있는 SQL. 보유(ACNUT_AT='Y')·완료(COM_021_005) 계좌만, 표시명에 **계좌번호 전체** 포함 | CpclSatAcnutMapper.xml:L178-189, CpclSatExcRegist.jsp:L207, L268, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/customtag/TagSupport.java:L29-31 |
| 목록 범위 | CPS_060401 | SQL `WHERE A.APLCNT_USER_ID=#{suserId}` | 본인 신고 건만. suserId는 CommonVO 기본값(세션)이지만 DISALLOWED_FIELDS가 비어 요청 파라미터로 덮어쓸 수 있음(8.1) | CpclSatAcnutMapper.xml:L43, CpclSatAcnutController.java:L202-207 |
| 등록 버튼 노출 | CPS_060401 | `trgetAt`(TB_CPCL_SAT_APLCNT 신고대상자 여부) == 'Y'일 때만 등록·엑셀 버튼 표시 | **화면 제어만** 있고 insert.do에 대상자 검사 없음 | CpclSatAcnutController.java:L45-50, CpclSatAcnutList.jsp:L50-54, CpclSatAcnutMapper.xml:L117-125 |

### 관련 프로그램 교차 참조 (범위 밖, 의존만)

| 항목 | 내용 | 출처 |
|---|---|---|
| VO·Service 공유 (관리부서) | `CpclSatAcnutMngController`(/cpcl/satacnutmng, CNF_060402 계좌신고 현황)가 같은 `CpclSatAcnutVO`를 쓰고 `CpclSatAcnutService.itemList`를 주입 호출. **두 Controller 모두 `@SessionAttributes(types=CpclSatAcnutVO.class)`라 세션 속성명 `cpclSatAcnutVO`가 같다** → 한 브라우저에서 두 메뉴를 오가면 세션 VO가 섞일 수 있음 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satacnut/CpclSatAcnutMngController.java:L22-36, CpclSatAcnutController.java:L32 |
| SQL 복제 | CpclSatAcnutMngMapper.xml이 컬럼 SQL·마스킹식·검색조건을 복제(범위만 `STTUS_CD_ID IN ('COM_021_005')`, 사용자 조건 없음) | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satacnut/CpclSatAcnutMngMapper.xml:L13-16, L43, L56 |
| 데이터 의존 | 거래 사전신고(CpclSatBefore, No.41)·사전신고 결과보고(CpclSatBeforeResult)가 TB_CPCL_SAT_ACNUT를 조인해 계좌번호 표시, 사전신고 등록 콤보는 이 테이블의 완료 계좌만 사용 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satbefore/CpclSatBeforeMapper.xml:L32-34, L133-145 |
| 신고대상자 | TB_CPCL_SAT_APLCNT는 CNF_060401 신고 대상자 관리(/cpcl/sataplcnt) 소유 | INSERT_CPSOL_MENU.sql:L1330-1338 |
| 결재종류 | CPW_00306 '거래 계좌신고', SANCTN_ONE_AT='Y'(1인=기안자 결재 허용), CNNC_RSC_ID=CPS_060401_03(view.do), 콜백 CpclSatAcnutServiceImpl.sanctnAfterCall | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L109, blueit/cpms/WebContent/WEB-INF/jsp/cosy/sanctn/IncSanctnLine.jsp:L318-332 |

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpclSatAcnutController (사용 메뉴 2개) / 프로그램: CpclSatAcnut (Controller, Service, ServiceImpl, Mapper, VO, CpclSatAcnutMapper.xml, validator CpclSatAcnut.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 3개(List, View, Regist)와 CpclSatExcRegist.jsp의 계좌 콤보·종목 불러오기를 React로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpclSatAcnutController(209줄), CpclSatAcnutService(16줄), CpclSatAcnutServiceImpl(120줄), CpclSatAcnutMapper(21줄), CpclSatAcnutVO(376줄), CpclSatAcnutMapper.xml(190줄, SQL 12개 + selectKey 1), validator/cpcl/satacnut/CpclSatAcnut.xml(55줄) |
| 제외 범위 | CpclSatAcnutMng*(CNF_060402, 범위 밖 — VO·itemList 공유만 기술), CpclSatExc*(CPS_060404 사후신고), CpclSatBefore*/BeforeResult*/Plan*/ExcMng*, 공통 베이스, 결재·첨부 공통 |
| 전환 원칙 | 업무 로직(계좌 보유여부·계좌번호 중복 검사·보유 종목 N건·결재 상신·결재 콜백 상태 반영)은 유지. 계좌번호 등 개인 금융정보 보호(암호화·마스킹·접근 통제·접속기록)를 전환 요구사항으로 추가 |
| 전제 조건 | DB 스키마(TB_CPCL_SAT_ACNUT, TB_CPCL_SAT_ACNUT_ITEM, TB_CPCL_SAT_ACNUT_ITEM_HIST) 변경 없음. 단 계좌번호 암호화를 채택하면 컬럼 길이·검색 방식 변경 필요(미결) |
| 제약 사항 | 거래 사후신고(CPS_060404) 등록 화면, 거래 사전신고(No.41)·관리부서 현황(CNF_060402)이 이 테이블·SQL에 의존 → 같은 일정으로 전환 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| SAT (투자상품 거래) | 임직원 금융투자상품 매매 관리. 계좌신고(ACNUT) → 거래 사전신고(BEFORE_TRDE) → 결과보고 → 사후신고(EXC) |
| APLCNT (신고자/대상자) | 신고 의무 대상 임직원. TB_CPCL_SAT_APLCNT에 등록된 사람만 등록 버튼 표시 |
| ACNUT_AT | 계좌 보유여부 (Y면 계좌번호·개설일 등 필수, N이면 계좌번호·개설일 공백 저장) |
| RELATE_CD_ID (본인관계, CPW_024) | 001 본인, 002 배우자, 003 자녀, 004 부모, 005 기타 (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L294-298) — 가족 명의 계좌도 신고 대상 |
| ACNUT_ITEM | 계좌별 보유 종목(취득일, 종목명, 보유수량, 취득가액, 보유사유). _HIST에 이력 동시 저장 |
| 업무상태 COM_021 | 001 작성, 002 회수, 003 진행, 004 반려, 005 완료 (INSERT_COMSOL_CODE.sql:L185-189) |
| 결재상태 COM_011 | 001 작성, 002 회수, 003 진행, 004 반려, 005 완료, 006 승인반려 (INSERT_COMSOL_CODE.sql:L132-137) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpclSatAcnutController.java:L7-8, CpclSatAcnutServiceImpl.java:L5 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | PL/SQL 익명 블록 SQL 2개 포함 |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| 엑셀 | Apache POI XSSFWorkbook (ExcelUtil) | POI 최신 + SXSSF | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164 |
| 입력 검증 | commons-validator (ComDefaultBeanValidator) | Bean Validation | 대체 | blueit/cpms/src/main/resources/validator/cpcl/satacnut/CpclSatAcnut.xml |
| 개인정보 암호화 | 없음 (계좌번호 평문 저장, 암호화 모듈 호출 0건) | DB 컬럼 암호화 또는 애플리케이션 암호화 (미결) | 신규 | 8.1 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpclSatAcnutVO.class)` — view/modify에서 조회한 VO(계좌번호 포함)를 세션에 보관하고 이후 요청 파라미터로 덮어씀. CpclSatAcnutMngController와 세션 속성명 공유 (CpclSatAcnutController.java:L32, CpclSatAcnutMngController.java:L23) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcl.satacnut (대상: CpclSatAcnut*) | 계좌신고 | 5 | 같은 패키지에 CpclSatAcnutMng* 5개(범위 밖) |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | 3 | 상속 |
| com.tyli.cpms.cosy.sanctn | 결재 | SanctnService | 결재 저장·콜백 |
| com.tyli.cpms.cosy.util.customtag | `<ct:comm>` 콤보 태그 | CommTag/TagSupport | CPS_060404가 이 프로그램 SQL을 직접 실행 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 742줄 | Controller 209, Service 16, ServiceImpl 120, Mapper 21, VO 376 |
| Controller 수 / URL 수 | 1 / 추가 1개(ajaxAcnutItemlistListAll) + 오버라이드 5개(list, insert, update, ajaxDuplChk, exceldown) + 상속 URL | 화면 실사용 URL 11개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 12 (select 6, insert 2, update 2, delete 2) + selectKey 1 | insertItem·deleteItem은 PL/SQL BEGIN…END 블록 |
| JSP 수 | 3 (+ CPS_060404 CpclSatExcRegist.jsp 일부) | |
| 배치 Job 수 / 외부 라이브러리 | 0 / 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpclSatAcnutController.java:L27-28, CpclSatAcnutServiceImpl.java:L13-14 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpclSatAcnutMapper.java:L10, CpclSatAcnutServiceImpl.java:L15 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds(상속 list) | PageHelper/OFFSET | 최신 | 대체 | GenericController.java:L154 |
| 4 | Apache POI | 미확인 | 엑셀 | POI 최신(SXSSF) | 최신 | 변경 | ExcelUtil.java:L164 |
| 5 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | CpclSatAcnut.xml |
| 6 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |
| commons-validator | 미확인 | Jakarta 비호환 가능 | Bean Validation | 공통 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 비공개 jar import 없음. 개인정보 암호화 모듈도 호출하지 않음 (검색 0건) | - | - | 암호화 채택 시 모듈 선정 필요 |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 — 계좌명·내용·종목명·보유사유 | React 출력 이스케이프 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception | insert/update/delete/sanctnAfterCall 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| context-validator.xml | beanValidator (commons-validator) | validator/cpcl/satacnut/CpclSatAcnut.xml 로딩 | Bean Validation | 대체 | 공통 기준선 |
| context-security.xml | sqlRolesAndUrl | TB_COSY_RSC 기반 URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L101-133 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cl.sat.acnut.excelFileNm / excelListNm | 계좌신고 현황 / 계좌신고 목록 | 엑셀 파일명·제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1937-1938 |
| message-common.properties | cpw.cl.sat.msg.unuse.acnutNo | 사용할수 없는 계좌번호입니다. | 중복 계좌 메시지 | messages.properties | message-common.properties:L1923 |
| message-common.properties | cpw.cl.sat.dlamt | 거래금액 | **같은 키가 L1870, L1876에 중복 정의** | 정리 | message-common.properties:L1870, L1876 |
| globals 등 | sanctnLogicAt | 확인 필요 | 결재 진행/완료 시 저장·삭제 차단 여부 | application.yml | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L116-117 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpclSatAcnutVO, CpclSatAcnutService> | 상속 | CpclSatAcnutController.java:L33-37 | 상속 URL + list/insert/update/ajaxDuplChk/exceldown 오버라이드 | 상속 제거, 실사용 기능만 REST로 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpclSatAcnutServiceImpl.java:L18, GenericServiceImpl.java:L27 | insert/update/delete 오버라이드(종목 처리), 첨부(comFile)·결재(getSanctnId/comSanctn) | 상속 제거, 파일·결재 서비스 조합 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpclSatAcnutMapper.java:L10-11 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMessageSource | 주입(부모) | CpclSatAcnutController.java:L57, L99, L133, L144, L178-193 | 메시지 | MessageSource | 하 |
| BaseException / EgovBizException | throws/catch | CpclSatAcnutController.java:L84-88, L119-123, L146-150, L162-166, CpclSatAcnutServiceImpl.java:L110-114 | 예외 삼킴/래핑 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMap | 파라미터/resultType | CpclSatAcnutServiceImpl.java:L85, CpclSatAcnutMapper.xml:L41, L135, L178 | 결재 콜백 파라미터, 목록·종목 | DTO | 하 |
| ComDefaultBeanValidator (commons-validator) | 부모 호출 | CpclSatAcnutController.java:L69, L103 → GenericController.java:L997-1012 | 계좌 보유 시에만 검증 | Bean Validation 그룹(보유/미보유) | 하 |
| EgovUserDetailsHelper (간접) | 정적 | CommonVO.suserId/suserBgnde 기본값 (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, L129) | 신고자·범위·중복검사 | SecurityContextHolder 래퍼, 서버 주입 | 중 |
| EgovIdGnrService (간접) | 결재 ID 채번 | SanctnServiceImpl (sanctnIdGnrService) | 결재 ID | 공통 결재 모듈 결정 따름 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn | Y | 등록화면 결재선 include(psanctnKndId=CPW_00306, psanctnSjNm=acnutSj), 상세화면 결재이력 include, 결재 시 sanctnAfterCall 리플렉션 호출 | 10장 | CpclSatAcnutRegist.jsp:L18-21, CpclSatAcnutView.jsp:L14-15 |
| 첨부파일 | com.tyli.cpms.cocm.file | Y | 등록 `/file/fileUpload.do`, 상세 `/file/fileList.do` (잔고증명 등 금융 서류가 첨부될 수 있음 — 확인 필요) | 공통 파일 API + 다운로드 권한 연동 | CpclSatAcnutRegist.jsp:L120-121, CpclSatAcnutView.jsp:L101-102 |
| 공통코드 콤보 | `<ct:comm>` | Y | 본인관계(CPW_024) 콤보, CPS_060404의 계좌 콤보(SQL 직접 실행) | 코드 API / 계좌 선택 API | CpclSatAcnutRegist.jsp:L54, CpclSatExcRegist.jsp:L207 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Boot ③ 혼합 | 미결 (공통 결정) | 발주 기관 기준 |
| 계좌번호 보호 방식 | ① DB 암호화(TDE·컬럼) ② 애플리케이션 암호화 + 해시 검색 ③ 평문 유지 + 마스킹·통제 강화 | 미결 | 중복검사·LIKE 검색(srchTy=no)·관리부서 검색이 평문 비교에 의존 (6.2) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcl/satacnut/CpclSatAcnutMapper.xml | MyBatis | CpclSatAcnutMapper | 12 (+selectKey 1) | REGEXP_REPLACE, SUBSTR, TO_CHAR/TO_DATE, NVL, NVL2, REPLACE, SYSDATE, `\|\|`, MAX+1 채번, **PL/SQL 익명 블록(BEGIN…END;)** 2개, FROM DUAL | namespace 유지, PL/SQL 블록을 개별 SQL 2개로 분리, 채번 변경 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satacnut/CpclSatAcnutMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| (sql) satAcnutColumns | 공통 SELECT | TB_CPCL_SAT_ACNUT A, TB_COSY_CODE CA/CB, TB_COSY_PSN_USER_HIST U, TB_COSY_PSN_USER UU | list, view | REGEXP_REPLACE 마스킹, TO_CHAR | 없음 | **ACNUT_NO(평문 전체)와 MASK_ACNUT_NO를 함께 조회**. 마스킹식은 숫자만 추출 후 7~12번째 숫자만 `*` → 숫자 6자리 이하 계좌는 전혀 가려지지 않고, 하이픈 등 구분자는 제거됨 | CpclSatAcnutMapper.xml:L4-39 (L13-16) |
| list | select (EgovMap) | 위 | list/search.do, exceldown.do (CPS_060401), 상속 ajaxList/listAll | LIKE `\|\|` | 없음 | `WHERE A.APLCNT_USER_ID=#{suserId}` (범위 = suserId). 조건 srchAcnutAt, srchBgnde/srchEndde(UPD_DT 기준), srchTy(sj, **no=계좌번호 LIKE**, cn). `ORDER BY A.UPD_DT DESC` | CpclSatAcnutMapper.xml:L41-61 |
| view | select (CpclSatAcnutVO) | 위 | view/modify.do (CPS_060401), 상속 ajaxView.do, 결재 연결 URL(CNNC_RSC CPS_060401_03) | - | 없음 | `WHERE A.ACNUT_ID=#{acnutId}`만 — **신청자 조건 없음(IDOR)** | CpclSatAcnutMapper.xml:L63-66 |
| insert (selectKey) | selectKey BEFORE | TB_CPCL_SAT_ACNUT | insert.do | `'ACI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(ACNUT_ID,5))),0)+1)` | 없음 | MAX+1 → 동시 등록 시 PK 중복 위험 | CpclSatAcnutMapper.xml:L69-71 |
| insert | insert | TB_CPCL_SAT_ACNUT | insert.do | REPLACE, SYSDATE | 없음 | APLCNT_USER_ID/RGS/UPD = #{suserId}, APLCNT_USER_BGNDE=#{suserBgnde}, **STTUS_CD_ID=#{sttusCdId}(클라이언트 hidden 값)**, SANCTN_ID=결재 채번값 | CpclSatAcnutMapper.xml:L68-83 (L80) |
| update | update | TB_CPCL_SAT_ACNUT | update.do | REPLACE, SYSDATE | 없음 | **STTUS_CD_ID=#{sttusCdId}(요청값)**, `WHERE APLCNT_USER_ID=#{suserId} AND ACNUT_ID=#{acnutId}` → 소유 조건은 있으나 suserId가 요청으로 덮어써질 수 있음. 상태(진행·완료) 검사 없음 | CpclSatAcnutMapper.xml:L85-102 (L97, L100-101) |
| delete | delete | TB_CPCL_SAT_ACNUT | delete.do | - | 없음 | `WHERE APLCNT_USER_ID=#{aplcntUserId} AND ACNUT_ID=#{acnutId}` — **aplcntUserId는 hidden 필드 값**(CpclSatAcnutView.jsp:L9) → 세션 사용자와 무관하게 타인 계좌 삭제 가능. 상태 검사 없음, 이 계좌를 참조하는 사전신고(TB_CPCL_SAT_BEFORE_TRDE.ACNUT_ID) 존재 여부 검사 없음 | CpclSatAcnutMapper.xml:L104-108 |
| updateSttus | update | TB_CPCL_SAT_ACNUT | sanctnAfterCall, 상속 updateSttus.do/ajaxUpdateSttus.do(화면 호출 없음) | - | 없음 | `WHERE ACNUT_ID=#{acnutId} AND SANCTN_ID=#{sanctnId}` | CpclSatAcnutMapper.xml:L110-115 |
| selectTrgetAt | select (String) | TB_CPCL_SAT_APLCNT | list.do 오버라이드 | CASE WHEN COUNT | 없음 | `APLCNT_USER_ID=#{suserId} AND DEL_AT='N'` → 등록 버튼 표시 여부에만 사용 | CpclSatAcnutMapper.xml:L117-125 |
| duplchk | select (int) | TB_CPCL_SAT_ACNUT | insert/update 오버라이드, ajaxDuplChk.do | FROM DUAL | 없음 | `(본인 RGS_USER_ID 기준 같은 ACNUT_NO 건수) - (현재 ACNUT_ID가 계좌번호 보유면 1)` → **본인이 등록한 계좌끼리만 중복 검사**(가족 계좌를 다른 임직원이 중복 신고해도 통과). 하이픈 유무가 다르면 다른 번호로 판정 | CpclSatAcnutMapper.xml:L127-131 |
| itemList | select (EgovMap) | TB_CPCL_SAT_ACNUT_ITEM | addViewReference(view/modify/ajaxView), ajaxAcnutItemlistListAll.do (CPS_060404), CpclSatAcnutMngController | TO_CHAR(TO_DATE()) | 없음 | `APLCNT_USER_ID=#{aplcntUserId} AND ACNUT_ID=#{acnutId}` — 둘 다 요청 값일 수 있음(ajax) | CpclSatAcnutMapper.xml:L135-143 |
| insertItem | insert (PL/SQL 블록) | TB_CPCL_SAT_ACNUT_ITEM + TB_CPCL_SAT_ACNUT_ITEM_HIST | comSave (insert/update) | `BEGIN INSERT…; INSERT…; END;`, REPLACE(holdQy, ',', '') | 없음 | 종목 1건마다 본 테이블·이력 테이블에 동시 저장. HIST_BGNDT=저장 시각 | CpclSatAcnutMapper.xml:L145-163 |
| deleteItem | delete (PL/SQL 블록) | TB_CPCL_SAT_ACNUT_ITEM + _HIST | comSave(전체 삭제 후 재삽입), delete | `BEGIN DELETE…; DELETE…; END;` | 없음 | **이력 테이블까지 삭제** → 수정할 때마다 과거 보유 이력이 사라져 _HIST가 이력 역할을 못함(결함 의심) | CpclSatAcnutMapper.xml:L165-175 |
| selectAcnutIdList | select (EgovMap) | TB_CPCL_SAT_ACNUT | CPS_060404 `<ct:comm>` 직접 실행 | NVL2, `\|\|` | 없음 | **Mapper 인터페이스에 없는 SQL**(XML 전용). 표시명에 계좌번호 전체 포함. `APLCNT_USER_ID=#{aplcntUserId}`(JSP의 VO 값) | CpclSatAcnutMapper.xml:L178-189 |

- **GenericMapper에 선언됐지만 XML에 없는 id**: `save` (GenericMapper.java:L17-19). 상속 save.do/ajaxSave.do는 실패.
- **SQL Injection 위험 (`${}`)**: 이 Mapper XML에 `${}` 사용 없음 (전수 검색 0건).
- **정렬 파라미터 (확인 필요)**: 헤더 orderNm(ACNUT_AT, BSTBL_DE, BSTBL_PLACE, ACNUT_SJ, ACNUT_NO, RELATE_CD_ID, UPD_DT, STTUS_CD_ID) → PageBounds 정렬. 플러그인 이스케이프 여부 확인 불가 (CpclSatAcnutList.jsp:L75-82, CommonVO.java:L225-240).
- **PL/SQL 블록**: insertItem/deleteItem은 JDBC 드라이버·MyBatis 버전에 따라 동작이 달라질 수 있어 TO-BE에서 개별 문장 2개(또는 배치)로 분리 권장.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut *Impl.* | CpclSatAcnutServiceImpl 전 메서드 | @Transactional, 조회 readOnly | context-transaction.xml:L26-38 |
| insert 경계 | 첨부 comFile("S") → 결재ID 채번 → mapper.insert → comSave(deleteItem + insertItem N건) → 결재 저장 comSanctn("S") | 하나의 트랜잭션 | 동일 순서 유지 | CpclSatAcnutServiceImpl.java:L25-37, L61-78 |
| update 경계 | 첨부 → 결재ID → mapper.update → comSave → comSanctn | 동일. **mapper.update 결과 0건(소유자 불일치)이어도 comSave가 실행**되어 aplcntUserId/acnutId 조합의 종목이 지워지고 다시 쓰임 | update 건수 0이면 예외 | CpclSatAcnutServiceImpl.java:L39-51 |
| delete 경계 | 첨부 "D" → 결재 "D" → deleteItem → mapper.delete | 동일 | 소유·상태 검증 후 실행 | CpclSatAcnutServiceImpl.java:L53-59 |
| 결재 사후 처리 | sanctnAfterCall: COM_011_001~005 → COM_021_001~005로 매핑 후 updateSttus. **COM_011_006(승인반려)은 매핑이 없어 STTUS_CD_ID가 빈 값으로 갱신됨** (※ 정정 2026-12-03: AS-IS 결재 엔진은 승인반려(COM_011_006) 시 업무 콜백을 호출하지 않으므로 현재는 발생하지 않음 — blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L470-L484. TO-BE에서 모든 결재 상태를 콜백·이벤트로 전달하면 위험해지므로 매핑 규칙은 여전히 정해야 함. Sanctn_pgm_request.md 10.2 참조)(결재종류 CPW_00306에서 006 발생 여부 확인 필요) | 결재 서비스 트랜잭션 안에서 호출 | 결재 콜백 인터페이스, 매핑 누락 시 예외 | CpclSatAcnutServiceImpl.java:L84-115 |
| 메일 | 없음 (결재 콜백 후 커밋 전 메일 발송 패턴 해당 없음) | - | - | grep 결과 Trsm/Thread 0건 |
| 예외 삼킴 | Controller try/catch 후 FlashAttribute 실패 메시지 | 서비스 경계에서 예외 전파되어 롤백은 됨 | @RestControllerAdvice | CpclSatAcnutController.java:L80-91 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 계좌 ID (ACNUT_ID) | selectKey `'ACI_'\|\|MAX(숫자부)+1` | TB_CPCL_SAT_ACNUT | DB 시퀀스 또는 채번 테이블+락, 'ACI_n' 형식 유지 (CpclSatAcnutMapper.xml:L69-71) |
| 종목 순번 (ACNUT_ITEM_SN) | 배열 인덱스+1 (화면의 acnutItemSnArr 값은 무시) | TB_CPCL_SAT_ACNUT_ITEM | 유지 (CpclSatAcnutServiceImpl.java:L68) |
| 종목 이력 시각 (HIST_BGNDT) | DateUtil.getNow("yyyyMMddHHmmss") | TB_CPCL_SAT_ACNUT_ITEM_HIST | 유지, 단 이력 삭제 정책 재검토 (CpclSatAcnutServiceImpl.java:L74) |
| 결재 ID (SANCTN_ID) | SanctnService.getSanctnId | 확인 필요 (context-idgen.xml) | 공통 결재 모듈 결정 따름 |
| 첨부 묶음 ID (UNITY_ID) | FileService.comFile | 확인 필요 | 공통 파일 모듈 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpcl/satacnut/*")` (CpclSatAcnutController.java:L31). 2인자 생성자 → 뷰 이름 `tilessub/cpcl/satacnut/CpclSatAcnut{List|View|Regist}` (GenericController.java:L69-75, L836-854, L906-936).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| **오버라이드** list (trgetAt 추가) | /cpcl/satacnut/list.do | GET/POST | String(뷰) | CpclSatAcnutList (list, trgetAt) | 메뉴 진입, Regist 목록 버튼 (CPS_060401) | GET /api/cpcl/sat/accounts?page&size&srch… (본인 건) + GET /api/cpcl/sat/accounts/eligibility | 변경 | CpclSatAcnutController.java:L45-50, CpclSatAcnutRegist.jsp:L129 |
| 상속 search | /cpcl/satacnut/search.do | GET/POST | String(뷰) | 동일 (search는 list 오버라이드를 통과 — 같은 메서드에 두 URL 매핑) | List L43, View L110 | 위와 동일 | 변경 | GenericController.java:L143, CpclSatAcnutList.jsp:L43 |
| 상속 view (addViewReference: ilist) | /cpcl/satacnut/view.do | GET/POST | String(뷰) | CpclSatAcnutView (계좌번호 전체, 종목, 결재이력, 첨부) | List 행 클릭, 저장 후 리다이렉트, 결재함 연결 | GET /api/cpcl/sat/accounts/{acnutId} (종목 포함, 소유자·결재자만) | 변경 | GenericController.java:L203-218, CpclSatAcnutController.java:L39-43, CpclSatAcnutList.jsp:L112 |
| 상속 regist | /cpcl/satacnut/regist.do | GET/POST | String(뷰) | CpclSatAcnutRegist | List L53(trgetAt=Y), View L111 | 제거 (React 라우팅) | 제거 | GenericController.java:L228-236 |
| 상속 modify | /cpcl/satacnut/modify.do | GET/POST | String(뷰) | CpclSatAcnutRegist (조회 VO + 종목) | View L113 (calBtn) | 상세 API 재사용 | 제거 | GenericController.java:L246-261 |
| **오버라이드** ajaxDuplChk | /cpcl/satacnut/ajaxDuplChk.do | POST | ModelAndView(jsonView) | {resultCd, message} | Regist 저장 전 (acnutAt=Y) | GET /api/cpcl/sat/accounts/duplicate-check?acnutNo= | 변경 | CpclSatAcnutController.java:L129-154, CpclSatAcnutRegist.jsp:L214-230 |
| **오버라이드** insert | /cpcl/satacnut/insert.do | POST | ModelAndView(Redirect) | 중복이면 Regist 뷰(메시지 빈 값), acnutAt=Y면 검증, N이면 계좌번호·개설일 공백 처리 → redirect view.do | Regist (임시저장 COM_021_001, 결재상신 COM_021_003) | POST /api/cpcl/sat/accounts (action=TEMP\|SUBMIT) | 변경 | CpclSatAcnutController.java:L52-92, CpclSatAcnutRegist.jsp:L130-131, L275, L292 |
| **오버라이드** update | /cpcl/satacnut/update.do | POST | ModelAndView(Redirect) | acnutAt=Y면 검증+중복, N이면 공백 처리 | Regist | PUT /api/cpcl/sat/accounts/{acnutId} | 변경 | CpclSatAcnutController.java:L94-127 |
| 상속 delete | /cpcl/satacnut/delete.do | POST | ModelAndView(Redirect) | redirect list.do | View L114 (calBtn), Regist L132 | DELETE /api/cpcl/sat/accounts/{acnutId} | 변경 | GenericController.java:L407-424, CpclSatAcnutServiceImpl.java:L53-59 |
| **오버라이드** exceldown | /cpcl/satacnut/exceldown.do | POST | void | xlsx 12컬럼(계좌번호는 maskAcnutNo), service.list 전체 | List L54 (trgetAt=Y) | GET /api/cpcl/sat/accounts/excel | 변경 | CpclSatAcnutController.java:L171-200 |
| **추가** ajaxAcnutItemlistListAll | /cpcl/satacnut/ajaxAcnutItemlistListAll.do | POST | ModelAndView(jsonView) | {itemList} — 요청 aplcntUserId·acnutId 그대로 조회 | CPS_060404 사후신고 등록 "종목 보기" | GET /api/cpcl/sat/accounts/{acnutId}/items (인증 사용자 소유 계좌만) | 변경 | CpclSatAcnutController.java:L156-168, CpclSatExcRegist.jsp:L375-394 |
| (SQL 직접) selectAcnutIdList | `<ct:comm queryKey=…>` | - | JSP 렌더링 시 SqlSession 실행 | select 옵션 | CPS_060404 사후신고 등록 계좌 콤보 | GET /api/cpcl/sat/accounts/selectable (완료·보유, 본인) | 대체 | CpclSatAcnutMapper.xml:L178-189, CpclSatExcRegist.jsp:L207, L268 |

- 화면 공통 include: `/goPagination.do`, `/sanctn/incSanctnLine.do`(Regist), `/sanctn/incSanctn.do`(View), `/file/fileUpload.do`, `/file/fileList.do`.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL** (JSP·JS 전수 검색 결과 호출 없음)

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do | 목록 | 동작함 (suserId 범위). **ajaxList는 JSON으로 ACNUT_NO 평문 전체 반환** | 제거 |
| ajaxView.do | JSON 상세 | 동작함. **acnutId만으로 타인 계좌번호·종목 JSON 반환**, 리소스 미등록 | 제거. 즉시 차단 권장 |
| save.do, ajaxSave.do | save | XML id 없음 → 실패 | 제거 |
| updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | XML `updateSttus` 있음 → acnutId+sanctnId+sttusCdId로 **결재 없이 COM_021_005(완료) 처리 가능**. 리소스 미등록 | 제거. 즉시 차단 권장 |
| ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON 저장/삭제 | 상속 원본(GenericController)이 호출되어 **insert/update 오버라이드의 계좌번호 중복 검사·보유여부 분기를 건너뜀**. 서비스 오버라이드(종목 처리)는 적용. 리소스 미등록 | 제거 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | VO에 템플릿명 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcl/satacnut/{동작}.do | /api/cpcl/sat/accounts REST. CPS_060404가 쓰는 계좌 선택·종목 조회 API를 **메뉴 공통**으로 1벌 제공 |
| 요청 파라미터 | @ModelAttribute VO + @SessionAttributes, 병렬 배열 6개(acnutItemSnArr, acqsDeArr, itemNmArr, holdQyArr, acqspcArr, rmArr) | JSON DTO, `items:[{acqsDe,itemNm,holdQy,acqspc,rm}]`. 신청자 ID는 요청에서 받지 않음 |
| 응답 형식 | Tiles JSP / RedirectView+Flash / jsonView(모델 전체) | { code, message, data } — 계좌번호는 기본 마스킹, 전체 번호는 소유자 수정 화면 등 필요한 API에서만 |
| 오류 응답 | 예외 삼킴, 중복 시 빈 메시지로 등록화면 복귀 | ProblemDetail, 중복은 409 + 메시지 |
| 페이징 | PageBounds(pageUnit=20) | page, size, totalCount |
| 날짜·숫자 | BSTBL_DE·ACQS_DE 'YYYYMMDD' 저장/'YYYY-MM-DD' 표시, holdQy 콤마 제거 저장 | 서버에서 정규화 |
| 상태 전이 | 클라이언트 hidden sttusCdId | 서버가 action으로 결정 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 체크, selectedMenuId, postHandle 시스템 로그(list/search→COM_004_001, view→002, insert→003, update→004, delete→005, exceldown→008). **ajaxAcnutItemlistListAll.do·ajaxDuplChk.do는 접미사 매핑에 없어 기록되지 않음** | *.do | 감사 로그 AOP + 개인정보 접속기록 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L42-77, L120-165 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | 금지 필드 없음 → suserId, suserBgnde, aplcntUserId, sttusCdId, sanctnId, rgsUserId 모두 바인딩 | 이 Controller | DTO로 바인딩 대상 제한 | CpclSatAcnutController.java:L202-207 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | error.jsp | @RestControllerAdvice |
| Controller try/catch 삼킴 | insert/update/ajaxDuplChk/ajaxAcnutItemlistListAll (CpclSatAcnutController.java:L84-88, L119-123, L146-150, L162-166) | 예외 전파 |
| 중복 계좌 오류 메시지 누락 | insert에서 duplchk≠0이면 `validateMsg(bindingResult)`를 쓰는데 bindingResult에 오류가 없어 **빈 메시지**로 등록화면 복귀 (CpclSatAcnutController.java:L59-65). update도 동일(L104-109) | 중복 전용 메시지(cpw.cl.sat.msg.unuse.acnutNo) |
| sanctnAfterCall 예외 래핑 | → BaseException (CpclSatAcnutServiceImpl.java:L110-114) | 업무 예외 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | Regist `/file/fileUpload.do` include, insert/update 시 fileService.comFile(request, entity, "S") | 공통 파일 모듈 설정 (확인 필요) | 공통 업로드 API, 금융 서류 첨부 시 다운로드 권한을 계좌 소유자·결재자·관리부서로 제한 |
| 첨부 조회 | View `/file/fileList.do` include | - | GET /api/files?unityId= + 권한 연동 |
| 엑셀 다운로드 | 오버라이드 exceldown → ExcelUtil.excelDownload, 12컬럼(aplcntUserNm, aplcntUserId, aplcntDeptNm, acnutAt, bstblDe, bstblPlace, acnutSj, **maskAcnutNo**, relateCdNm, updDt, updUserNm, sttusCdNm). 헤더 1·2열이 같은 라벨(cpw.cl.sat.aplcntUser) | 건수 제한 없음, 범위 = suserId | SXSSF, 같은 컬럼 유지, 마스킹 규칙 강화(6.2) (CpclSatAcnutController.java:L171-200) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름. 계좌 변경 API는 CSRF 보호 필수 |
| 세션 상태 | @SessionAttributes(CpclSatAcnutVO) 제거 — 계좌번호가 세션에 남지 않게. 수정·삭제 시 소유자·결재ID·상태는 DB 재조회 |
| 응답 캐시 | 계좌번호 포함 응답에 Cache-Control: no-store |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 | egov-security 세션, LoginVO | 공통 결정 | context-security.xml |
| URL 권한 등록 | TB_COSY_RSC 9개: CPS_060401_01~09(list, search, view, regist, modify, insert, update, delete, exceldown, 모두 SECU_AT=Y), 메뉴 CPS_060401에만 연결. **ajaxDuplChk.do, ajaxAcnutItemlistListAll.do, 상속 ajax*/updateSttus.do는 미등록** → 로그인만으로 호출 가능 | /api/cpcl/sat/accounts/** 권한 신규 등록, 명시하지 않은 API는 만들지 않음 | INSERT_CPSOL_MENU.sql:L1373-1381, L2809-2817, context-security.xml:L101-133 |
| 메뉴별 권한 문제 | CPS_060404 사용자가 쓰는 종목 조회 URL이 미등록이라 권한 없이 동작. TO-BE에서 CPS_060401 권한만 걸면 사후신고 화면이 깨짐 | 종목·계좌선택 API 권한 = CPS_060401 또는 CPS_060404 | 공유 현황 |
| 결재자 접근 | 결재 연결 리소스가 CPS_060401_03(view.do, SECU_AT=Y) → 결재자가 CPS_060401 메뉴 권한이 없으면 결재 문서에서 상세가 거부될 수 있음 (운영 권한 데이터 확인 필요) | 결재자 조회 권한을 결재선 기준으로 부여 | INSERT_CPSOL_BASIS.sql:L109 |
| 세션 사용자 | CommonVO.suserId/suserBgnde 기본값 = 세션. SQL에서 APLCNT_USER_ID, RGS/UPD_USER_ID, 목록 범위, 중복검사, 대상자 여부에 사용 | 서버에서 인증 정보로 주입 | CommonVO.java:L126, L129 |
| **범위 위조 — suserId** | DISALLOWED_FIELDS 빈 배열 + setSuserId public → 요청 파라미터 `suserId`로 (1) list/search/exceldown/ajaxList에서 **타인의 계좌 목록·계좌번호 전체 조회·엑셀 다운로드**, (2) insert로 타인 명의 계좌 등록, (3) update로 타인 계좌 수정 가능 (확인 필요: 바인딩 순서 런타임 검증) | DTO에 해당 필드 없음, 인증 정보에서만 | CpclSatAcnutController.java:L202-207, CpclSatAcnutMapper.xml:L43, L78, L100 |
| **범위 위조 — hidden aplcntUserId** | (1) delete가 hidden `aplcntUserId` + `acnutId`로 삭제 → **타인 계좌·종목 삭제**, (2) ajaxAcnutItemlistListAll이 요청 aplcntUserId+acnutId로 **타인 보유 종목·수량·취득가액 조회**(CPS_060404 화면의 hidden 값을 바꾸면 됨) | 소유자 = 인증 사용자로 서버 고정 | CpclSatAcnutMapper.xml:L106, L141-142, CpclSatAcnutView.jsp:L9, CpclSatExcRegist.jsp:L10, L377 |
| **데이터 권한(IDOR)** | view/modify/ajaxView는 acnutId만으로 조회 → 계좌 ID(ACI_n, 순번이라 추측 쉬움)만 알면 **타인·가족 계좌번호 전체, 개설지점, 종목 내역 열람**. 수정·삭제 버튼은 calBtn(상태 003/005 또는 등록자≠본인이면 숨김)으로 **화면 제어만** | 조회: 소유자·결재선·관리부서 권한. 수정·삭제: 소유자 + 상태(001/002/004) 서버 검증 | CpclSatAcnutMapper.xml:L65, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satacnut/CpclSatAcnutVO.java:L53-63, CpclSatAcnutView.jsp:L112-114 |
| **상태 위조(요청 그대로 저장)** | insert/update가 hidden `sttusCdId`를 그대로 저장 → COM_021_005(완료)로 저장하면 결재 없이 완료 계좌가 되어 **사전신고 계좌 콤보(selectAcnutList)·사후신고 계좌 콤보(selectAcnutIdList)·관리부서 현황(CNF_060402)에 바로 노출**. 상속 updateSttus.do로도 상태 변경 가능 | 서버가 상태 결정, updateSttus 외부 노출 금지 | CpclSatAcnutMapper.xml:L80, L97, L110-115, L186, CpclSatAcnutRegist.jsp:L275 |
| 1인 결재 | 결재종류 CPW_00306은 SANCTN_ONE_AT='Y' → 결재선에 기안자 1명만 두면 본인이 승인해 완료 가능 | 계좌신고는 관리부서 승인 필수 여부 업무 확인 | INSERT_CPSOL_BASIS.sql:L109, IncSanctnLine.jsp:L328-332 |
| 신고대상자 검증 | trgetAt=Y일 때만 등록 버튼 표시(화면 제어), insert에 서버 검사 없음 | 대상자 아닌 사용자 등록 거부 | CpclSatAcnutList.jsp:L50, CpclSatAcnutController.java:L52-92 |

#### 8.1.1 개인정보·금융정보 항목 (이 프로그램이 저장·노출하는 것)

| 항목 | 컬럼/필드 | 성격 | 저장 형태 | 노출 위치 (AS-IS) | TO-BE 요구 | 출처 |
|---|---|---|---|---|---|---|
| 계좌번호 | TB_CPCL_SAT_ACNUT.ACNUT_NO / acnutNo | 금융정보(개인 식별 가능, 가족 명의 포함) | **평문**, 최대 100byte | 목록 화면 **전체 번호**(CpclSatAcnutList.jsp:L95), 상세(CpclSatAcnutView.jsp:L40), 수정 폼, 사전신고 등록 콤보·목록·상세(No.41), 사후신고 계좌 콤보(selectAcnutIdList 표시명), ajaxList/ajaxView JSON, 세션 VO. 엑셀만 부분 마스킹(maskAcnutNo) | 저장 암호화 여부 결정(5.3), 화면·엑셀·JSON 기본 마스킹, 전체 번호는 소유자 수정 시에만, 검색(srchTy=no)은 완전일치·해시 검색 검토 | CpclSatAcnutMapper.xml:L13-16, L56, L181 |
| 마스킹 규칙 | MASK_ACNUT_NO | - | SQL 계산 | 숫자만 추출 후 7~12번째 숫자만 `*` → 6자리 이하·13자리 이상 계좌의 앞·뒤 노출, 형식 소실 | 공통 마스킹 유틸(서버)로 일원화 | CpclSatAcnutMapper.xml:L14-16 |
| 계좌명·개설지점·개설일 | ACNUT_SJ, BSTBL_PLACE, BSTBL_DE | 금융정보 | 평문 | 목록·상세·엑셀 | 접근 통제 대상 | CpclSatAcnutMapper.xml:L10-12 |
| 본인관계 | RELATE_CD_ID (CPW_024: 본인·배우자·자녀·부모·기타) | **제3자(가족) 정보 존재 표시** | 코드 | 목록·상세·엑셀 | 가족 계좌 수집 동의·고지 여부 확인 | INSERT_CPSOL_CODE.sql:L294-298 |
| 거래금액·내용 | DLAMT, ACNUT_CN | 금융정보 | 평문 | 상세·수정 | 접근 통제 대상 | CpclSatAcnutMapper.xml:L17-18 |
| 보유 종목 | TB_CPCL_SAT_ACNUT_ITEM(.HIST): ITEM_NM, HOLD_QY, ACQSPC, ACQS_DE, RM | 금융정보(보유 자산) | 평문 | 상세, CPS_060404 종목 불러오기 JSON, 관리부서 상세 | 소유자·결재선·관리부서만 | CpclSatAcnutMapper.xml:L135-163 |
| 신청자 식별정보 | APLCNT_USER_ID, USER_NM, DEPT_NM, UPD_USER_NM | 개인정보 | 평문 | 엑셀(ID·이름·부서), 상세 | 엑셀 다운로드 사유·이력 기록 검토 | CpclSatAcnutController.java:L175 |
| 첨부파일 | UNITY_ID | 금융 서류 가능(확인 필요) | 파일 | 상세 첨부 목록 | 다운로드 권한 연동 | CpclSatAcnutView.jsp:L101-102 |

#### 8.1.2 접근 통제 요구 (TO-BE)

| 기능 | 허용 주체 | 서버 검증 | 비고 |
|---|---|---|---|
| 목록·엑셀 | 본인(인증 사용자) | APLCNT_USER_ID = 인증 사용자 고정 | 요청으로 범위 지정 불가 |
| 상세 | 본인, 해당 결재 건 결재선, 관리부서(CNF_060402 권한) | acnutId 소유·결재선 조회 | 관리부서는 별도 API(CpclSatAcnutMng)로 분리 유지 |
| 등록 | 신고대상자(TB_CPCL_SAT_APLCNT, DEL_AT='N') | selectTrgetAt 서버 검사 | |
| 수정·삭제 | 본인, 상태 001/002/004 | 소유·상태 검사, 사전신고 참조 시 삭제 차단 여부 결정 | |
| 종목 조회(CPS_060404) | 본인 소유 계좌 | aplcntUserId 요청값 무시 | |
| 계좌 선택 목록(CPS_060404, No.41) | 본인 | 완료·보유 계좌만 | |
| 상태 변경 | 결재 모듈 콜백만 | 외부 API 없음 | |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로는 확인 필요 (6.2)
- [ ] 데이터 권한(IDOR): view/modify/ajaxView/delete/ajaxAcnutItemlistListAll (8.1)
- [ ] 범위 위조: suserId(목록·등록·수정), hidden aplcntUserId(삭제·종목 조회) (8.1)
- [ ] 상태 위조: sttusCdId 요청 저장, updateSttus.do 노출 (8.1)
- [ ] 미등록 URL: ajax*·updateSttus·ajaxAcnutItemlistListAll (7.1 B)
- [ ] 개인정보 암호화 대상 컬럼: ACNUT_NO 평문 — 암호화 모듈의 Jakarta·JDK 21 호환성 포함 결정 (8.1.1)
- [ ] 마스킹 일관성: 화면 전체 노출 vs 엑셀 부분 마스킹 (8.1.1)
- [ ] XSS: HTMLTagFilter, `<c:out>`, 종목 불러오기 clearXSS (CpclSatExcRegist.jsp:L386-390)
- [ ] CSRF: 상태 변경 URL GET/POST 모두 허용
- [ ] 세션에 계좌번호 포함 VO 보관 (2.2)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpcl/satacnut에 @Scheduled, Quartz, JobLauncher 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satacnut/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 연동 (사내 결재 모듈) | com.tyli.cpms.cosy.sanctn | 양방향(내부) | 공통 서비스 + 리플렉션 콜백 | 저장 시 GenericServiceImpl 패턴 그대로(오버라이드 안에서 호출): `sanctnService.getSanctnId(request, entity)` → mapper.insert/update → comSave → `comSanctn(request, entity, "S")`(연결 파라미터 `acnutId=…`(getCnncParam), 상신 여부 getSanctnSttusCdId: 003이면 true). 결재 처리 시 결재종류 `CPW_00306`(STTUS_CLASS_NM=CpclSatAcnutServiceImpl, sanctnAfterCall)을 `context.getBean("cpclSatAcnutServiceImpl")` + `getDeclaredMethod("sanctnAfterCall", EgovMap)`로 호출. 결재상태 COM_011_001~005 → 업무상태 COM_021_001~005, 006 매핑 없음 | 이벤트 | 결재 콜백 인터페이스(SanctnCallback) + 결재종류별 Bean 등록, 리플렉션 제거, 매핑 누락 시 예외 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L670-712, CpclSatAcnutVO.java:L64-72, CpclSatAcnutServiceImpl.java:L84-115, INSERT_CPSOL_BASIS.sql:L109 |
| 메일·알림 | - | - | - | 해당 없음 (sanctnAfterCall에 TrsmUtil/Thread 없음) — CpclBcs의 "결재 콜백 후 커밋 전 메일" 패턴 없음 | - | - | grep 결과 |
| 증권사·외부 계좌 조회 | - | - | - | 해당 없음 (계좌번호는 사용자 입력, 외부 검증 연계 없음) | - | - | HttpURLConnection/RestTemplate 0건 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg | SLF4J. 로그에 계좌번호·종목 출력 금지(마스킹 레이아웃) |
| 접속·감사 로그 | CustomInterceptor.postHandle SysLog: 처리코드·메뉴ID·URL·IP·사용자만, `sysLogCn=""` → **누가 어떤 계좌(acnutId)·누구의(aplcntUserId) 정보를 봤는지 남지 않음**. ajaxAcnutItemlistListAll.do·ajaxDuplChk.do·ajaxView.do 중 앞의 둘은 처리코드 매핑이 없어 아예 기록 안 됨 | 감사 로그 이관 + 대상 ID 기록 (CustomInterceptor.java:L42-77, L146, L162) |
| **개인정보 접속기록** | 별도 개인정보 조회 이력 테이블·모듈 없음 (Privacy/Indvdl 검색 결과 이 프로그램 관련 0건) | **필수 신설 권장**: 계좌번호·종목을 조회·다운로드·수정·삭제할 때 접속자 ID, 일시, 접속지(IP), 정보주체(aplcntUserId, 가족 계좌면 관계코드), 수행업무(조회/다운로드/수정/삭제), 대상 acnutId를 기록. 엑셀 다운로드는 다운로드 사유 입력 여부 업무 결정. 보존 기간·위변조 방지는 개인정보 안전성 확보조치 기준에 따름(정확한 법적 기준은 확인 필요) |
| 대량 조회 감시 | 없음 | 단시간 다수 acnutId 조회(순번 추측) 탐지 |
| 결재 콜백 실패 | BaseException으로 래핑, 결재 트랜잭션 롤백 | 실패 알림·모니터링 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | Eclipse 프로젝트, WAR (공통 기준선) | 공통 문서 따름 | 암호화 채택 시 키 관리(KMS·환경변수) 추가 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 보안 | 계좌번호는 응답·엑셀·로그에서 기본 마스킹 | 평문 노출 0건 (소유자 수정 화면 제외) | 응답 점검 |
| NF-002 | 보안 | 계좌·종목 조회·다운로드 시 개인정보 접속기록 100% 기록 | 누락 0건 | 감사 로그 대조 |
| NF-003 | 정합성 | 동시 등록 시 ACNUT_ID 중복 없음 | 0건 | 동시성 테스트 |
| NF-004 | 성능 | 목록·상세 응답 시간 | AS-IS 이하 | 부하 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 등록(보유/미보유, 종목 N건), 수정, 삭제, 중복검사, 결재 콜백 상태 매핑(001~006) | 분기 100% |
| API 비교 테스트 | 목록·상세·엑셀(CPS_060401), 종목 조회·계좌 선택(CPS_060404) | 데이터 일치(마스킹 정책 변경분은 승인) |
| SQL 결과 비교 | 12개 SQL | 100% 일치 |
| 통합 테스트 | 계좌 등록→결재 완료→사전신고(No.41) 계좌 콤보→사후신고(CPS_060404) 계좌 콤보·종목 불러오기→관리부서 현황(CNF_060402) | 시나리오 통과 |
| 보안 점검 | 타인 acnutId 상세·삭제, suserId/aplcntUserId 위조, sttusCdId=COM_021_005 저장, updateSttus 호출 → 모두 거부 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 실사용 기능(목록·상세·등록·수정·삭제·엑셀·중복검사·종목조회·계좌선택)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl 상속을 제거하고 첨부·결재 서비스를 조합으로 호출한다 | 5.1, 6.3 | TC-EGV-002 | |
| REQ-EGV-003 | commons-validator 규칙(acnutAt 필수, acnutSj 필수·500byte, acnutNo 필수·100byte, bstblDe 필수·yyyy-MM-dd, bstblPlace 필수·200byte, relateCdId 필수, acnutCn 4000byte)을 "계좌 보유 시" 검증 그룹으로 Bean Validation에 옮긴다 | validator/cpcl/satacnut/CpclSatAcnut.xml:L8-54, CpclSatAcnutController.java:L67-78 | TC-EGV-003 | |
| REQ-EGV-004 | EgovMap·egov @Mapper·egov 예외·EgovMessageSource를 표준으로 바꾼다 | 5.1 | TC-EGV-004 | |
| REQ-DAT-001 | SQL 12개를 이관하고 결과가 AS-IS와 같아야 한다 (selectAcnutIdList는 Mapper 인터페이스에 정식 메서드로 추가) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | insertItem/deleteItem PL/SQL 블록을 개별 SQL로 분리하고 한 트랜잭션으로 처리한다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | ACNUT_ID 채번을 동시성이 보장되는 방식으로 바꾸고 'ACI_n' 형식을 유지한다 | 6.4 | TC-DAT-003 | |
| REQ-DAT-004 | 종목 이력(TB_CPCL_SAT_ACNUT_ITEM_HIST)을 수정 시 삭제하지 않도록 할지 업무 확인 후 반영한다 | 6.2 deleteItem | TC-DAT-004 | |
| REQ-DAT-005 | 수정 대상 건수 0이면(소유자 불일치) 종목 처리를 하지 않고 오류를 반환한다 | 6.3 | TC-DAT-005 | |
| REQ-DAT-006 | 계좌번호 중복 기준(본인 등록 건만 vs 전사, 구분자 정규화)을 업무 확인 후 정한다 | 6.2 duplchk | TC-DAT-006 | |
| REQ-DAT-007 | 사전신고에 사용된 계좌의 삭제 규칙(차단/허용)을 정한다 | 6.2 delete | TC-DAT-007 | |
| REQ-WEB-001 | 계좌 목록 API는 보유여부·기간(수정일)·검색유형(sj/no/cn)과 페이징을 지원하고 범위는 인증 사용자 본인으로 고정한다 | 7.1, 6.2 list | TC-WEB-001 | |
| REQ-WEB-002 | 종목 조회 API와 계좌 선택 API를 메뉴 공통(CPS_060401 상세, CPS_060404 사후신고, No.41 사전신고)으로 1벌 설계한다 | 공유 현황, 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 등록·수정 API는 종목 배열을 받아 저장하고, 계좌 미보유면 계좌번호·개설일을 비우며, 임시저장/결재상신 action에 따라 서버가 상태를 정한다 | 7.1, 8.1 | TC-WEB-003 | |
| REQ-WEB-004 | 계좌번호 중복 시 전용 오류 메시지를 반환한다 (AS-IS 빈 메시지 결함 수정) | 7.4 | TC-WEB-004 | |
| REQ-WEB-005 | 엑셀 API는 AS-IS 12개 컬럼·헤더·파일명을 유지하고 계좌번호는 마스킹, 스트리밍으로 생성한다 | 7.5 | TC-WEB-005 | |
| REQ-WEB-006 | 미사용 상속 URL(listAll, ajaxList, ajaxView, save, updateSttus, ajaxInsert/Update/Delete/UpdateSttus, exceldownJxls/Jsp)은 만들지 않는다 | 7.1 (B) | TC-WEB-006 | |
| REQ-SEC-001 | 계좌 CRUD·엑셀은 CPS_060401 권한, 종목 조회·계좌 선택은 CPS_060401 또는 CPS_060404(및 No.41 CPS_060402) 권한으로 분리 부여한다 | 8.1, 공유 현황 | TC-SEC-001 | |
| REQ-SEC-002 | 상세·종목 조회는 소유자·결재선·관리부서만, 수정·삭제는 소유자이고 상태 001/002/004일 때만 허용한다 (서버 검증) | 8.1.2 | TC-SEC-002 | |
| REQ-SEC-003 | 신청자 ID·등록자·상태·결재ID는 요청 값이 아닌 인증 정보·DB 값으로만 정한다 (suserId, aplcntUserId, sttusCdId, sanctnId 바인딩 금지) | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 신고대상자가 아닌 사용자의 등록을 서버에서 거부한다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 계좌번호 저장 암호화 여부를 결정하고, 응답·엑셀·로그에서 공통 마스킹 규칙을 적용한다 | 8.1.1, 5.3 | TC-SEC-005 | |
| REQ-SEC-006 | 계좌번호 포함 VO를 세션에 저장하지 않고, 계좌 응답에 no-store를 적용한다 | 7.6 | TC-SEC-006 | |
| REQ-SEC-007 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2 | TC-SEC-007 | |
| REQ-INT-001 | 결재 콜백(sanctnAfterCall)을 결재 모듈 콜백 인터페이스로 바꾸고 COM_011→COM_021 매핑을 유지하며 006(승인반려) 처리 규칙을 정한다 | 10, 6.3 | TC-INT-001 | |
| REQ-INT-002 | 1인(기안자) 결재 허용(SANCTN_ONE_AT='Y') 유지 여부를 업무 확인 후 반영한다 | 8.1 | TC-INT-002 | |
| REQ-LOG-001 | 계좌·종목의 조회·다운로드·수정·삭제 시 개인정보 접속기록(접속자, 일시, IP, 정보주체, 수행업무, 대상ID)을 남긴다 | 11 | TC-LOG-001 | |
| REQ-LOG-002 | 시스템 접속 로그를 TO-BE API에도 같은 처리코드·메뉴ID로 남기고 ajax 조회도 누락 없이 기록한다 | 7.3, 11 | TC-LOG-002 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 종목 조회 `itemList`**: CPS_060401 상세, CPS_060404 사후신고 "종목 보기"(ajax), 관리부서 CNF_060402 상세가 같은 SQL을 씀. 조회 키를 인증 사용자로 고정하면 관리부서 상세가 깨지고, 관리부서용으로 범위를 넓히면 현업 ajax에서 타인 종목 조회가 열림 | 상 | 상 | 현업용(본인 고정)·관리부서용 API 분리 | |
| RSK-002 | **공유로 인한 변경 영향 — 계좌 선택 SQL**: `selectAcnutIdList`(CPS_060404, XML 전용)와 `selectAcnutList`(No.41 사전신고 Mapper)가 같은 조건(보유·완료)을 따로 구현. 상태 코드·보유여부 규칙을 이 프로그램에서 바꾸면 두 화면의 계좌 콤보가 달라짐 | 중 | 중 | 계좌 선택 API 1벌로 통합 | |
| RSK-003 | **공유로 인한 변경 영향 — 상태 코드**: 사전신고·사후신고·관리부서 현황이 모두 STTUS_CD_ID='COM_021_005'인 계좌만 사용. 결재 콜백·상태 매핑 변경 시 하위 3개 프로그램이 깨짐 | 상 | 하 | 상태 전이 규칙 공통 문서화 | |
| RSK-004 | **공유로 인한 변경 영향 — VO·세션**: CpclSatAcnutVO를 CpclSatAcnutMngController와 공유하고 세션 속성명도 같음. VO 필드·getCalBtn 변경이 관리부서 화면에 전파되고, 세션 VO가 섞일 수 있음 | 중 | 중 | DTO 분리, 세션 제거 | |
| RSK-005 | **공유로 인한 변경 영향 — 마스킹 규칙**: 같은 마스킹식이 이 XML, CpclSatAcnutMngMapper.xml, CpclSatBeforeMapper.xml(2곳)에 복제. 한 곳만 바꾸면 화면별 마스킹이 달라짐 | 중 | 상 | 서버 공통 마스킹 유틸 | |
| RSK-006 | **공유로 인한 변경 영향 — 권한**: CPS_060404가 미등록 URL에 의존. TO-BE에서 CPS_060401 권한만 걸면 사후신고 화면이 깨짐 | 중 | 중 | REQ-SEC-001 | |
| RSK-007 | IDOR·범위 위조로 임직원·가족 계좌번호·보유 종목 유출, 타인 계좌 삭제 | 상 | 중 | REQ-SEC-002, 003 | |
| RSK-008 | 상태 위조·updateSttus 노출·1인 결재로 승인 없이 완료 계좌 생성 → 사전신고 통제 무력화 | 상 | 중 | REQ-SEC-003, REQ-INT-002 | |
| RSK-009 | 계좌번호 평문 저장 — 개인정보 안전성 기준 미충족 가능 | 상 | 중 | REQ-SEC-005 | |
| RSK-010 | 결재 콜백 리플렉션(Bean 이름·메서드명) 변경 시 런타임 실패, 006 매핑 누락으로 상태 공백 (※ 정정 2026-12-03: AS-IS 결재 엔진은 승인반려(COM_011_006) 시 업무 콜백을 호출하지 않으므로 현재는 발생하지 않음 — blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L470-L484. TO-BE에서 모든 결재 상태를 콜백·이벤트로 전달하면 위험해지므로 매핑 규칙은 여전히 정해야 함. Sanctn_pgm_request.md 10.2 참조) | 상 | 중 | REQ-INT-001 | |
| RSK-011 | MAX+1 채번 PK 충돌 | 중 | 하 | REQ-DAT-003 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 계좌번호 암호화 방식(DB/애플리케이션/미적용)과 검색·중복검사 방식 | 5.3, 8.1.1 | 보안 담당·업무 담당 | | 미결 | |
| 3 | 개인정보 접속기록 대상 범위·보존 기간(법적 기준) | 11 | 개인정보보호 담당 | | 미결 | |
| 4 | 가족(배우자·자녀·부모) 계좌 정보 수집 근거·고지 | 8.1.1 | 법무·업무 담당 | | 미결 | |
| 5 | 1인 결재 허용 유지 여부, COM_011_006 발생 여부 | 8.1, 6.3 | 업무 담당 | | 미결 | |
| 6 | 종목 이력 테이블 삭제 정책 | 6.2 | 업무 담당 | | 미결 | |
| 7 | suserId/aplcntUserId 요청 바인딩이 세션 값을 실제로 덮어쓰는지(런타임 검증) | 8.1 | 개발팀 | | 미결 | |
| 8 | Regist 수정 모드에서 hidden aplcntUserId가 `value="${aplcntUserId}"`(insert일 때만 c:set)로 빈 값이 렌더링되는지 — 빈 값이면 수정 시 종목 재등록 APLCNT_USER_ID가 비어 실패할 수 있음 | 6.3 | 개발팀 | | 미결 | CpclSatAcnutRegist.jsp:L7-13 |
| 9 | 운영 권한 데이터: 결재자가 CPS_060401_03(view.do)에 접근 가능한지 | 8.1 | 운영팀 | | 미결 | |
| 10 | sanctnLogicAt 운영 값, 라이브러리 버전 | 4.3, 3.1 | 운영팀·개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpclSatAcnutController extends GenericController | SatAccountController (@RestController, /api/cpcl/sat/accounts) |
| CpclSatAcnutServiceImpl extends GenericServiceImpl | SatAccountService (@Service, @Transactional) + SanctnCallback 구현 |
| CpclSatAcnutMapper (egov @Mapper) + XML 전용 selectAcnutIdList | MyBatis @Mapper (selectable 메서드 정식 추가) |
| CpclSatAcnutVO (376줄, 검색·세션·종목 배열 혼재, Mng와 공유) | 검색조건 DTO / 등록·수정 요청 DTO / 상세 응답 DTO(마스킹) / 종목 DTO |
| 병렬 배열 6개 | items 객체 배열 |
| PL/SQL BEGIN…END 블록 | 개별 INSERT/DELETE 2문 |
| SQL 마스킹식 복제 | 서버 공통 마스킹 유틸 |
| sanctnAfterCall 리플렉션 | 결재 콜백 인터페이스 |
| `<ct:comm queryKey=…>` SQL 직접 실행 | 계좌 선택 API |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl(EgovAbstractServiceImpl) / GenericMapper
- [x] EgovMessageSource, EgovUserDetailsHelper(간접), EgovIdGnrService(간접, 결재)
- [x] EgovBizException, BaseException, EgovMap, ComDefaultBeanValidator
- [x] import javax.servlet
- [x] `${` 검색: 0건
- [x] Oracle 종속: REGEXP_REPLACE, NVL, NVL2, TO_CHAR, TO_DATE, SUBSTR, REPLACE, SYSDATE, DUAL, PL/SQL 익명 블록
- [x] 개인정보 암호화 호출: 0건 (계좌번호 평문)
- [x] 배치 0건 / 연계: 결재 모듈만, 메일 없음

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 계좌번호 보호 방식·접속기록 정책 확정(미결 2·3), DTO 분리, Mapper XML 이관(PL/SQL 분리, 채번 변경, selectable 정식화)
2. 서비스 작성: 등록/수정/삭제(종목 처리, 소유·상태 검증), 대상자 검증, 상태 서버 결정, 결재 콜백 인터페이스
3. REST Controller: 목록·상세·등록·수정·삭제·엑셀·중복검사·종목조회·계좌선택 (권한: CPS_060401 / CPS_060404 / CPS_060402 공통)
4. 개인정보 접속기록·마스킹 공통 모듈 적용
5. CpclSatBefore(No.41)·CpclSatExc(CPS_060404)·CpclSatAcnutMng(CNF_060402) 연동 테스트, AS-IS 비교
