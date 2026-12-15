# CpadAcptncOpn 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.8. `CpadAcptncOpnController`(`/cpad/acptnc/opn/*`)는 광고심의 **검수 의견**(요청·답변) 팝업 프로그램입니다. 메뉴 4개(+ 매핑서 미기재 1개)의 상세·수정 화면에 있는 "검수의견 및 반영" 탭에서 **같은 URL 4종**을 호출합니다. 또 `CpadAcptncOpnService`는 이 Controller 밖에서 진입 Controller 5개가 직접 주입받아 의견 목록을 만듭니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_020302 | 내부통제 관리 > 광고선전물 심의 > 검수 | 현업 CPS (COM_005_003) | 팝업(등록·상세) + ajax 호출(목록) + Service 호출 | `/cpad/acptnc/opn/regist.do`, `view.do`, `insert.do`, `ajaxListAll.do` | cpad/acptnc/CpadAcptncRegist.jsp:L190,L197,L204 / CpadAcptncView.jsp:L260,L267,L274 / CpadAcptncOpnRegist.jsp:L55 / CpadAcptncOpnView.jsp:L47 |
| CPW_020301 | 내부통제 관리 > 광고선전물 심의 > 준법심의 및 현황 | 관리부서 CPW (COM_005_002) | 팝업 + ajax + Service 호출 | 위 4종 | cpad/dlbrtsttus/CpadDlbrtsttusRegist.jsp:L208,L215,L222 / CpadDlbrtsttusView.jsp:L307,L314,L321 |
| CPS_020303 | 내부통제 관리 > 광고선전물 심의 > 확정자료 등록 | 현업 CPS | 팝업 + ajax + Service 호출 | 위 4종 | cpad/dscndta/CpadDscndtaView.jsp:L245,L252,L259 |
| CPS_020304 | 내부통제 관리 > 광고선전물 심의 > 협회심의필번호 등록 | 현업 CPS | 팝업 + ajax + Service 호출 | 위 4종 | cpad/asoc/CpadAsocView.jsp:L277,L284,L291 |
| (매핑서 미기재) CPS_020301 | 내부통제 관리 > 광고선전물 심의 > 심의 요청 | 현업 CPS | 팝업 + ajax + Service 호출 | 위 4종 | cpad/requst/CpadRequstAcptncRegist.jsp:L162,L169,L176 / CpadRequstAcptncView.jsp:L252,L259,L266 |

`insert.do`는 등록 팝업(CpadAcptncOpnRegist.jsp)에서만 호출하므로 5개 메뉴 모두 같은 경로로 들어옵니다.

**Service 공유 (Controller 밖 사용처)** — 상세 화면 진입 시 `CpadAcptncOpnService.list(advrtsDlbrtId)`로 `opnList`를 만듭니다.

| 사용 Controller | 메뉴 | 호출 위치 | 조건 |
|---|---|---|---|
| CpadAcptncController.addViewReference | CPS_020302 | cpad/acptnc/CpadAcptncController.java:L53~L55 | 항상 |
| CpadDlbrtsttusController.addViewReference | CPW_020301 | cpad/dlbrtsttus/CpadDlbrtsttusController.java:L59~L61 | 항상 |
| CpadDscndtaController.addViewReference | CPS_020303 | cpad/dscndta/CpadDscndtaController.java:L52~L54 | 항상 |
| CpadAsocController.addViewReference | CPS_020304 | cpad/asoc/CpadAsocController.java:L57~L59 | 항상 |
| CpadRequstController(addViewReference 계열) | CPS_020301 | cpad/requst/CpadRequstController.java:L62~L67 | 단계가 CPW_118_001(심의요청)이 아닐 때 |

출처: 메뉴 blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L69(CPW_020301),L204(CPS_020301),L205~L207(CPS_020302~304). (경로 표기에서 `blueit/cpms/src/main/java/com/tyli/cpms/`, `blueit/cpms/WebContent/WEB-INF/jsp/`는 생략)

### 메뉴별 동작 분기

| 분기 지점 | CPS_020302 (검수) | CPW_020301 / CPS_020303 / CPS_020304 / CPS_020301 | 출처 |
|---|---|---|---|
| 등록 팝업에 넘기는 `acptncDeptId` | 화면에 열린 검수 행의 부서(`$("#acptncDeptId")`) = 검수부서 | **로그인 사용자 부서 `${user.deptId}`** (관리부서·의뢰부서 등, 검수부서가 아닐 수 있음) | CpadAcptncRegist.jsp:L189, CpadAcptncView.jsp:L259 / CpadDlbrtsttusRegist.jsp:L207, CpadDlbrtsttusView.jsp:L306, CpadDscndtaView.jsp:L244, CpadAsocView.jsp:L276, CpadRequstAcptncRegist.jsp:L161, CpadRequstAcptncView.jsp:L251 |
| 의견 등록 버튼 노출 | Regist: 항상(L123) / View: `sanctnBlock` 클래스(결재 상태에 따른 숨김으로 보임, 확인 필요)(L156) | 항상 노출 | CpadAcptncRegist.jsp:L123, CpadAcptncView.jsp:L156, CpadDlbrtsttusRegist.jsp:L142, CpadDlbrtsttusView.jsp:L154, CpadDscndtaView.jsp:L138, CpadAsocView.jsp:L139, CpadRequstAcptncRegist.jsp:L96, CpadRequstAcptncView.jsp:L148 |
| 목록 조회 범위 | 심의 건 전체 의견(부서 필터 없음) | 동일 | cpad/acptnc/CpadAcptncOpnMapper.xml:L31 |
| 등록 후 목록 갱신 | 팝업이 `opener.fn_opnPopupList()` 호출 → 부모 화면이 `ajaxListAll.do` 재조회 | 동일 (각 부모 JSP가 같은 이름의 함수를 각자 정의) | CpadAcptncOpnView.jsp:L43~L55 |

서버에는 메뉴·부서 구분에 따른 분기가 없습니다. 의견 행의 `ACPTNC_DEPT_ID`는 호출 화면이 정한 값을 그대로 저장하므로, 검수 메뉴에서는 "검수부서 의견", 다른 메뉴에서는 "작성자 소속 부서 의견"이 됩니다.

### 교차 참조: CpadAcptnc (검수 결과)

- 같은 패키지의 `CpadAcptncController`(`/cpad/acptnc/*`)가 검수 결과 목록·상세·수정·결재상신과 검수 결과 상세 팝업을 맡습니다. → [CpadAcptnc_pgm_request.md](CpadAcptnc_pgm_request.md)
- **URL 매핑 충돌 없음**: 이 Controller의 URL은 `/cpad/acptnc/opn/{name}.do`이고, CpadAcptnc의 URL은 `/cpad/acptnc/{name}.do`·`/cpad/acptnc/popup/view.do`입니다. Spring 3.2 AntPathMatcher가 클래스 패턴 `/cpad/acptnc/opn/*`와 메서드 패턴을 합치므로 경로 세그먼트 수가 달라 서로 매칭되지 않습니다. 출처: CpadAcptncOpnController.java:L22 / CpadAcptncController.java:L27,L65, cosy/generic/GenericController.java:L889~L893
- 리다이렉트 기준(urlBase)도 `/cpad/acptnc/opn`으로 분리되어 있습니다(insert 후 `/cpad/acptnc/opn/view.do`). 반면 **JSP 경로는 CpadAcptnc와 같은 폴더**(`/WEB-INF/jsp/cpad/acptnc/`)를 씁니다 — 생성자에서 `filePath="/cpad/acptnc/"`, `fileSuffix="CpadAcptncOpn"` 지정. 출처: CpadAcptncOpnController.java:L27
- URL 권한(TB_COSY_RSC)은 두 Controller 모두 CPS_020302 메뉴에 묶여 있습니다(CpadAcptnc 01~06, Opn 07~12). 출처: INSERT_CPSOL_MENU.sql:L1026~L1038, L2405~L2416
- 세션 보관 키가 다릅니다(`cpadAcptncVO` / `cpadAcptncOpnVO`). 출처: CpadAcptncController.java:L28, CpadAcptncOpnController.java:L23

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인` (Java·JSP 공통 접두 경로는 생략한 곳이 있음) |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpadAcptncOpnController (사용 메뉴 4개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 팝업 JSP 2개(CpadAcptncOpnRegist/View)와 부모 화면 8개의 의견 탭은 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpadAcptncOpnController(80줄), CpadAcptncOpnService(7줄), CpadAcptncOpnServiceImpl(70줄), CpadAcptncOpnMapper(14줄), CpadAcptncOpnVO(96줄), CpadAcptncOpnMapper.xml(135줄, SQL 6개), 검증 규칙 validator/cpad/acptnc/CpadAcptncOpn.xml |
| 제외 범위 | CpadAcptnc(별도 문서), CpadRequst(의뢰자 조회 Mapper, 별개 프로그램), 알림 발송 공통(TrsmUtil), 첨부파일 공통, GenericController/GenericServiceImpl |
| 전환 원칙 | 의견 등록·조회·알림 로직은 유지, 상속으로 생긴 미사용 URL은 제거 |
| 전제 조건 | DB 스키마(TB_CPAD_DLBRT_ACPTNC_OPN) 변경 없음 |
| 제약 사항 | 5개 메뉴 화면이 같은 팝업·목록 API를 쓰므로 계약을 메뉴 공통으로 고정 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| 검수 의견(ACPTNC_OPN) | 광고심의 건에 대해 부서가 남기는 요청·답변. TB_CPAD_DLBRT_ACPTNC_OPN, PK(ADVRTS_DLBRT_ID, ACPTNC_DEPT_ID, OPN_SN) (DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql:L4935~L4952) |
| 구분코드 CPW_119 | 001 요청, 002 답변 (DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L995~L996) |
| 알림 CPW_117 / CPW_118 | 검수의견 등록 알림(검수 담당자용, 링크 메뉴 CPS_020302) / 의뢰자용(링크 메뉴 CPS_020301) (INSERT_CPSOL_BASIS.sql:L174~L175,L293,L295) |
| TrsmUtil | 사내 알림(메일 등) 발송 유틸. Thread를 상속해 비동기 발송 (cosy/util/TrsmUtil.java:L43) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpadAcptncOpnController.java:L3, CpadAcptncOpnServiceImpl.java:L5~L6 |
| 퍼시스턴스 | MyBatis | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3(tilespopup) | 제거 (REST + React) | 제거 | |
| 비동기 | Thread 직접 생성(TrsmUtil) | @Async/이벤트 + 메일 서비스 | 대체 | CpadAcptncOpnServiceImpl.java:L36~L38,L48~L50 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

공통 기준선과 같습니다. `@SessionAttributes(types=CpadAcptncOpnVO.class)`로 VO를 세션에 보관합니다. 출처: CpadAcptncOpnController.java:L23

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpad.acptnc (이 문서 범위) | 검수 의견 | 5 (CpadAcptncOpn*) | 같은 패키지에 CpadAcptnc* 5개 별도 |
| com.tyli.cpms.cpad.requst (의존) | 의뢰자 조회 | CpadRequstMapper.view | 알림 대상 결정 |
| com.tyli.cpms.cosy.util.TrsmUtil (의존) | 알림 발송 | 1 | |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller / Service / ServiceImpl / Mapper / VO |
| Controller 수 / URL 수 | 1 / 상속 24 (오버라이드 3: regist, view, ajaxListAll) | 화면에서 실제 호출 4 |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 6 | select 3, insert 1, update 1, delete 1 |
| JSP 수 | 2 (팝업) | 부모 화면 8개는 다른 프로그램 소유 |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte:egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpadAcptncOpnController.java:L18~L19 |
| 2 | egovframework.rte:egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpadAcptncOpnMapper.java:L8~L9,L14 |
| 3 | commons-validator | 미확인 | 서버 검증 | Bean Validation | Boot 관리 | 대체 | validator/cpad/acptnc/CpadAcptncOpn.xml |
| 4 | 메일 라이브러리(TrsmUtil 내부) | 미확인 | 알림 발송 | spring-boot-starter-mail 등 | Boot 관리 | 대체 | TrsmUtil 상세는 공통 문서 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| 해당 없음(직접 사용분) | - | - | - | 이 프로그램은 paginator·POI를 쓰지 않음(목록은 전체 조회, 엑셀 없음) |

### 3.3 사내·외부 비공개 라이브러리

해당 없음 (import 전수 확인).

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | 의견 제목·내용 입력 치환 | 출력 이스케이프 + 입력 검증 | web.xml:L51 |
| Servlet | DispatcherServlet | - | *.do | /api/... | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice + `*Impl.*` pointcut | insert(의견 저장 + 알림 스레드 시작) 트랜잭션 | @Transactional + 커밋 후 알림 | 변경 | 공통 기준선 |
| context-mapper.xml | MapperConfigurer | CpadAcptncOpnMapper 등록 | @MapperScan | 변경 | 공통 기준선 |
| layout.xml (Tiles) | `tilespopup/**`, `tilessub/**` | 팝업·서브 레이아웃 | 제거 | 제거 | WebContent/WEB-INF/config/tiles/layout.xml:L42~L50 |

### 4.3 Properties·환경별 설정

이 프로그램 전용 설정 키는 없습니다. 알림 발송 설정(메일 서버 등)은 TrsmUtil 공통 설정을 따릅니다(확인 필요).

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<T,S> | 상속(4-인자 생성자) | CpadAcptncOpnController.java:L24,L27 | URL 24개 자동 생성, 뷰 경로 지정 | 상속 제거, 4개 API 명시 작성 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpadAcptncOpnServiceImpl.java:L20 | insert 공통(첨부 저장) | @Service, 첨부 명시 호출 | 중 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애너테이션 | CpadAcptncOpnMapper.java:L8,L11 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 결과 | CpadAcptncOpnMapper.java:L14 (trsmTargetList), list resultType | 알림 대상, 목록 | DTO | 하 |
| BaseException / EgovBizException | throws·catch | CpadAcptncOpnController.java:L31,L44,L52~L56,L62~L70 | 예외 | 업무 예외 | 하 |
| EgovMessageSource | 상속 주입 | CpadAcptncOpnController.java:L39,L57 | 팝업 제목(cpw.cpad.acptnc.info) | MessageSource 또는 프론트 i18n | 하 |
| EgovUserDetailsHelper(간접) | CommonVO 초기화 | cocm/com/CommonVO.java:L126,L129 | 작성자 ID·이력시작일 | 인증 주체 주입 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y | 의견 첨부(UNITY_ID) | 업로드 API | GenericServiceImpl.java:L111~L113 |
| 알림 발송 | com.tyli.cpms.cosy.util.TrsmUtil | Y | CPW_117, CPW_118 | 알림 서비스 | 10장 |
| 공통코드 태그 | ct:comm | Y | 구분코드(CPW_119) 선택 | 코드 API | CpadAcptncOpnRegist.jsp:L18 |
| 결재 | com.tyli.cpms.cosy.sanctn | - | **사용 안 함** (insert 시 sanctnVriablNm 파라미터가 없어 getSanctnId·comSanctn이 아무 것도 하지 않음) | 결재 연동 불필요 | SanctnServiceImpl.java:L73~L77,L104~L110; CpadAcptncOpnRegist.jsp에 incSanctnLine include 없음 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 기준 |
| 의견 API 위치 | 독립 Controller 유지 / CpadAcptnc 하위 리소스로 통합 | 하위 리소스 권고 (`/api/cpad/dlbrt/{id}/opinions`) | 같은 패키지·같은 메뉴 권한·같은 JSP 폴더 |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 기준선과 같습니다. 전용 DataSource 없음.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpad/acptnc/CpadAcptncOpnMapper.xml | MyBatis 3 | CpadAcptncOpnMapper (GenericMapper 상속 + trsmTargetList) | 6 | NVL, SYSDATE, TO_CHAR, `!=` | 채번 서브쿼리 개선 후 유지 | 중 | src/main/resources/sqlmap/mappers/oracle/cpad/acptnc/CpadAcptncOpnMapper.xml |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 주요 조건·특징 | Oracle 종속 | 호출 위치 | 출처 |
|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPAD_DLBRT_ACPTNC_OPN ⋈ TB_COSY_CODE, TB_COSY_PSN_DEPT(현재 부서명), TB_COSY_PSN_USER_HIST | `ADVRTS_DLBRT_ID = #{advrtsDlbrtId}`만 조건(부서 필터 없음), `ORDER BY UPD_DT DESC` | TO_CHAR | ajaxListAll.do, 진입 Controller 5개의 opnList, (상속) list/listAll/ajaxList | XML:L6~L33 |
| view | select (CpadAcptncOpnVO) | 위와 동일 | advrtsDlbrtId + acptncDeptId + opnSn | TO_CHAR | view.do, modify.do, ajaxView | XML:L36~L64 |
| insert | insert | TB_CPAD_DLBRT_ACPTNC_OPN | `OPN_SN = (SELECT NVL(MAX(OPN_SN),0)+1 ... WHERE 심의ID·부서)` 서브쿼리 채번, WRTER_ID/RGS/UPD_USER_ID = `#{suserId}`, WRTER_BGNDE = `#{suserBgnde}` | NVL, SYSDATE | insert.do, ajaxInsert | XML:L67~L100 |
| update | update | TB_CPAD_DLBRT_ACPTNC_OPN | SE_CD_ID, OPN_SJ, OPN_CN, UNITY_ID 변경 + **WRTER_ID를 수정자(`#{suserId}`)로 덮어씀** | SYSDATE | update.do, ajaxUpdate (화면 미사용) | XML:L103~L116 |
| delete | delete | TB_CPAD_DLBRT_ACPTNC_OPN | PK 3개 조건, 작성자 조건 없음 | - | delete.do, ajaxDelete.do (화면 미사용) | XML:L119~L124 |
| trsmTargetList | select (EgovMap) | TB_CPAD_DLBRT_ACPTNC | 심의 건의 모든 검수부서 담당자(CHARGER_ID) 중 본인 제외 | `!=` (NULL 담당자는 자동 제외) | CpadAcptncOpnServiceImpl.trsmTargetArr | XML:L127~L135 |

**${} 사용 위치 (SQL Injection 위험)**: 없음 (전수 검색). 이 프로그램은 PageBounds 페이징·정렬을 쓰지 않습니다(ajaxListAll은 sortString이 비면 정렬 없이 mapper.list 호출, GenericServiceImpl.java:L63~L77). 단 요청에 `sortString`을 넣으면 paginator 정렬이 적용되는지는 확인 필요.

GenericMapper에는 있으나 XML에 SQL id가 **없는** 메서드: `duplchk`, `save`, `updateSttus`. 해당 상속 URL은 호출 시 실패합니다(7.1 B).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice rollback-for=Exception + @Transactional(GenericServiceImpl) | CpadAcptncOpnServiceImpl.insert, trsmTargetArr | @Transactional | GenericServiceImpl.java:L26 |
| insert 처리 단위 | 첨부 저장 → mapper.insert → 담당자 조회 → **알림 스레드 시작(CPW_117)** → 의뢰자 조회 → 알림 스레드 시작(CPW_118) | 한 트랜잭션 안에서 스레드를 시작 | 알림은 커밋 후 발송(@TransactionalEventListener AFTER_COMMIT) | CpadAcptncOpnServiceImpl.java:L30~L55 |
| 문제 | CPW_117 스레드 시작 뒤 의뢰자 조회에서 예외(예: avo null → NPE)가 나면 의견 저장은 롤백되지만 알림은 이미 발송 | - | 커밋 후 발송으로 해결 | CpadAcptncOpnServiceImpl.java:L42~L45 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 의견 순번 OPN_SN | INSERT 서브쿼리 `NVL(MAX(OPN_SN),0)+1` (심의ID·부서 단위). 동시 등록 시 같은 값을 읽어 PK 위반 가능 | TB_CPAD_DLBRT_ACPTNC_OPN | PK 위반 재시도, 행 잠금 또는 시퀀스. 화면 표시 순서와 무관하므로 시퀀스 사용 가능 (XML:L85~L88) |
| 등록 후 키 반환 | selectKey 없음 → insert 후 VO의 opnSn이 비어 있음 | - | 생성 키를 응답에 포함 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

뷰 경로 규칙: 4-인자 생성자 `super(VO, Service, "/cpad/acptnc/", "CpadAcptncOpn")` → `pathBase=/cpad/acptnc/`, `filePath=tilessub/cpad/acptnc/`, `fileSuffix=CpadAcptncOpn`, `urlBase=/cpad/acptnc/opn` (GenericController.java:L84~L91,L906~L915). 권한 등록 열은 TB_COSY_RSC 등록 여부(INSERT_CPSOL_MENU.sql:L1033~L1038).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| CpadAcptncOpnController(오버라이드) | /cpad/acptnc/opn/regist.do | POST(goPopupPost) | String(뷰) | tilespopup/cpad/acptnc/CpadAcptncOpnRegist (advrtsDlbrtId·acptncDeptId만 유지, 나머지 초기화) | 5개 메뉴 부모 화면의 "추가" 버튼, 등록 실패 시 재진입(OpnView) | CPS_020302_08 | 화면 전용 → API 불필요(프론트 폼). 필요 시 GET /api/cpad/dlbrt/{id}/opinions/form | 제거/변경 | CpadAcptncOpnController.java:L30~L41; 공유 현황 표 |
| CpadAcptncOpnController(상속) | /cpad/acptnc/opn/insert.do | POST(multipart) | ModelAndView(RedirectView) | 성공·실패 모두 `/cpad/acptnc/opn/view.do` redirect + Flash(resultCd); 검증 실패 시 REGIST 뷰 | 등록 팝업 "저장" | CPS_020302_10 | POST /api/cpad/dlbrt/{advrtsDlbrtId}/opinions (JSON, 생성된 opnSn 반환) | 변경 | GenericController.java:L308~L332; CpadAcptncOpnServiceImpl.java:L30~L55; CpadAcptncOpnRegist.jsp:L50~L57 |
| CpadAcptncOpnController(오버라이드) | /cpad/acptnc/opn/view.do | POST(goPopupPost)/redirect | String(뷰) | tilespopup/cpad/acptnc/CpadAcptncOpnView; Flash resultCd가 S면 `opener.fn_opnPopupList()` 후 창 닫기, F면 regist.do 재진입 | 5개 메뉴 의견 목록 행 클릭, insert 후 redirect | CPS_020302_07 | GET /api/cpad/dlbrt/{id}/opinions/{acptncDeptId}/{opnSn} | 변경 | CpadAcptncOpnController.java:L43~L59; CpadAcptncOpnView.jsp:L42~L56 |
| CpadAcptncOpnController(오버라이드) | /cpad/acptnc/opn/ajaxListAll.do | POST(goAjax) | ModelAndView(jsonView) | `{list:[...]}` (심의 건 전체 의견) | 5개 메뉴 부모 화면 `fn_opnPopupList()` | **미등록** | GET /api/cpad/dlbrt/{id}/opinions | 변경 | CpadAcptncOpnController.java:L61~L72 (상속 메서드와 동작 동일, 중복 정의) |

**(B) 상속으로 생기지만 화면에서 쓰지 않는 URL**

| URL | 결과 (소스 기준) | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|
| /cpad/acptnc/opn/list.do, search.do, listAll.do, searchAll.do | 실패: 조회는 되나 뷰 `tilessub/cpad/acptnc//CpadAcptncOpnList` JSP 없음 | 미등록 | 제거 | GenericController.java:L143,L174,L840 |
| /cpad/acptnc/opn/modify.do | 상속 그대로: 조회 후 `tilessub/cpad/acptnc//CpadAcptncOpnRegist`(서브 레이아웃, 팝업 아님) 표시. 폼이 insert.do로 전송되어 **수정이 아닌 신규 등록**이 됨 | **등록됨(CPS_020302_09)** | 제거 또는 수정 기능 정식 설계 | L246, L842; CpadAcptncOpnRegist.jsp:L55 |
| /cpad/acptnc/opn/update.do, ajaxUpdate.do | 동작: 의견 수정 + WRTER_ID를 수정자로 변경. 작성자 검증 없음 | update.do **등록됨(CPS_020302_11)** | 수정 기능 필요 여부 결정, 필요 시 작성자 검증 | L343, L607; XML:L103~L116 |
| /cpad/acptnc/opn/ajaxDelete.do | 동작: 의견 삭제(첨부 삭제 포함). 작성자 검증 없음, 화면 버튼 없음 | **등록됨(CPS_020302_12)** | 삭제 기능 필요 여부 결정, 필요 시 작성자 검증 | L669; GenericServiceImpl.java:L142~L146 |
| /cpad/acptnc/opn/delete.do | 삭제 후 `/cpad/acptnc/opn/list.do` redirect → 목록 JSP 없음 | 미등록 | 제거 | L407, L846 |
| /cpad/acptnc/opn/save.do, ajaxSave.do | 실패(`save` 없음) | 미등록 | 제거 | L273, L537 |
| /cpad/acptnc/opn/updateSttus.do, ajaxUpdateSttus.do | 실패(`updateSttus` 없음) | 미등록 | 제거 | L378, L642 |
| /cpad/acptnc/opn/ajaxDuplChk.do | 실패(`duplchk` 없음) | 미등록 | 제거 | L436 |
| /cpad/acptnc/opn/ajaxList.do, ajaxView.do | 동작(JSON) | 미등록 | 제거 | L472, L515 |
| /cpad/acptnc/opn/ajaxInsert.do | 동작(insert.do와 같은 저장·알림, JSON) | 미등록 | 제거 (insert API로 통합) | L572 |
| /cpad/acptnc/opn/exceldown.do | 빈 응답(오버라이드 없음) | 미등록 | 제거 | L697~L701 |
| /cpad/acptnc/opn/exceldownJxls.do, exceldownJsp.do | 실패(템플릿·JSP 없음) | 미등록 | 제거 | L710, L739 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpad/acptnc/opn/{동작}.do | /api/cpad/dlbrt/{advrtsDlbrtId}/opinions[/{acptncDeptId}/{opnSn}] — CpadAcptnc 문서와 함께 결정 |
| 요청 파라미터 | @ModelAttribute VO + multipart | JSON DTO (seCdId, opnSj, opnCn, unityId), 첨부는 업로드 API |
| 응답 형식 | 팝업 JSP + Flash, opener 콜백(`fn_opnPopupList`) | { code, message, data }, 프론트 상태 갱신 |
| 오류 응답 | 예외 삼킴(view, ajaxListAll), Flash 실패 | HTTP 상태 + ProblemDetail |
| 페이징 | 없음(전체) | 유지(건수 적음) 또는 page/size |
| 날짜 형식 | UPD_DT 'YYYY-MM-DD' | ISO-8601 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS = {} | WebDataBinder | 차단 필드 없음 → `suserId`·`suserBgnde`가 요청으로 덮어써져 WRTER_ID·RGS_USER_ID 위조 가능 | 이 Controller 전체 | 요청 DTO에서 제외 | CpadAcptncOpnController.java:L74~L79 |
| @SessionAttributes(types=CpadAcptncOpnVO) | 세션 | 팝업 간 VO 세션 공유(여러 팝업 동시 사용 시 값 섞임 여부 확인 필요) | 이 Controller 전체 | 제거 | CpadAcptncOpnController.java:L23 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| view·ajaxListAll: 예외 로그 후 삼킴 → 빈 화면·빈 목록 | CpadAcptncOpnController.java:L48~L56,L64~L70 | 오류 응답 |
| insert: 예외 메시지 Flash → OpnView에서 F면 regist 재진입 | GenericController.java:L320~L331; CpadAcptncOpnView.jsp:L44~L48 | 422/500 + 메시지 |
| 의뢰자 미조회 시 NPE (`avo.getClientId()`) → BaseException 아님 → insert 실패 | CpadAcptncOpnServiceImpl.java:L44~L45 | null 방어 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 의견 첨부 업로드 | 등록 팝업 `/file/fileUpload.do` include(용량·확장자 파라미터 미지정) → insert 시 GenericServiceImpl.insert가 fileService.comFile("S") | 공통 기본값(확인 필요) | 업로드 API, 제한 명시 (CpadAcptncOpnRegist.jsp:L31~L33) |
| 첨부 조회 | 상세 팝업 `/file/fileList.do` | - | 파일 목록 API (CpadAcptncOpnView.jsp:L31~L33) |
| 엑셀 | 없음 (exceldown 오버라이드 없음) | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 팝업 → 부모 갱신 | AS-IS는 `eval("opener.fn_opnPopupList()")`로 부모 함수 이름에 의존. React에서는 모달 + 상태 갱신 또는 postMessage로 대체 (CpadAcptncOpnView.jsp:L51~L55) |
| 인증 | 작성자는 서버 인증 주체에서 결정 |
| CSRF | insert 등 POST에 토큰 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 작성자 | CommonVO 초기값 `suserId`·`suserBgnde`(세션) → INSERT/UPDATE에 사용, 요청으로 덮어쓰기 가능 | 서버 주입 | CommonVO.java:L126,L129; XML:L90~L98,L106~L112 |
| 의견 부서(acptncDeptId) | 호출 화면이 hidden으로 전달(검수 메뉴=검수부서, 기타=로그인 부서). 서버 검증 없음 | 서버가 규칙에 따라 결정·검증 | 공유 현황 분기 표 |
| URL 권한 등록 | CPS_020302 메뉴에 view/regist/modify/insert/update/ajaxDelete 6개. **ajaxListAll.do 미등록**, 화면에서 안 쓰는 modify/update/ajaxDelete는 등록 | 화면 사용 API 기준 재작성 | INSERT_CPSOL_MENU.sql:L1033~L1038, L2411~L2416 |
| 다른 메뉴에서의 호출 | CPW_020301 등 4개 메뉴의 화면이 호출하지만 권한은 CPS_020302 메뉴 자원으로만 등록. CPS_020302 자원이 ROLE_STOPRT(전 사용자)·ROLE_MANAGE 등에 부여되어 실제로는 모든 사용자가 통과 | 메뉴별 권한 분리 여부 결정 | INSERT_CPSOL_MENU.sql:L3116,L3131 이하; context-security.xml:L113~L132 |
| 수정·삭제 권한 | 작성자·부서 검증 없음 | 작성자 본인(또는 관리 권한)만 | XML:L103~L124 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 없음
- [ ] XSS: 부모 화면 ajax 렌더링은 `clearXSS(vo.opnSj)` + jQuery `.text()` 사용(CpadAcptncRegist.jsp:L208~L211 등). React 전환 시 기본 이스케이프로 대체
- [ ] CSRF: insert/update/ajaxDelete 토큰 없음
- [ ] **바인딩 위조**: DISALLOWED_FIELDS 빈 배열 → `suserId` 요청값으로 작성자 위조, `trsmTargetList`의 본인 제외 조건(`!= #{suserId}`)·의뢰자 비교도 조작 가능 (CpadAcptncOpnController.java:L74~L79, CpadAcptncOpnServiceImpl.java:L45, XML:L134)
- [ ] **임의 수정·삭제**: update.do·ajaxDelete.do가 권한 등록되어 있고 작성자 검증이 없어, 키(심의ID·부서·순번)만 알면 다른 사람 의견을 수정(작성자도 바뀜)·삭제 가능. 화면 버튼이 없을 뿐임
- [ ] **부서 위조**: acptncDeptId 요청값을 그대로 저장
- [ ] 의견 조회 범위: ajaxListAll은 권한 미등록이며 advrtsDlbrtId만 알면 모든 부서 의견 조회
- [ ] 첨부 확장자·용량 제한 미지정

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | @Scheduled·Quartz 검색 결과 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 검수의견 등록 알림(검수 담당자) | 사내 알림(메일 등) | 송신 | TrsmUtil(Thread) `setTrsm("CPW_117", "", 수신자[])` | trsmTargetList: 심의 건 모든 검수부서 담당자(CHARGER_ID) − 본인 | 의견 등록 시 | 알림 서비스 + 커밋 후 비동기 발송 | CpadAcptncOpnServiceImpl.java:L33~L39,L58~L69; XML:L127~L135; 알림 양식 INSERT_CPSOL_BASIS.sql:L293 (링크 메뉴 CPS_020302) |
| 검수의견 등록 알림(의뢰자) | 사내 알림 | 송신 | TrsmUtil `setTrsm("CPW_118", "", {clientId})` | cpadRequstMapper.view로 의뢰자(CLIENT_ID) 조회, 등록자가 의뢰자가 아니면 발송 | 의견 등록 시 | 동일 | CpadAcptncOpnServiceImpl.java:L41~L52; INSERT_CPSOL_BASIS.sql:L295 (링크 메뉴 CPS_020301) |
| 결재 | 사내 결재 모듈 | - | - | **연동 없음**. GenericServiceImpl.insert가 sanctnService를 부르지만 요청에 `sanctnVriablNm`이 없어 아무 처리도 하지 않음 | - | 결재 호출 제거 | GenericServiceImpl.java:L110~L120; SanctnServiceImpl.java:L74~L77,L108~L110 |

참고: 발신자 ID를 빈 문자열("")로 넘깁니다. TrsmUtil이 빈 발신자를 어떻게 처리하는지(기본 발신자 등)는 확인 필요. 출처: CpadAcptncOpnServiceImpl.java:L37,L49

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg 후 삼킴 | SLF4J + 예외 전파 |
| 알림 발송 이력 | TrsmUtil 내부(확인 필요) | 발송 이력 테이블·로그 유지 |
| 헬스체크·모니터링 | 공통 기준선 | Actuator |

## 12. 빌드·배포·운영 환경

공통 기준선과 같습니다. 이 프로그램 고유 항목은 없습니다.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 동시성 | 같은 심의 건·부서에 동시 의견 등록 시 PK 위반 없이 모두 저장 | 동시 10건 성공 | 동시성 테스트 |
| NF-002 | 신뢰성 | 의견 저장 실패 시 알림 미발송, 저장 성공 시 알림 1회 발송 | 불일치 0건 | 장애 주입 테스트 |
| NF-003 | 성능 | 의견 목록 조회 | 평균 300ms 이내 | API 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | insert 알림 대상(본인 제외, 의뢰자 본인 여부) 분기 | 분기 100% |
| SQL 결과 비교 | list/view AS-IS 비교 | 100% 일치 |
| 메뉴별 통합 | 5개 메뉴 화면에서 등록 → 목록 갱신 → 상세 조회 | 시나리오 통과 |
| 보안 | 작성자 위조, 타인 의견 수정·삭제, 부서 위조 | 차단 확인 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet/javax.annotation을 jakarta로 바꾸고 Java 21에서 빌드한다 | 2.1 | TC-ENV-001 | |
| REQ-EGV-001 | GenericController 상속을 없애고 의견 목록·상세·등록 API 3개를 명시 작성한다 (regist.do 화면 이동은 프론트로 이전) | 5.1, 7.1(A) | TC-EGV-001 | |
| REQ-EGV-002 | EgovAbstractServiceImpl·EgovMap·BaseException 의존을 제거한다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | insert 경로의 불필요한 결재 호출(getSanctnId/comSanctn)을 제거한다 | 5.2, 10 | TC-EGV-003 | |
| REQ-DAT-001 | CpadAcptncOpnMapper.xml SQL 6개를 이관하고 list·view 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | OPN_SN 채번을 동시 등록에 안전한 방식(시퀀스 또는 재시도)으로 바꾸고 생성 키를 반환한다 | 6.4, NF-001 | TC-DAT-002 | |
| REQ-DAT-003 | 의견 목록이 부서 구분 없이 심의 건 전체를 보여주는 현행 규칙을 유지할지 결정한다 | 6.2 list | TC-DAT-003 | |
| REQ-DAT-004 | 알림은 의견 저장 트랜잭션 커밋 후에만 발송한다 | 6.3 | TC-DAT-004 | |
| REQ-WEB-001 | 의견 목록 API를 메뉴 공통으로 설계해 CPS_020302·CPW_020301·CPS_020303·CPS_020304·CPS_020301 화면이 같은 계약으로 호출하게 한다 | 공유 현황, 7.1 ajaxListAll | TC-WEB-001 | |
| REQ-WEB-002 | 의견 등록 API는 메뉴별 acptncDeptId 결정 규칙(검수 메뉴=검수부서, 기타=작성자 소속 부서)을 서버에서 적용한다 | 메뉴별 동작 분기 | TC-WEB-002 | |
| REQ-WEB-003 | 진입 Controller 5개가 쓰는 의견 목록 조회(CpadAcptncOpnService.list)를 공통 조회 서비스로 유지하고 시그니처 변경 시 5곳을 함께 수정한다 | 공유 현황(Service 공유) | TC-WEB-003 | |
| REQ-WEB-004 | 팝업 등록 후 부모 목록 갱신(`opener.fn_opnPopupList`)을 React 모달 + 상태 갱신으로 대체한다 | 7.1 view.do, 7.6 | TC-WEB-004 | |
| REQ-WEB-005 | 권한 등록만 되어 있고 화면에서 쓰지 않는 modify/update/ajaxDelete의 TO-BE 제공 여부를 결정하고, 제공 시 정식 화면·검증을 설계한다 | 7.1(B) | TC-WEB-005 | |
| REQ-WEB-006 | 그 밖의 상속 URL(실패·미사용)은 TO-BE에서 만들지 않는다 | 7.1(B) | TC-WEB-006 | |
| REQ-WEB-007 | CpadAcptnc API와 URL 계층(하위 리소스)을 함께 설계해 경로 충돌이 없게 한다 | 교차 참조 | TC-WEB-007 | |
| REQ-SEC-001 | 작성자(suserId·suserBgnde)는 요청에서 받지 않고 인증 주체로 설정한다 | 7.3, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 의견 수정·삭제는 작성자 본인(또는 지정 관리 권한)만 허용하고 수정 시 원작성자를 유지한다 | 6.2 update, 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | 의견 목록·등록 API를 권한 매핑에 등록하고(ajaxListAll 누락 해소) 미등록 URL은 기본 거부한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 의견 API 권한을 메뉴별로 분리할지 결정하고, 관리부서(CPW_020301)·현업 메뉴 사용자의 조회·등록 허용 범위를 정의한다 | 8.1 | TC-SEC-004 | |
| REQ-INT-001 | TrsmUtil 스레드 직접 생성을 알림 서비스(비동기)로 바꾸고 알림 종류 CPW_117/CPW_118과 수신자 규칙을 유지한다 | 10 | TC-INT-001 | |
| REQ-INT-002 | 의뢰자 조회 결과가 없을 때 NPE 없이 처리한다 | 7.4, 10 | TC-INT-002 | |
| REQ-LOG-001 | 조회 실패를 삼키지 말고 오류 응답으로 반환한다 | 7.4 | TC-LOG-001 | |
| REQ-NF-001 | 첨부 업로드 용량·확장자 제한을 명시한다 | 7.5 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 (팝업·목록 API)**: regist/view/insert/ajaxListAll 4개 URL을 5개 메뉴 8개 JSP가 함께 씀. 검수 메뉴 요구로 파라미터(acptncDeptId 필수 규칙 등)나 응답 필드를 바꾸면 준법심의 및 현황·확정자료 등록·협회심의필번호 등록·심의 요청 화면의 의견 탭이 깨짐 | 상 | 중 | API 계약 고정, 5개 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 (Service)**: CpadAcptncOpnService.list를 진입 Controller 5개가 직접 호출. 반환 타입(EgovMap→DTO)·조회 조건을 바꾸면 5개 상세 화면이 동시에 영향 | 상 | 중 | 공통 조회 서비스로 유지, 변경 시 5곳 동시 수정·테스트 | |
| RSK-003 | **공유로 인한 변경 영향 (opener 계약)**: 상세 팝업이 부모의 `fn_opnPopupList` 함수 이름에 의존. 부모 화면 하나라도 함수명을 바꾸면 등록 후 목록이 갱신되지 않음 | 중 | 중 | React 공통 의견 컴포넌트 1개로 통합 | |
| RSK-004 | **공유로 인한 변경 영향 (부서 의미)**: 같은 테이블 컬럼 ACPTNC_DEPT_ID에 검수부서와 비검수 부서(관리·의뢰 부서)가 섞여 저장됨. TO-BE에서 "검수부서만" 검증을 추가하면 다른 메뉴 등록이 실패 | 중 | 상 | 업무 확인 후 메뉴별 규칙 확정(REQ-WEB-002) | |
| RSK-005 | OPN_SN MAX+1 채번 동시성 PK 위반 | 중 | 하 | REQ-DAT-002 | |
| RSK-006 | 알림이 트랜잭션 밖 스레드로 먼저 나가 저장 실패 시에도 발송 | 중 | 하 | REQ-DAT-004 | |
| RSK-007 | 권한 등록된 update/ajaxDelete를 그대로 이관하면 타인 의견 수정·삭제 취약점도 이관 | 상 | 중 | REQ-SEC-002, REQ-WEB-005 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 비검수 메뉴(CPW_020301 등)에서 등록한 의견의 부서를 로그인 부서로 저장하는 현행 규칙 유지 여부 | 공유 현황, REQ-WEB-002 | 업무 담당 | | 미결 | |
| 3 | 의견 수정·삭제 기능을 TO-BE에 제공할지 (AS-IS는 URL만 있고 화면 없음) | 7.1(B) | 업무 담당 | | 미결 | |
| 4 | TrsmUtil 발신자 공백("") 처리 방식 | 10 | 개발팀 | | 미결 | |
| 5 | CpadAcptncView.jsp의 `sanctnBlock` 클래스가 결재 상태에 따라 의견 추가 버튼을 숨기는지 | 메뉴별 동작 분기 | 개발팀 | | 미결 | |
| 6 | 매핑서에 없는 CPS_020301(심의 요청) 사용처를 공유 메뉴에 추가할지 | 공유 현황 | 분석 PM | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(URL 24개), 4-인자 생성자로 JSP 경로 지정 | @RestController 명시 API 3개 |
| tilespopup 팝업 JSP 2개 + opener 콜백 | React 모달 컴포넌트 |
| GenericServiceImpl.insert(첨부 + 무의미한 결재 호출) | @Service에서 첨부만 명시 호출 |
| TrsmUtil extends Thread | 알림 서비스 + @TransactionalEventListener / @Async |
| EgovMap(목록·알림 대상) | DTO |
| `NVL(MAX(OPN_SN),0)+1` 서브쿼리 | 시퀀스 또는 재시도 |
| commons-validator(CpadAcptncOpn.xml: seCdId 필수, opnSj 필수·500byte, opnCn 4000byte) | Bean Validation |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 점검 결과)

- [x] extends GenericController / GenericServiceImpl — 5.1
- [x] egovframework.rte.* import — CpadAcptncOpnController.java:L18~L19, CpadAcptncOpnMapper.java:L7~L9, CpadAcptncOpnServiceImpl.java:L16~L17
- [x] `${` — Mapper XML 없음
- [x] Oracle 종속 — NVL, SYSDATE, TO_CHAR
- [x] 뷰 반환 — tilespopup 2종(Regist, View)
- [x] Thread 직접 생성 — TrsmUtil
- [x] 결함성 소스: CpadAcptncOpnView.jsp:L3 validator formName이 `cpstExtrnlOpnVO`(다른 프로그램 이름 복사, 상세 화면이라 영향 없음)

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 5개 메뉴 공통 의견 API 계약 확정(목록·상세·등록), acptncDeptId 규칙 결정
2. Mapper SQL 6개 이관, OPN_SN 채번 개선
3. 알림 서비스로 교체(커밋 후 발송)
4. 진입 Controller 5개의 의견 목록 조회를 공통 서비스 호출로 정리
5. 권한 매핑 재작성(ajaxListAll 포함, update/ajaxDelete는 결정에 따름)
6. 5개 메뉴 화면 회귀 테스트
