# CpclSatBefore 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (화면-프로그램 매핑서 3장 No.41)

`CpclSatBeforeController` (`@RequestMapping("/cpcl/satbefore/*")`)는 투자상품 거래관리의 **거래 사전신고(현업)** 프로그램이다. 임직원이 신고 완료된 본인 계좌(계좌신고 No.40)를 골라 매수·매도 예정 종목·수량·단가·금액을 사전에 신고하고 결재(결재종류 CPW_00307)를 받는다. 사용 메뉴는 2개이며 진입 메뉴는 CPS_060402, CPS_060403(사전신고 결과보고)은 **화면 호출 없이 URL 권한 등록으로만 연결**되어 있다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_060402 | 현업 > 이해상충방지 > 투자상품 거래관리 > 거래 사전신고 | 현업 CPS | 진입 (메뉴 메인 RSC `CPS_060402_01` = /cpcl/satbefore/list.do) | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcl/satbefore/CpclSatBeforeList.jsp:L47, L57-58, L121 / CpclSatBeforeView.jsp:L60-64 / CpclSatBeforeRegist.jsp:L80-83, L109 |
| CPS_060403 | 현업 > 이해상충방지 > 투자상품 거래관리 > 사전신고 결과보고 | 현업 CPS | **권한 등록만 (화면 호출 없음)** — RSC `CPS_060403_07 '사전신고 결과보고 엑셀다운로드'`의 패턴이 `/cpcl/satbefore/exceldown.do` | (권한상) /cpcl/satbefore/exceldown.do. 결과보고 목록 화면의 실제 엑셀 버튼은 `/cpcl/satbeforeresult/exceldown.do`를 호출 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L1399, L2835 / blueit/cpms/WebContent/WEB-INF/jsp/cpcl/satbeforeresult/CpclSatBeforeResultList.jsp:L56 |

메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L251-254. URL 리소스 등록: 같은 파일 L1383-1391(CPS_060402_01~09), 메뉴-리소스 연결 L2819-2827. CPS_060403 리소스 L1393-1399 / L2829-2835 중 _07만 이 프로그램 URL이다. 저장소 전체에서 `/cpcl/satbefore/` URL을 호출하는 JSP·JS는 satbefore 폴더 자신뿐이다(전수 grep).

### 메뉴별 동작 분기 / 공유 형태

| 구분 | 진입 메뉴 | 분기 지점 | 동작 차이 | 출처 |
|---|---|---|---|---|
| 엑셀 리소스 오등록(의심) | CPS_060403 | RSC CPS_060403_07 = `/cpcl/satbefore/exceldown.do` (satbeforeresult가 아님) | (1) CPS_060403 권한만 가진 사용자도 사전신고 엑셀을 받을 수 있고, (2) 결과보고 화면의 실제 엑셀 URL `/cpcl/satbeforeresult/exceldown.do`는 TB_COSY_RSC에 없어 **권한 검사 없이 로그인만으로 호출**되며, (3) CPS_060403 메뉴에 버튼유형 COM_020_007이 있어 결과보고 화면의 엑셀 버튼이 IncBtn에 의해 표시된다. 등록 오타로 보이나 확인 필요 | INSERT_CPSOL_MENU.sql:L1393-1399, CpclSatBeforeResultList.jsp:L56, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cocm/layout/IncMenuMapper.xml:L5-28 |
| 목록 범위 | CPS_060402 (CPS_060403에서 exceldown 호출 시 동일) | SQL `WHERE A.APLCNT_USER_ID=#{suserId}` | 본인 신고 건만. suserId는 요청 파라미터로 덮어쓸 수 있음(8.1) | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satbefore/CpclSatBeforeMapper.xml:L46 |
| 등록 버튼 노출 | CPS_060402 | `trgetAt`(신고대상자) == 'Y'일 때만 등록 버튼 | 화면 제어만, insert.do 서버 검사 없음 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satbefore/CpclSatBeforeController.java:L31-36, CpclSatBeforeList.jsp:L57 |
| 계좌 콤보 | CPS_060402 등록·수정 | regist/modify 오버라이드에서만 `acnutList`(본인·보유·완료 계좌) 추가 | 상속 insert/update가 검증 실패로 Regist 뷰를 다시 그릴 때는 acnutList가 없어 **"계좌 없음"으로 표시**(결함) | CpclSatBeforeController.java:L38-50, GenericController.java:L313-318, L348-353, CpclSatBeforeRegist.jsp:L31-44 |

### 관련 프로그램 교차 참조 (범위 밖, 의존만)

| 항목 | 내용 | 출처 |
|---|---|---|
| 계좌신고(No.40) 의존 | 목록·상세가 TB_CPCL_SAT_ACNUT를 조인해 **계좌번호 전체(ACNUT_NO)·계좌명**과 마스킹 번호를 조회. 등록 콤보 `selectAcnutList`는 CpclSatAcnut의 `selectAcnutIdList`와 같은 조건(보유·완료)을 별도 구현 | CpclSatBeforeMapper.xml:L26-34, L133-145, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satacnut/CpclSatAcnutMapper.xml:L178-189 |
| 결과보고 의존 (CPS_060403) | CpclSatBeforeResult(/cpcl/satbeforeresult, 결재종류 CPW_00308)의 목록이 TB_CPCL_SAT_BEFORE_TRDE 중 **STTUS_CD_ID='COM_021_005'**인 건을 대상으로 결과(TB_CPCL_SAT_BEFORE_RESULT)를 MERGE 저장 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satbeforeresult/CpclSatBeforeResultMapper.xml:L42-47, L58-61, L83-89 |
| 관리부서 현황 | CpclSatBeforeMngController(/cpcl/satbeforemng, CNF_060403)가 같은 CpclSatBeforeVO를 쓰고 **같은 세션 속성명(@SessionAttributes types=CpclSatBeforeVO)** 사용 | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satbefore/CpclSatBeforeMngController.java:L23-28 |
| 신고대상자 | TB_CPCL_SAT_APLCNT(CNF_060401 /cpcl/sataplcnt 소유). selectTrgetAt SQL은 CpclSatAcnut와 동일 복제 | CpclSatBeforeMapper.xml:L123-131 |
| 결재종류 | CPW_00307 '거래 사전신고', SANCTN_ONE_AT='Y'(1인=기안자 결재 허용), CNNC_RSC_ID=CPS_060402_03(view.do), 콜백 CpclSatBeforeServiceImpl.sanctnAfterCall | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L111 |
| 다른 Java 참조 | CpclSatBefore* 서비스·Mapper를 주입하는 다른 클래스 없음(MngController는 VO만 공유) | 전수 grep |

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpclSatBeforeController (사용 메뉴 2개) / 프로그램: CpclSatBefore (Controller, Service, ServiceImpl, Mapper, VO, CpclSatBeforeMapper.xml, validator CpclSatBefore.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 3개(List, View, Regist)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpclSatBeforeController(88줄), CpclSatBeforeService(16줄), CpclSatBeforeServiceImpl(66줄), CpclSatBeforeMapper(18줄), CpclSatBeforeVO(186줄), CpclSatBeforeMapper.xml(145줄, SQL 8개 + selectKey 1), validator/cpcl/satbefore/CpclSatBefore.xml(58줄) |
| 제외 범위 | CpclSatBeforeMng*(CNF_060403), CpclSatBeforeResult*/ResultMng*(CPS_060403/CNF_060404), CpclSatAcnut*(No.40), CpclSatPlan*/Exc*/ExcMng* — 의존만 기술. 공통 베이스, 결재·첨부 공통 |
| 전환 원칙 | 업무 로직(본인 완료 계좌 선택, 사전신고 작성→결재→완료, 완료 건만 결과보고 대상)은 유지. 계좌·거래 정보 보호와 서버 측 소유·상태 검증을 전환 요구사항으로 추가 |
| 전제 조건 | DB 스키마(TB_CPCL_SAT_BEFORE_TRDE) 변경 없음 |
| 제약 사항 | 사전신고 결과보고(CPS_060403)가 이 테이블의 완료 건에 의존, 권한 데이터(CPS_060403_07)가 이 프로그램 URL을 가리킴 → 같은 일정으로 전환하고 권한 데이터 정정 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| BEFORE_TRDE (거래 사전신고) | 매매 전 신고. BEFORE_TRDE_ID 'BTI_n' |
| TRDE_TY_CD_ID (거래구분, CPW_025) | 001 매수, 002 매도, 003 기타 (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L300-302) |
| DLNT / DCNT / DLAMT | 거래수량 / 거래단가 / 거래금액 |
| DELNG_CN | 거래사유 |
| 업무상태 COM_021 | 001 작성, 002 회수, 003 진행, 004 반려, 005 완료 (blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_CODE.sql:L185-189) |
| 결재상태 COM_011 | 001~006 (INSERT_COMSOL_CODE.sql:L132-137) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpclSatBeforeController.java import |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| 엑셀 | Apache POI XSSFWorkbook (ExcelUtil) | POI 최신 + SXSSF | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164 |
| 입력 검증 | commons-validator | Bean Validation | 대체 | validator/cpcl/satbefore/CpclSatBefore.xml |
| 개인정보 암호화 | 없음 (조인한 계좌번호 평문 조회) | No.40 결정 따름 | 신규 | 8.1 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpclSatBeforeVO.class)` — 계좌번호 포함 VO를 세션 보관. CpclSatBeforeMngController와 세션 속성명 `cpclSatBeforeVO` 공유 (CpclSatBeforeController.java:L24, CpclSatBeforeMngController.java:L24) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcl.satbefore (대상: CpclSatBefore*) | 거래 사전신고 | 5 | 같은 패키지에 CpclSatBeforeMng* 5개(범위 밖) |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | 3 | 상속 |
| com.tyli.cpms.cosy.sanctn | 결재 | SanctnService | 결재 저장·콜백 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 374줄 | Controller 88, Service 16, ServiceImpl 66, Mapper 18, VO 186 |
| Controller 수 / URL 수 | 1 / 오버라이드 4개(list, regist, modify, exceldown) + 상속 URL, 추가 매핑 없음 | 화면 실사용 URL 9개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 8 (select 4, insert 1, update 2, delete 1) + selectKey 1 | MyBatis |
| JSP 수 | 3 | CpclSatBeforeList/View/Regist |
| 배치 Job 수 / 외부 라이브러리 | 0 / 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpclSatBeforeServiceImpl.java:L55-59 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpclSatBeforeMapper.java:L11 |
| 3 | com.github.miemiedev:mybatis-paginator | 미확인 | PageBounds(상속 list) | PageHelper/OFFSET | 최신 | 대체 | GenericController.java:L154 |
| 4 | Apache POI | 미확인 | 엑셀 | POI 최신(SXSSF) | 최신 | 변경 | ExcelUtil.java:L164 |
| 5 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | CpclSatBefore.xml |
| 6 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 비공개 jar import 없음 (검색 결과 없음) | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 — 종목명·거래사유 | React 출력 이스케이프 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice `*` rollback-for=Exception | insert/update/delete/sanctnAfterCall | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26-38 |
| context-validator.xml | beanValidator | validator/cpcl/satbefore/CpclSatBefore.xml | Bean Validation | 대체 | 공통 기준선 |
| context-security.xml | sqlRolesAndUrl | TB_COSY_RSC 기반 URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L101-133 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.cl.sat.beforeTrde.excelFileNm / excelListNm | 사전신고 거래 현황 / 사전신고 거래 목록 | 엑셀 파일명·제목 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1939-1940 |
| message-common.properties | cpw.cl.sat.trdeTy, acnutNo, acnutSj, itemNm, trdeDe, dlnt, dcnt, dlamt, delngCn | (엑셀 헤더) | 엑셀 컬럼명 | messages.properties | CpclSatBeforeController.java:L58-70, message-common.properties:L1874-1879 |
| globals 등 | sanctnLogicAt | 확인 필요 | 결재 진행/완료 시 저장·삭제 차단 여부 | application.yml | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L116-117 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpclSatBeforeVO, CpclSatBeforeService> | 상속 | CpclSatBeforeController.java:L25-29 | 상속 URL + list/regist/modify/exceldown 오버라이드. insert/update/delete는 상속 그대로 | 상속 제거, 실사용 기능만 REST로 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpclSatBeforeServiceImpl.java:L17, GenericServiceImpl.java:L27 | insert/update/delete 상속(첨부·결재 처리 포함), sanctnAfterCall 오버라이드 | 상속 제거, 파일·결재 서비스 조합 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | CpclSatBeforeMapper.java:L11-12 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMessageSource | 주입(부모) | CpclSatBeforeController.java:L59-73 | 엑셀 헤더 | MessageSource | 하 |
| BaseException / EgovBizException | throws/래핑 | CpclSatBeforeServiceImpl.java:L55-59 | 결재 콜백 예외 래핑 | 업무 예외 | 하 |
| EgovMap | 파라미터/resultType | CpclSatBeforeServiceImpl.java:L30, CpclSatBeforeMapper.xml:L44, L133 | 결재 콜백 파라미터, 목록·계좌 | DTO | 하 |
| ComDefaultBeanValidator | 부모 호출 | GenericController.java:L313, L348, L997-1012 | insert/update 검증 | Bean Validation | 하 |
| EgovUserDetailsHelper (간접) | 정적 | CommonVO.suserId/suserBgnde (blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126, L129) | 신청자·범위 | 서버 주입 | 중 |
| EgovIdGnrService (간접) | 결재 ID | SanctnServiceImpl | 결재 ID | 공통 결재 모듈 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn | Y | 등록화면 결재선 include(psanctnKndId=CPW_00307, psanctnSjNm=itemNm), 상세화면 결재이력, 결재 시 sanctnAfterCall | 10장 | CpclSatBeforeRegist.jsp:L13-16, CpclSatBeforeView.jsp:L9-10 |
| 첨부파일 | com.tyli.cpms.cocm.file | Y | 등록 fileUpload, 상세 fileList | 공통 파일 API + 권한 연동 | CpclSatBeforeRegist.jsp:L72, CpclSatBeforeView.jsp:L52 |
| 공통코드 콤보 | `<ct:comm>` | Y | 거래구분(CPW_025) | 코드 API | CpclSatBeforeRegist.jsp:L50 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Boot ③ 혼합 | 미결 (공통 결정) | 발주 기관 기준 |
| 계좌 선택 SQL | 이 프로그램 selectAcnutList 유지 / No.40 계좌 선택 API 재사용 | 미결 | 같은 조건이 두 Mapper에 복제 (공유 현황) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle (버전 확인 필요) | prod/dev JNDI, local DBCP | 공통 기준선 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcl/satbefore/CpclSatBeforeMapper.xml | MyBatis | CpclSatBeforeMapper | 8 (+selectKey 1) | REGEXP_REPLACE, SUBSTR, TO_CHAR/TO_DATE, NVL, REPLACE, SYSDATE, `\|\|`, MAX+1 채번 | namespace 유지, EgovMap→DTO, 채번 변경, 마스킹 서버 공통화 | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcl/satbefore/CpclSatBeforeMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| (sql) satBeforeColumns | 공통 SELECT | TB_CPCL_SAT_BEFORE_TRDE A, TB_CPCL_SAT_ACNUT B, TB_COSY_CODE CA/CB, TB_COSY_PSN_USER_HIST U | list, view | REGEXP_REPLACE 마스킹 | 없음 | 계좌 조인 `B.APLCNT_USER_ID=A.APLCNT_USER_ID AND B.ACNUT_ID=A.ACNUT_ID`. **B.ACNUT_NO(평문 전체)와 MASK_ACNUT_NO 함께 조회**(마스킹식은 No.40과 동일 복제) | CpclSatBeforeMapper.xml:L4-42 |
| list | select (EgovMap) | 위 | list/search.do, exceldown.do (CPS_060402, CPS_060403 권한), 상속 ajaxList/listAll | LIKE `\|\|` | 없음 | `WHERE A.APLCNT_USER_ID=#{suserId}`. 조건 srchTrdeTyCdId, srchBgnde/srchEndde(TRDE_DE), srchTy(nm 종목명, cn 거래사유, **no 계좌번호 LIKE**, sj 계좌명). `ORDER BY A.UPD_DT DESC` | CpclSatBeforeMapper.xml:L44-65 |
| view | select (CpclSatBeforeVO) | 위 | view/modify.do, 상속 ajaxView.do, 결재 연결(CPS_060402_03) | - | 없음 | `WHERE A.BEFORE_TRDE_ID=#{beforeTrdeId}`만 — **신청자 조건 없음(IDOR)** | CpclSatBeforeMapper.xml:L67-70 |
| insert (selectKey) | selectKey BEFORE | TB_CPCL_SAT_BEFORE_TRDE | insert.do | `'BTI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(BEFORE_TRDE_ID,5))),0)+1)` (별칭이 ACNUT_ID로 잘못 붙어 있으나 keyProperty로 매핑되어 동작) | 없음 | MAX+1 → 동시 등록 시 PK 중복 위험 | CpclSatBeforeMapper.xml:L73-75 |
| insert | insert | TB_CPCL_SAT_BEFORE_TRDE | insert.do | REPLACE, SYSDATE | 없음 | APLCNT_USER_ID/RGS/UPD=#{suserId}, **ACNUT_ID=#{acnutId}(요청값, 본인 완료 계좌인지 검증 없음)**, **STTUS_CD_ID=#{sttusCdId}(클라이언트 hidden 값)** | CpclSatBeforeMapper.xml:L72-89 (L83, L86) |
| update | update | TB_CPCL_SAT_BEFORE_TRDE | update.do | REPLACE, SYSDATE | 없음 | **STTUS_CD_ID=#{sttusCdId}(요청값)**, ACNUT_ID 요청값, `WHERE BEFORE_TRDE_ID=#{beforeTrdeId} AND APLCNT_USER_ID=#{suserId}` (suserId 위조 시 타인 건 수정). 상태 검사 없음 | CpclSatBeforeMapper.xml:L91-109 (L104, L107-108) |
| delete | delete | TB_CPCL_SAT_BEFORE_TRDE | delete.do | - | 없음 | `WHERE BEFORE_TRDE_ID=#{beforeTrdeId}`만 — **신청자·상태 조건 없음 → ID만 알면 누구의 사전신고든(결재 완료·결과보고 완료 건 포함) 삭제**. 연결된 TB_CPCL_SAT_BEFORE_RESULT가 고아로 남음 | CpclSatBeforeMapper.xml:L111-114 |
| updateSttus | update | TB_CPCL_SAT_BEFORE_TRDE | sanctnAfterCall, 상속 updateSttus.do/ajaxUpdateSttus.do(화면 호출 없음) | - | 없음 | `WHERE BEFORE_TRDE_ID=#{beforeTrdeId} AND SANCTN_ID=#{sanctnId}` | CpclSatBeforeMapper.xml:L116-121 |
| selectTrgetAt | select (String) | TB_CPCL_SAT_APLCNT | list.do 오버라이드 | CASE WHEN COUNT | 없음 | 등록 버튼 표시용, No.40과 동일 SQL | CpclSatBeforeMapper.xml:L123-131 |
| selectAcnutList | select (EgovMap) | TB_CPCL_SAT_ACNUT | regist/modify 오버라이드 | REGEXP_REPLACE | 없음 | `APLCNT_USER_ID=#{suserId} AND ACNUT_AT='Y' AND STTUS_CD_ID='COM_021_005'` — **콤보에 계좌번호 전체 표시** | CpclSatBeforeMapper.xml:L133-145, CpclSatBeforeRegist.jsp:L35-37 |

- **GenericMapper에 선언됐지만 XML에 없는 id**: `duplchk`, `save` (GenericMapper.java:L17-19). 상속 save.do/ajaxSave.do/ajaxDuplChk.do는 실패.
- **SQL Injection 위험 (`${}`)**: 이 Mapper XML에 `${}` 사용 없음 (전수 검색 0건).
- **정렬 파라미터 (확인 필요)**: 헤더 orderNm(TRDE_TY_CD_ID, `ACNUT_NO,ACNUT_SJ`, ITEM_NM, TRDE_DE, DLNT, DCNT, DLAMT, DELNG_CN, UPD_DT, STTUS_CD_ID) → PageBounds 정렬 (CpclSatBeforeList.jsp:L83-92, CommonVO.java:L225-240). 플러그인 이스케이프 확인 불가.
- DLAMT/DCNT는 validator상 maxByte 문자열, DLNT만 integer → 금액·단가 숫자 검증 없음.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut *Impl.* | CpclSatBeforeServiceImpl 전 메서드 | @Transactional, 조회 readOnly | context-transaction.xml:L26-38 |
| insert 경계 (상속) | 첨부 comFile("S") → 결재ID 채번 → mapper.insert → 결재 저장 comSanctn("S") | 하나의 트랜잭션 | 동일 순서 | GenericServiceImpl.java:L110-120 |
| update 경계 (상속) | 첨부 → 결재ID → mapper.update → comSanctn | 동일. update 0건이어도 결재 저장 진행 | 0건이면 예외 | GenericServiceImpl.java:L123-133 |
| delete 경계 (상속) | 첨부 "D" → 결재 "D" → mapper.delete | 동일 | 소유·상태 검증 후 실행 | GenericServiceImpl.java:L142-146 |
| 결재 사후 처리 | sanctnAfterCall: COM_011_001~005 → COM_021_001~005 후 updateSttus. **COM_011_006(승인반려) 매핑 없음 → 상태 빈 값** (※ 정정 2026-12-03: AS-IS 결재 엔진은 승인반려(COM_011_006) 시 업무 콜백을 호출하지 않으므로 현재는 발생하지 않음 — blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L470-L484. TO-BE에서 모든 결재 상태를 콜백·이벤트로 전달하면 위험해지므로 매핑 규칙은 여전히 정해야 함. Sanctn_pgm_request.md 10.2 참조)(발생 여부 확인 필요) | 결재 서비스 트랜잭션 안 | 결재 콜백 인터페이스, 매핑 누락 시 예외 | CpclSatBeforeServiceImpl.java:L29-60 |
| 메일 | 없음 (결재 콜백 후 커밋 전 메일 발송 패턴 해당 없음) | - | - | grep 결과 Trsm/Thread 0건 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 사전신고 ID (BEFORE_TRDE_ID) | selectKey `'BTI_'\|\|MAX(숫자부)+1` | TB_CPCL_SAT_BEFORE_TRDE | DB 시퀀스 또는 채번 테이블+락, 'BTI_n' 형식 유지 (CpclSatBeforeMapper.xml:L73-75) |
| 결재 ID (SANCTN_ID) | SanctnService.getSanctnId | 확인 필요 | 공통 결재 모듈 |
| 첨부 묶음 ID (UNITY_ID) | FileService.comFile | 확인 필요 | 공통 파일 모듈 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpcl/satbefore/*")` (CpclSatBeforeController.java:L23). 2인자 생성자 → 뷰 `tilessub/cpcl/satbefore/CpclSatBefore{List|View|Regist}` (GenericController.java:L69-75, L836-854).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| **오버라이드** list (trgetAt) | /cpcl/satbefore/list.do | GET/POST | String(뷰) | CpclSatBeforeList | 메뉴 진입, Regist 목록 (CPS_060402) | GET /api/cpcl/sat/before-trades?page&size&srch… (본인) + 대상자 여부 API(No.40 공통) | 변경 | CpclSatBeforeController.java:L31-36, CpclSatBeforeRegist.jsp:L80 |
| 상속 search | /cpcl/satbefore/search.do | GET/POST | String(뷰) | 동일 (list 오버라이드 경유) | List L47, View L60 | 위와 동일 | 변경 | CpclSatBeforeList.jsp:L47 |
| 상속 view | /cpcl/satbefore/view.do | GET/POST | String(뷰) | CpclSatBeforeView (계좌번호 전체, 결재이력, 첨부) | List 행 클릭, 저장 후 리다이렉트, 결재 연결 | GET /api/cpcl/sat/before-trades/{id} (소유자·결재선만) | 변경 | GenericController.java:L203-218, CpclSatBeforeList.jsp:L121 |
| **오버라이드** regist (acnutList) | /cpcl/satbefore/regist.do | GET/POST | String(뷰) | CpclSatBeforeRegist | List L57(trgetAt=Y), View L61 | 제거 (React) + 계좌 선택 API | 제거 | CpclSatBeforeController.java:L38-43 |
| **오버라이드** modify (acnutList) | /cpcl/satbefore/modify.do | GET/POST | String(뷰) | CpclSatBeforeRegist | View L63 (calBtn) | 상세 API 재사용 | 제거 | CpclSatBeforeController.java:L45-50 |
| 상속 insert | /cpcl/satbefore/insert.do | POST | ModelAndView(Redirect) | 검증 실패 → Regist 뷰(acnutList 없음) / 그 외 → redirect view.do | Regist (임시저장 COM_021_001, 결재상신 COM_021_003) | POST /api/cpcl/sat/before-trades (action=TEMP\|SUBMIT) | 변경 | GenericController.java:L308-332, CpclSatBeforeRegist.jsp:L81-82, L93-109 |
| 상속 update | /cpcl/satbefore/update.do | POST | ModelAndView(Redirect) | 동일 | Regist | PUT /api/cpcl/sat/before-trades/{id} | 변경 | GenericController.java:L343-367 |
| 상속 delete | /cpcl/satbefore/delete.do | POST | ModelAndView(Redirect) | redirect list.do | View L64 (calBtn), Regist L83 | DELETE /api/cpcl/sat/before-trades/{id} | 변경 | GenericController.java:L407-424 |
| **오버라이드** exceldown | /cpcl/satbefore/exceldown.do | POST | void | xlsx 11컬럼(계좌번호는 maskAcnutNo) | List L58 (CPS_060402). CPS_060403은 권한만 등록 | GET /api/cpcl/sat/before-trades/excel (CPS_060402 권한) | 변경 | CpclSatBeforeController.java:L52-80 |

- Regist JSP의 삭제 버튼 표시 조건이 `${!empty cpclSatBeforeVO.acnutId}`(사전신고 ID가 아니라 계좌 ID) → 신규 등록 중 검증 실패로 되돌아온 화면에도 삭제 버튼이 보임(CpclSatBeforeRegist.jsp:L83). 화면 결함.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxList.do, ajaxListAll.do | 목록 | 동작함. ajaxList는 ACNUT_NO 평문 JSON 반환 | 제거 |
| ajaxView.do | JSON 상세 | 동작함. **beforeTrdeId만으로 타인 거래·계좌번호 JSON 반환**, 리소스 미등록 | 제거. 즉시 차단 권장 |
| save.do, ajaxSave.do, ajaxDuplChk.do | save/중복 | XML id 없음 → 실패 | 제거 |
| updateSttus.do, ajaxUpdateSttus.do | 상태 변경 | XML `updateSttus` 있음 → beforeTrdeId+sanctnId+sttusCdId로 **결재 없이 완료 처리 → 결과보고 대상 편입**. 리소스 미등록 | 제거. 즉시 차단 권장 |
| ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON 저장/삭제 | 동작함, 리소스 미등록 → **메뉴 권한 없이 등록·수정·삭제** | 제거 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿 없음 | 제거 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcl/satbefore/{동작}.do | /api/cpcl/sat/before-trades REST |
| 요청 파라미터 | @ModelAttribute VO + 세션 | JSON DTO. 신청자 ID·상태·결재ID는 받지 않음, acnutId는 본인 완료 계좌인지 서버 검증 |
| 응답 형식 | Tiles JSP / Redirect+Flash / jsonView | { code, message, data }, 계좌번호 기본 마스킹 |
| 오류 응답 | 예외 삼킴 | ProblemDetail |
| 페이징 | PageBounds(20) | page, size, totalCount |
| 날짜·숫자 | TRDE_DE 'YYYYMMDD', 금액·단가 문자열 | 'YYYY-MM-DD', 금액·단가·수량 숫자형 DTO |
| 상태 전이 | 클라이언트 hidden sttusCdId | 서버가 action으로 결정 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그인 체크, selectedMenuId, 시스템 로그(list/search→001, view→002, insert→003, update→004, delete→005, exceldown→008) | *.do | 감사 로그 + 개인정보 접속기록 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L42-77, L120-165 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | suserId, suserBgnde, aplcntUserId, acnutId, sttusCdId, sanctnId 모두 바인딩 | 이 Controller | DTO로 제한 | CpclSatBeforeController.java:L82-87 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | error.jsp | @RestControllerAdvice |
| 상속 insert/update try/catch 삼킴 | FlashAttribute 실패 메시지 (GenericController.java:L320-331) | 예외 전파 |
| sanctnAfterCall 예외 래핑 | → BaseException (CpclSatBeforeServiceImpl.java:L55-59) | 업무 예외 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | Regist `/file/fileUpload.do`, insert/update 시 comFile("S") | 공통 설정 (확인 필요) | 공통 업로드 API |
| 첨부 조회 | View `/file/fileList.do` | - | 권한 연동 다운로드 |
| 엑셀 다운로드 | 오버라이드 exceldown → ExcelUtil, 11컬럼(trdeTyCdNm, **maskAcnutNo**, acnutSj, itemNm, trdeDe, dlnt, dcnt, dlamt, delngCn, updDt, sttusCdNm) | 건수 제한 없음, 범위 = suserId | SXSSF, 같은 컬럼, 마스킹 공통화 (CpclSatBeforeController.java:L52-80) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정, 변경 API CSRF 보호 |
| 세션 상태 | @SessionAttributes 제거 (계좌번호 세션 보관 금지), 수정·삭제 시 DB 재조회 |
| 응답 캐시 | 계좌·거래 응답 Cache-Control: no-store |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 | egov-security 세션 | 공통 결정 | context-security.xml |
| URL 권한 등록 | TB_COSY_RSC 9개(CPS_060402_01~09, SECU_AT=Y) → 메뉴 CPS_060402. 추가로 CPS_060403_07이 `/cpcl/satbefore/exceldown.do`를 CPS_060403에 연결. 상속 ajax*·updateSttus.do는 미등록 → 로그인만으로 호출 | /api/cpcl/sat/before-trades/** 권한 신규 등록, CPS_060403 엑셀 리소스는 satbeforeresult로 정정 | INSERT_CPSOL_MENU.sql:L1383-1391, L1399, L2819-2827, L2835 |
| **공유로 생긴 권한 오류** | CPS_060403 권한자가 사전신고 엑셀 접근 가능(데이터는 본인 범위), 결과보고 실제 엑셀 URL은 미등록이라 무권한 호출 가능 | 메뉴별 URL 정확히 매핑 | 공유 현황 |
| 결재자 접근 | 결재 연결 리소스 CPS_060402_03(view.do, SECU_AT=Y) — 결재자가 CPS_060402 권한이 없으면 상세 거부 가능(확인 필요) | 결재선 기준 조회 권한 | INSERT_CPSOL_BASIS.sql:L111 |
| **범위 위조 — suserId** | DISALLOWED_FIELDS 빈 배열 → 요청 `suserId`로 (1) list/search/exceldown/ajaxList에서 **타인의 사전신고 목록(종목·수량·금액·계좌번호 전체) 조회·다운로드**, (2) insert로 타인 명의 사전신고 등록, (3) update로 타인 건 수정, (4) regist/modify의 계좌 콤보(selectAcnutList)에 **타인의 완료 계좌번호 목록 표시** (확인 필요: 바인딩 순서 런타임 검증) | 인증 정보에서만 | CpclSatBeforeController.java:L82-87, CpclSatBeforeMapper.xml:L46, L83, L108, L142 |
| **데이터 권한(IDOR)** | view/modify/ajaxView는 beforeTrdeId만으로 조회(BTI_n 순번) → 타인 거래 계획·계좌번호 열람. **delete는 ID만으로 삭제**(소유·상태 무관). 수정·삭제 버튼은 calBtn(상태 003/005 또는 등록자≠본인이면 숨김)으로 화면 제어만 | 조회: 소유자·결재선·관리부서. 수정·삭제: 소유자 + 상태 001/002/004 | CpclSatBeforeMapper.xml:L69, L113, blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satbefore/CpclSatBeforeVO.java:L36-43, CpclSatBeforeView.jsp:L62-64 |
| **상태 위조(요청 그대로 저장)** | insert/update가 hidden `sttusCdId` 저장 → COM_021_005로 저장하면 **결재 없이 사전신고 완료 → 결과보고(CPS_060403) 대상에 바로 편입**. updateSttus.do로도 가능 | 서버가 상태 결정, updateSttus 비노출 | CpclSatBeforeMapper.xml:L86, L104, L116-121, CpclSatBeforeRegist.jsp:L10, L99, CpclSatBeforeResultMapper.xml:L58-61 |
| **계좌 참조 위조** | acnutId를 콤보가 아닌 임의 값으로 보내도 저장 → 본인 미승인 계좌·타인 계좌 ID 참조 가능(조인이 APLCNT_USER_ID를 함께 보므로 타인 계좌는 화면에 빈 값으로 보임) | acnutId가 본인·보유·완료 계좌인지 서버 검증 | CpclSatBeforeMapper.xml:L32-34, L83, L93 |
| 1인 결재 | CPW_00307 SANCTN_ONE_AT='Y' → 기안자 단독 결재로 완료 가능 | 사전신고 승인 주체 업무 확인 | INSERT_CPSOL_BASIS.sql:L111, blueit/cpms/WebContent/WEB-INF/jsp/cosy/sanctn/IncSanctnLine.jsp:L328-332 |
| 신고대상자 검증 | 등록 버튼 표시(화면)만, 서버 검사 없음 | 서버 거부 | CpclSatBeforeList.jsp:L57 |

#### 8.1.1 개인정보·금융정보 항목

| 항목 | 컬럼/필드 | 성격 | 저장 형태 | 노출 위치 (AS-IS) | TO-BE 요구 | 출처 |
|---|---|---|---|---|---|---|
| 계좌번호 | TB_CPCL_SAT_ACNUT.ACNUT_NO (조인) / acnutNo | 금융정보(가족 명의 포함 가능) | 평문(No.40 테이블) | 목록 화면 **전체 번호**(CpclSatBeforeList.jsp:L99), 상세(CpclSatBeforeView.jsp:L24), 등록 콤보(CpclSatBeforeRegist.jsp:L36), ajaxList/ajaxView JSON, 세션 VO. 엑셀만 부분 마스킹 | 기본 마스킹, 저장 암호화는 No.40 결정 따름 | CpclSatBeforeMapper.xml:L27-30, L137-140 |
| 거래 계획 | ITEM_NM, TRDE_TY_CD_ID, TRDE_DE, DLNT, DCNT, DLAMT, DELNG_CN | 금융정보(매매 예정 — 내부통제상 민감) | 평문 | 목록·상세·엑셀 | 소유자·결재선·관리부서만 | CpclSatBeforeMapper.xml:L10-17 |
| 신청자 식별정보 | APLCNT_USER_ID, USER_NM, DEPT_NM | 개인정보 | 평문 | 상세 | 접근 통제 | CpclSatBeforeMapper.xml:L6-8 |
| 첨부파일 | UNITY_ID | 거래 증빙 가능(확인 필요) | 파일 | 상세 | 다운로드 권한 연동 | CpclSatBeforeView.jsp:L52 |

#### 8.1.2 접근 통제 요구 (TO-BE)

| 기능 | 허용 주체 | 서버 검증 |
|---|---|---|
| 목록·엑셀 | 본인 | APLCNT_USER_ID = 인증 사용자 고정 |
| 상세 | 본인, 결재선, 관리부서(CNF_060403 권한, 별도 API) | 소유·결재선 조회 |
| 등록 | 신고대상자 | selectTrgetAt 서버 검사, acnutId 소유·완료 검증 |
| 수정·삭제 | 본인, 상태 001/002/004, 결과보고 미작성 | 소유·상태·결과보고 존재 검사 |
| 상태 변경 | 결재 모듈 콜백만 | 외부 API 없음 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 경로 확인 필요 (6.2)
- [ ] 데이터 권한(IDOR): view/modify/ajaxView, 특히 delete는 ID만으로 삭제 (8.1)
- [ ] 범위 위조: suserId(목록·엑셀·계좌 콤보·등록·수정) (8.1)
- [ ] 상태 위조: sttusCdId 요청 저장, updateSttus.do 노출 (8.1)
- [ ] 계좌 참조 위조: acnutId 미검증 (8.1)
- [ ] 미등록 URL: ajax*·updateSttus (7.1 B), CPS_060403 엑셀 리소스 오등록 (공유 현황)
- [ ] 계좌번호 평문 노출: 목록·상세·콤보 (8.1.1)
- [ ] XSS: HTMLTagFilter, `<c:out>`
- [ ] CSRF: 상태 변경 URL GET/POST 모두 허용

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpcl/satbefore에 @Scheduled, Quartz, JobLauncher 없음 (검색 0건) | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpcl/satbefore/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재 연동 (사내 결재 모듈) | com.tyli.cpms.cosy.sanctn | 양방향(내부) | 공통 서비스 + 리플렉션 콜백 | 저장 시 GenericServiceImpl 상속 그대로: `getSanctnId` → mapper.insert/update → `comSanctn("S")`(연결 파라미터 `beforeTrdeId=…`(getCnncParam), 상신 여부 getSanctnSttusCdId: 003이면 true). 결재 처리 시 결재종류 `CPW_00307`(STTUS_CLASS_NM=CpclSatBeforeServiceImpl, sanctnAfterCall)을 `context.getBean("cpclSatBeforeServiceImpl")` + `getDeclaredMethod`로 호출. COM_011_001~005 → COM_021_001~005, 006 매핑 없음 | 이벤트 | 결재 콜백 인터페이스 + 결재종류별 Bean 등록, 리플렉션 제거 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L670-712, CpclSatBeforeVO.java:L44-52, CpclSatBeforeServiceImpl.java:L29-60, INSERT_CPSOL_BASIS.sql:L111 |
| 메일·알림 | - | - | - | 해당 없음 — CpclBcs의 "결재 콜백 후 커밋 전 메일" 패턴 없음 | - | - | grep 결과 |
| 증권사 연계 | - | - | - | 해당 없음 (거래 정보는 사용자 입력) | - | - | HttpURLConnection/RestTemplate 0건 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg (상속) | SLF4J, 로그에 계좌번호·거래내역 출력 금지 |
| 접속·감사 로그 | SysLog에 처리코드·URL·IP·사용자만, `sysLogCn=""` → 어떤 사전신고(beforeTrdeId)·누구의 정보인지 미기록 (CustomInterceptor.java:L146, L162) | 대상 ID 기록 |
| **개인정보 접속기록** | 전용 모듈 없음 | **신설 권장**: 계좌번호·거래 계획 조회·다운로드·수정·삭제 시 접속자, 일시, IP, 정보주체(aplcntUserId), 수행업무, 대상 beforeTrdeId 기록. 엑셀 다운로드 사유 입력 여부 결정. 보존 기간은 개인정보 보호 기준 확인 필요 |
| 삭제 감사 | 물리 삭제, 이력 없음 | 삭제 이력(누가·언제·무엇) 기록 또는 논리 삭제 검토 |
| 대량 조회 감시 | 없음 | 순번 ID 연속 조회 탐지 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 공통 문서 따름 | 권한 데이터(CPS_060403_07) 정정 스크립트 배포 필요 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 보안 | 계좌번호는 응답·엑셀·로그에서 기본 마스킹 | 평문 노출 0건 | 응답 점검 |
| NF-002 | 보안 | 계좌·거래 조회·다운로드 시 접속기록 100% | 누락 0건 | 로그 대조 |
| NF-003 | 정합성 | 동시 등록 시 BEFORE_TRDE_ID 중복 없음 | 0건 | 동시성 테스트 |
| NF-004 | 정합성 | 결과보고가 있는 사전신고 삭제로 인한 고아 데이터 없음 | 0건 | 시나리오 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 등록·수정·삭제(소유·상태·계좌 검증), 결재 콜백 상태 매핑(001~006) | 분기 100% |
| API 비교 테스트 | 목록·상세·엑셀(CPS_060402) | 데이터 일치(마스킹 변경분 승인) |
| SQL 결과 비교 | 8개 SQL | 100% 일치 |
| 통합 테스트 | 계좌신고(No.40) 완료→사전신고 등록·결재 완료→결과보고(CPS_060403, CpclSatBeforeResult) 대상 확인→관리부서 현황(CNF_060403) | 시나리오 통과 |
| 보안 점검 | 타인 ID 조회·삭제, suserId 위조, sttusCdId=COM_021_005, updateSttus, 타인 acnutId 참조 → 모두 거부. CPS_060403 권한으로 사전신고 엑셀 접근 불가 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 실사용 기능(목록·상세·등록·수정·삭제·엑셀)만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl 상속을 제거하고 첨부·결재 서비스를 조합으로 호출한다 | 5.1, 6.3 | TC-EGV-002 | |
| REQ-EGV-003 | commons-validator 규칙(itemNm 필수·500byte, trdeTyCdId 필수, acnutId 필수, dlamt 필수·100byte, trdeDe 필수·yyyy-MM-dd, dcnt 필수·100byte, dlnt 필수·integer, delngCn 4000byte)을 Bean Validation으로 옮기고 금액·단가를 숫자형으로 검증한다 | validator/cpcl/satbefore/CpclSatBefore.xml:L9-54 | TC-EGV-003 | |
| REQ-EGV-004 | EgovMap·egov @Mapper·egov 예외·EgovMessageSource를 표준으로 바꾼다 | 5.1 | TC-EGV-004 | |
| REQ-DAT-001 | SQL 8개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | BEFORE_TRDE_ID 채번을 동시성이 보장되는 방식으로 바꾸고 'BTI_n' 형식을 유지한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 결과보고(TB_CPCL_SAT_BEFORE_RESULT)가 있는 사전신고의 삭제 규칙(차단/연쇄)을 정한다 | 6.2 delete | TC-DAT-003 | |
| REQ-DAT-004 | 계좌 선택 조건(보유·완료)을 No.40 계좌 선택 API와 통합할지 결정한다 | 5.3, 공유 현황 | TC-DAT-004 | |
| REQ-WEB-001 | 사전신고 목록 API는 거래구분·거래일 기간·검색유형(nm/cn/no/sj)과 페이징을 지원하고 범위는 인증 사용자 본인으로 고정한다 | 7.1, 6.2 list | TC-WEB-001 | |
| REQ-WEB-002 | 등록·수정 API는 본인 완료 계좌만 선택 가능하게 검증하고, 임시저장/결재상신 action에 따라 서버가 상태를 정한다 | 8.1 | TC-WEB-002 | |
| REQ-WEB-003 | 검증 실패 응답에도 계좌 선택 목록이 유지되도록(React에서는 별도 API) 한다 (AS-IS 결함 수정) | 공유 현황 계좌 콤보 | TC-WEB-003 | |
| REQ-WEB-004 | 엑셀 API는 AS-IS 11개 컬럼·헤더·파일명을 유지하고 계좌번호는 마스킹, 스트리밍으로 생성한다 | 7.5 | TC-WEB-004 | |
| REQ-WEB-005 | 미사용 상속 URL(listAll, ajaxList, ajaxView, save, updateSttus, ajaxInsert/Update/Delete/UpdateSttus, ajaxDuplChk, exceldownJxls/Jsp)은 만들지 않는다 | 7.1 (B) | TC-WEB-005 | |
| REQ-SEC-001 | 사전신고 API 권한은 CPS_060402로 부여하고, CPS_060403의 엑셀 리소스(CPS_060403_07)를 /cpcl/satbeforeresult 엑셀로 정정한다 (메뉴별 권한 분리) | 8.1, 공유 현황 | TC-SEC-001 | |
| REQ-SEC-002 | 상세는 소유자·결재선·관리부서만, 수정·삭제는 소유자이고 상태 001/002/004이며 결과보고가 없을 때만 허용한다 (서버 검증) | 8.1.2 | TC-SEC-002 | |
| REQ-SEC-003 | 신청자 ID·등록자·상태·결재ID는 요청 값이 아닌 인증 정보·DB 값으로만 정한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 신고대상자가 아닌 사용자의 등록을 서버에서 거부한다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 계좌번호는 응답·엑셀·로그에서 공통 마스킹 규칙을 적용하고 세션에 저장하지 않는다 | 8.1.1, 7.6 | TC-SEC-005 | |
| REQ-SEC-006 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2 | TC-SEC-006 | |
| REQ-INT-001 | 결재 콜백을 결재 모듈 콜백 인터페이스로 바꾸고 COM_011→COM_021 매핑을 유지하며 006 처리 규칙을 정한다 | 10, 6.3 | TC-INT-001 | |
| REQ-INT-002 | 1인(기안자) 결재 허용(SANCTN_ONE_AT='Y') 유지 여부를 업무 확인 후 반영한다 | 8.1 | TC-INT-002 | |
| REQ-LOG-001 | 계좌·거래 정보 조회·다운로드·수정·삭제 시 개인정보 접속기록과 삭제 이력을 남긴다 | 11 | TC-LOG-001 | |
| REQ-LOG-002 | 시스템 접속 로그를 같은 처리코드·메뉴ID로 남긴다 | 7.3 | TC-LOG-002 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 권한 데이터**: CPS_060403_07이 이 프로그램 exceldown을 가리킴. 이 URL을 TO-BE에서 바꾸거나 권한을 CPS_060402로만 한정하면 CPS_060403 권한 구성(버튼 표시 포함)이 달라지고, 반대로 그대로 두면 결과보고 엑셀이 무권한으로 남음 | 중 | 상 | REQ-SEC-001 (권한 데이터 정정과 함께 전환) | |
| RSK-002 | **공유로 인한 변경 영향 — 상태 코드**: 결과보고(CPS_060403)가 STTUS_CD_ID='COM_021_005'인 사전신고만 대상으로 함. 이 프로그램의 상태 매핑·결재 콜백을 바꾸면 결과보고 대상이 사라지거나 늘어남 | 상 | 하 | 상태 전이 규칙 공통 문서화 | |
| RSK-003 | **공유로 인한 변경 영향 — 삭제**: 이 프로그램의 delete가 결과보고 존재 여부를 보지 않음. 결과보고 화면은 LEFT JOIN으로 결과를 읽으므로 사전신고 삭제 시 결과가 고아가 됨 | 중 | 중 | REQ-DAT-003 | |
| RSK-004 | **공유로 인한 변경 영향 — VO·세션**: CpclSatBeforeVO를 CpclSatBeforeMngController와 공유, 세션 속성명 동일 | 중 | 중 | DTO 분리, 세션 제거 | |
| RSK-005 | **공유로 인한 변경 영향 — 계좌 테이블**: No.40의 계좌 상태·보유여부·마스킹 규칙 변경이 이 프로그램 콤보·목록 표시에 전파 | 중 | 중 | REQ-DAT-004, 공통 마스킹 | |
| RSK-006 | IDOR·범위 위조로 임직원 매매 계획·계좌번호 유출, ID만으로 타인 사전신고 삭제 | 상 | 중 | REQ-SEC-002, 003 | |
| RSK-007 | 상태 위조·updateSttus·1인 결재로 승인 없이 사전신고 완료 → 매매 사전통제 무력화 | 상 | 중 | REQ-SEC-003, REQ-INT-002 | |
| RSK-008 | 결재 콜백 리플렉션 런타임 실패, 006 매핑 누락 (※ 정정 2026-12-03: AS-IS 결재 엔진은 승인반려(COM_011_006) 시 업무 콜백을 호출하지 않으므로 현재는 발생하지 않음 — blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L470-L484. TO-BE에서 모든 결재 상태를 콜백·이벤트로 전달하면 위험해지므로 매핑 규칙은 여전히 정해야 함. Sanctn_pgm_request.md 10.2 참조) | 상 | 중 | REQ-INT-001 | |
| RSK-009 | MAX+1 채번 PK 충돌 | 중 | 하 | REQ-DAT-002 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 | 5.3 | 발주 기관 | | 미결 | |
| 2 | CPS_060403_07이 의도된 등록인지 오타인지, 운영 DB 현황 | 8.1 | 운영팀·업무 담당 | | 미결 | |
| 3 | 결과보고가 있는 사전신고 삭제 허용 여부 | 6.2 | 업무 담당 | | 미결 | |
| 4 | 1인 결재 허용 유지 여부, COM_011_006 발생 여부 | 8.1, 6.3 | 업무 담당 | | 미결 | |
| 5 | 개인정보 접속기록 대상·보존 기간, 계좌번호 암호화(No.40과 공통) | 11, 8.1.1 | 개인정보보호 담당 | | 미결 | |
| 6 | suserId 요청 바인딩이 세션 값을 실제로 덮어쓰는지 | 8.1 | 개발팀 | | 미결 | |
| 7 | 결재자가 CPS_060402_03(view.do)에 접근 가능한 권한 구성인지 | 8.1 | 운영팀 | | 미결 | |
| 8 | sanctnLogicAt 운영 값, 라이브러리 버전 | 4.3, 3.1 | 운영팀·개발팀 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpclSatBeforeController extends GenericController | SatBeforeTradeController (@RestController, /api/cpcl/sat/before-trades) |
| CpclSatBeforeServiceImpl extends GenericServiceImpl | SatBeforeTradeService (@Service, @Transactional) + SanctnCallback 구현 |
| CpclSatBeforeMapper (egov @Mapper) | MyBatis @Mapper |
| CpclSatBeforeVO (186줄, Mng와 공유) | 검색조건 / 등록·수정 요청 / 상세 응답(마스킹) / 목록 항목 DTO |
| selectAcnutList | No.40 계좌 선택 API 재사용(결정 시) |
| SQL 마스킹식 복제 | 서버 공통 마스킹 유틸 |
| sanctnAfterCall 리플렉션 | 결재 콜백 인터페이스 |
| Tiles 뷰 3개 | 제거 (React) |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl(EgovAbstractServiceImpl) / GenericMapper
- [x] EgovMessageSource, EgovUserDetailsHelper(간접), EgovIdGnrService(간접)
- [x] EgovBizException, BaseException, EgovMap, ComDefaultBeanValidator
- [x] import javax.servlet
- [x] `${` 검색: 0건
- [x] Oracle 종속: REGEXP_REPLACE, NVL, TO_CHAR, TO_DATE, SUBSTR, REPLACE, SYSDATE, `||`
- [x] 배치 0건 / 연계: 결재 모듈만, 메일 없음

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 권한 데이터(CPS_060403_07) 정정 방침 확정, DTO 분리, Mapper XML 이관(채번 변경)
2. 서비스 작성: 등록/수정/삭제(소유·상태·계좌·결과보고 검증), 대상자 검증, 상태 서버 결정, 결재 콜백 인터페이스
3. REST Controller: 목록·상세·등록·수정·삭제·엑셀 (권한 CPS_060402)
4. 개인정보 접속기록·마스킹 공통 모듈 적용
5. CpclSatAcnut(No.40)·CpclSatBeforeResult(CPS_060403)·CpclSatBeforeMng(CNF_060403) 연동 테스트, AS-IS 비교
