# CpadAcptnc 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황

화면-프로그램 매핑서 3장 No.7. `CpadAcptncController`(`/cpad/acptnc/*`)는 메뉴 4개에서 쓰입니다. 자기 메뉴(CPS_020302 검수)에서는 진입 프로그램이고, 나머지 3개 메뉴에서는 공통 include `IncCpadRequstView.jsp`의 검수부서 목록 "상세" 버튼으로 **검수 결과 상세 팝업**(`/cpad/acptnc/popup/view.do`)만 호출합니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPS_020302 | 내부통제 관리 > 광고선전물 심의 > 검수 | 현업 CPS (COM_005_003) | 진입(목록·상세·수정·상신·엑셀) + 팝업 | `/cpad/acptnc/list.do`, `search.do`, `view.do`, `modify.do`, `update.do`, `exceldown.do`, `popup/view.do` | cpad/acptnc/CpadAcptncList.jsp:L58,L67,L124,L126 / CpadAcptncRegist.jsp:L71,L183,L241 / CpadAcptncView.jsp:L102,L104,L253 / CpadAcptncPopupView.jsp:L68 |
| CPW_020301 | 내부통제 관리 > 광고선전물 심의 > 준법심의 및 현황 | 관리부서 CPW (COM_005_002) | 팝업(검수 결과 상세) | `/cpad/acptnc/popup/view.do` | cpad/dlbrtsttus/CpadDlbrtsttusRegist.jsp:L201, CpadDlbrtsttusView.jsp:L300 (버튼은 include cpad/requst/IncCpadRequstView.jsp:L85) |
| CPS_020303 | 내부통제 관리 > 광고선전물 심의 > 확정자료 등록 | 현업 CPS | 팝업(검수 결과 상세) | `/cpad/acptnc/popup/view.do` | cpad/dscndta/CpadDscndtaView.jsp:L238 (include IncCpadRequstView.jsp:L85) |
| CPS_020304 | 내부통제 관리 > 광고선전물 심의 > 협회심의필번호 등록 | 현업 CPS | 팝업(검수 결과 상세) | `/cpad/acptnc/popup/view.do` | cpad/asoc/CpadAsocView.jsp:L270 (include IncCpadRequstView.jsp:L85) |
| (매핑서 미기재) CPS_020301 | 내부통제 관리 > 광고선전물 심의 > 심의 요청 | 현업 CPS | 팝업(검수 결과 상세) | `/cpad/acptnc/popup/view.do` | cpad/requst/CpadRequstAcptncRegist.jsp:L155, CpadRequstAcptncView.jsp:L245 (CpadRequstController `/cpad/requst/acptncView.do`·`acptncModify.do`가 렌더링, cpad/requst/CpadRequstController.java:L159,L178) |

출처: 메뉴 blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L53(CPW_020000),L68(CPW_020300),L69(CPW_020301),L194(CPS_020000),L203(CPS_020300),L205~207(CPS_020302~304).

### 메뉴별 동작 분기

| 분기 지점 | CPS_020302 (검수) | CPW_020301 / CPS_020303 / CPS_020304 / CPS_020301 | 출처 |
|---|---|---|---|
| 진입 프로그램 | CpadAcptncController (list/view/modify) | CpadDlbrtsttus / CpadDscndta / CpadAsoc / CpadRequst Controller | 각 Controller `@RequestMapping` |
| 호출 URL | 7종 (아래 7.1) | `popup/view.do` 1종 | 위 공유 현황 표 |
| 목록 조회 범위 | 로그인 사용자 부서(`sdeptId`)가 검수부서인 건만 | 해당 없음 | cpad/acptnc/CpadAcptncMapper.xml:L54, cocm/com/CommonVO.java:L135 |
| 목록 행 클릭 | 상태 COM_021_001(작성)이면 `modify.do`, 그 외 `view.do` | 해당 없음 | CpadAcptncList.jsp:L120~L128 |
| 팝업 파라미터 `acptncDeptId` | 검수부서 목록에서 선택한 행의 부서 | 동일 (include 공통) | IncCpadRequstView.jsp:L85 |
| 수정 버튼 노출 | `calBtn`: 상태 COM_021_003(진행)·COM_021_005(완료)면 숨김 (화면 제어만) | 해당 없음 | CpadAcptncVO.java:L46~L52, CpadAcptncView.jsp:L103 |

서버 쪽에는 메뉴 ID나 부서 구분에 따른 분기 코드가 없습니다. 팝업 1개 URL을 5개 화면이 같은 파라미터(`advrtsDlbrtId`, `acptncDeptId`)로 호출합니다.

### 교차 참조: CpadAcptncOpn (검수 의견)

- 같은 패키지 `com.tyli.cpms.cpad.acptnc`의 `CpadAcptncOpnController`(`/cpad/acptnc/opn/*`)가 검수 의견 팝업(등록·상세·목록)을 맡습니다. → [CpadAcptncOpn_pgm_request.md](CpadAcptncOpn_pgm_request.md)
- 이 Controller는 `CpadAcptncOpnService`를 주입받아 상세 화면의 의견 목록(`opnList`)을 만듭니다. 출처: blueit/cpms/src/main/java/com/tyli/cpms/cpad/acptnc/CpadAcptncController.java:L38~L39,L53~L55
- **URL 매핑 충돌 없음**: Spring 3.2 AntPathMatcher가 클래스 패턴 `/cpad/acptnc/*`와 메서드 패턴 `/list.do`를 `/cpad/acptnc/list.do`로 합치므로, 이 Controller의 URL은 `/cpad/acptnc/{name}.do`와 `/cpad/acptnc/popup/view.do`뿐입니다. `/cpad/acptnc/opn/xxx.do`는 이 Controller에 매칭되지 않습니다. 출처: CpadAcptncController.java:L27,L65 / CpadAcptncOpnController.java:L22, cosy/generic/GenericController.java:L889~L893(urlBase 추출: `/cpad/acptnc` vs `/cpad/acptnc/opn`)
- URL 권한 regex(`RSC_PTTRN||'.*'`)도 `/cpad/acptnc/view.do.*` 형태라서 `/cpad/acptnc/opn/view.do`와 겹치지 않습니다. 출처: src/main/resources/spring/context-security.xml:L109
- 주의: 이 Controller에 `/opn/...` 메서드 매핑을 추가하면 Opn Controller와 충돌합니다. TO-BE에서는 `/api/cpad/acptnc/{id}/opinions` 같은 하위 리소스로 정리합니다.

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인` (아래 표에서 `blueit/cpms/src/main/java/com/tyli/cpms/`는 생략하고 패키지 경로부터 적은 곳이 있음) |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpadAcptncController (사용 메뉴 4개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 4개(CpadAcptncList/Regist/View/PopupView)는 React로 별도 전환 (JSP→React 요구사항 정의서 참조) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpadAcptncController(116줄), CpadAcptncService(7줄), CpadAcptncServiceImpl(72줄), CpadAcptncMapper(9줄), CpadAcptncVO(183줄), CpadAcptncMapper.xml(160줄, SQL 4개), 검증 규칙 validator/cpad/acptnc/CpadAcptnc.xml |
| 제외 범위 | CpadAcptncOpn(별도 문서), CpadRequst·CpadDscndtaPopup(의존 서비스, 별개 프로그램), 결재 공통(com.tyli.cpms.cosy.sanctn, Sanctn_pgm_request.md 예정), 첨부파일 공통(FileService), GenericController/GenericServiceImpl |
| 전환 원칙 | 검수 결과 등록·결재 상신·결재 사후 상태 반영 로직은 유지, 상속으로 생긴 미사용 URL은 제거, 프레임워크·라이브러리만 전환 |
| 전제 조건 | DB 스키마(TB_CPAD_DLBRT_ACPTNC 등) 변경 없음, 결재 모듈의 콜백 규약(TB_COSY_SANCTN_KND.STTUS_CLASS_NM/STTUS_METHOD_NM) 유지 또는 동등 대체 |
| 제약 사항 | 검수 결과 상세 팝업은 메뉴 5개 화면에서 호출되므로 API 계약(입력·응답)을 메뉴 공통으로 고정해야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| RTE | eGovFrame 실행환경 라이브러리 (egovframework.rte.*) |
| 광고심의(DLBRT) | 광고선전물 심의 요청 건. TB_CPAD_DLBRT, 키 ADVRTS_DLBRT_ID |
| 검수(ACPTNC) | 심의 요청 건에 지정된 부서별 검수 결과. TB_CPAD_DLBRT_ACPTNC, PK(ADVRTS_DLBRT_ID, ACPTNC_DEPT_ID) (DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql:L4893~L4914) |
| 검수 상태 COM_021 | 001 작성, 002 회수, 003 진행, 004 반려, 005 완료 (DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_CODE.sql:L185~L189) |
| 결재 상태 COM_011 | 001 작성, 002 회수, 003 진행, 004 반려, 005 완료, 006 승인반려 (INSERT_COMSOL_CODE.sql:L132~L137) |
| 결재 종류 CPW_00109 | "광고선전물심의 검수" 결재. 콜백 CpadAcptncServiceImpl.sanctnAfterCall (DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_BASIS.sql:L31) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 출처: blueit/cpms/.settings/org.eclipse.wst.common.project.facet.core.xml |
| 프레임워크 | eGovFrame(egovframework.rte.*) / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpadAcptncController.java:L6~L8 (javax.annotation.Resource, javax.servlet.http.*) |
| WAS | Tomcat 8.5/9.0 | 내장 Tomcat 또는 외부 WAS | 변경 | |
| 빌드 | Eclipse 동적 웹 프로젝트(pom.xml 없음) | Maven 3.9+/Gradle | 변경 | 라이브러리 버전 미확인 |
| 퍼시스턴스 | MyBatis + mybatis-paginator(PageBounds) | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| 엑셀 | Apache POI XSSF (ExcelUtil) | POI 최신(SXSSF) | 변경 | cosy/util/ExcelUtil.java:L50~L56,L164 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

공통 기준선과 같습니다(WAR 1개, 컨텍스트 경로 확인 필요, WAS 세션). 이 프로그램은 `@SessionAttributes(types=CpadAcptncVO.class)`로 VO를 HTTP 세션에 보관합니다. 출처: CpadAcptncController.java:L28

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpad.acptnc (이 문서 범위) | 광고심의 검수 결과 | 5 (Controller, Service, ServiceImpl, Mapper, VO) | 같은 패키지에 CpadAcptncOpn* 5개 별도 |
| com.tyli.cpms.cpad.requst (의존) | 심의 요청 조회·상태 변경 | CpadRequstService, CpadRequstMapper | view/listRequstChkiem/listDept/updateSttus 호출 |
| com.tyli.cpms.cpad.dscndta (의존) | 확정자료 목록 | CpadDscndtaPopupService | list 호출 |
| com.tyli.cpms.cosy.sanctn (의존) | 결재 | SanctnService(GenericServiceImpl 경유) | 상신·콜백 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | Controller 1 / Service 1 / ServiceImpl 1 / Mapper 1 / VO 1 |
| Controller 수 / URL 수 | 1 / 상속 24 + 추가 1 = 25 | 화면에서 실제 호출 7 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 4 | MyBatis (select 2, update 2) |
| JSP 수 | 4 | cpad/acptnc/CpadAcptnc{List,Regist,View,PopupView}.jsp |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte:egovframework.rte.fdl.cmmn | 미확인 | BaseException, EgovBizException, EgovAbstractServiceImpl | 자체 업무 예외 | - | 대체 | CpadAcptncController.java:L24, CpadAcptncServiceImpl.java:L12~L13 |
| 2 | egovframework.rte:egovframework.rte.psl.dataaccess | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, Map/DTO | Boot 관리 | 대체 | CpadAcptncMapper.java:L5, CpadAcptncServiceImpl.java:L14 |
| 3 | egovframework.rte:egovframework.rte.fdl.idgnr | 미확인 | 결재ID 채번(sanctnIdGnrService) | 결재 모듈 채번 컴포넌트 | - | 대체 | SanctnServiceImpl.java:L34~L35 (간접) |
| 4 | com.github.miemiedev:mybatis-paginator | 미확인 | 목록 페이징·정렬 | PageHelper 또는 자체 페이징 | - | 대체 | GenericController.java:L154,L775~L806 |
| 5 | org.apache.poi:poi-ooxml | 미확인 | 엑셀 다운로드 | POI 최신 | 최신 | 변경 | ExcelUtil.java:L50~L56 |
| 6 | commons-validator (ComDefaultBeanValidator) | 미확인 | 서버 검증 | Bean Validation | Boot 관리 | 대체 | validator/cpad/acptnc/CpadAcptnc.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator (miemiedev) | 미확인 | 유지보수 중단, 정렬 문자열(`sortString`)을 ORDER BY에 반영 | PageHelper 또는 화이트리스트 정렬 | GenericController.java:L798,L805 (정렬 값 검증 여부 확인 필요) |
| commons-validator | 미확인 | javax 기반 | jakarta.validation | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

해당 없음. 이 프로그램이 직접 쓰는 비공개 jar는 없습니다(import 전수 확인: CpadAcptnc*.java).

## 4. 설정 분석

### 4.1 web.xml 분석

공통 기준선과 같습니다. 이 프로그램과 관련된 항목만 적습니다.

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do 입력 태그 치환 → 검수 제목·내용(acptncSj/acptncCn)에 적용 | 출력 이스케이프(React) + 입력 검증으로 대체 | WebContent/WEB-INF/web.xml:L51 |
| Servlet | DispatcherServlet | - | *.do | REST URL `/api/...` | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | URL 권한(DB) | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*` rollback-for=Exception, pointcut `execution(* com.tyli.cpms..*Impl.*(..))` | CpadAcptncServiceImpl 전 메서드 트랜잭션 | @Transactional(rollbackFor=Exception.class) | 변경 | 공통 기준선 |
| context-mapper.xml | MapperConfigurer(basePackage com.tyli.cpms) | CpadAcptncMapper 자동 등록 | @MapperScan | 변경 | 공통 기준선 |
| context-idgen.xml | sanctnIdGnrService (TB_COCM_IDGEN, SANCTN_ID, prefix SI_, 10자리) | 결재 ID 채번 | 결재 모듈의 채번 컴포넌트 | 대체 | src/main/resources/spring/context-idgen.xml:L22~L33 |
| context-properties.xml | sanctnLogicAt = ${Globals.SanctnLogicAt} | 결재 진행·완료 문서 저장 차단 여부 | app.sanctn.logic-enabled | 변경 | src/main/resources/spring/context-properties.xml:L25 |
| context-security.xml | sqlRolesAndUrl (TB_COSY_RSC/MENU_RSC/AUTH_MENU_RSC) | URL 권한 | DB 기반 AuthorizationManager | 변경 | context-security.xml:L106~L134 |
| dispatcher-servlet.xml | jsonView, TilesViewResolver, SimpleMappingExceptionResolver | 응답·예외 | @RestController, @RestControllerAdvice | 변경 | 공통 기준선 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| egovProps/globals.properties | Globals.SanctnLogicAt | N | 결재 진행·완료 문서 재저장 차단 로직 사용 여부. **N이라 차단이 꺼져 있음** (8.2 참조) | application.yml `app.sanctn.logic-enabled` | src/main/resources/egovProps/globals.properties:L86 |
| egovProps/globals.properties | Globals.DbType | oracle | Mapper 경로 | mybatis.mapper-locations | 공통 기준선 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<T,S> (사내, eGov 기반) | 상속 | CpadAcptncController.java:L29 | URL 24개 자동 생성, Tiles 뷰, jsonView | 상속 제거, 화면에서 쓰는 API만 명시 작성 (7.1) | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpadAcptncServiceImpl.java:L17, GenericServiceImpl.java:L27 | CRUD + 첨부·결재 공통 처리 | 일반 @Service, 첨부·결재는 명시 호출 | 중 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애너테이션 | CpadAcptncMapper.java:L5,L7 | Mapper 스캔 | org.apache.ibatis.annotations.Mapper | 하 |
| EgovMap | 파라미터·결과 | CpadAcptncServiceImpl.java:L28 (sanctnAfterCall 인자), Mapper list resultType | 결재 콜백 데이터, 목록 결과 | 콜백 DTO(SanctnResult), 목록 DTO | 하 |
| BaseException / EgovBizException | throws·catch | CpadAcptncController.java:L45,L66,L76 / CpadAcptncServiceImpl.java:L66~L70 | 예외 | 업무 예외 + @RestControllerAdvice | 하 |
| EgovMessageSource (사내 래퍼) | 주입(상속) | CpadAcptncController.java:L71,L81~L101 | 팝업 제목, 엑셀 라벨 | Spring MessageSource | 하 |
| EgovPropertyService | 주입(상속) | SanctnServiceImpl.comSanctn (sanctnLogicAt) | 설정값 | @ConfigurationProperties | 하 |
| EgovIdGnrService | 주입(결재 모듈) | SanctnServiceImpl.java:L34~L35,L89 | 결재 ID 채번 | 결재 모듈 대체 구현 | 중 |
| EgovUserDetailsHelper | 정적 호출(간접) | CommonVO 필드 초기화 → CommonUtil.getUserId/getDeptId (cosy/util/CommonUtil.java:L37~L44,L78~L85) | 세션 사용자·부서 | SecurityContextHolder 기반 유틸, DTO에서 분리 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 결재 | com.tyli.cpms.cosy.sanctn | Y (사내 개발) | 검수 결과 상신(CPW_00109) | 결재 API + 콜백 인터페이스로 재구성 | 10장 |
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y | 검수 결과 첨부(UNITY_ID) | 업로드 API 분리 | 7.5 |
| 공통코드 태그 | ct:comm | Y | 목록 검색조건(CPW_113, COM_021) | 코드 조회 API | CpadAcptncList.jsp:L13,L17,L43 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (15.2) | 발주 기관 표준프레임워크 의무 여부 |
| GenericController 상속 | 유지 / 제거 | 제거 권고 | 상속 URL 24개 중 화면 사용 6개, 실패 URL 다수(7.1) |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 기준선과 같습니다(prod/dev JNDI, local DBCP, Oracle). 이 프로그램 전용 DataSource는 없습니다.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpad/acptnc/CpadAcptncMapper.xml | MyBatis 3 | CpadAcptncMapper (GenericMapper 상속) | 4 | TO_CHAR/TO_DATE, `||` 연결, SYSDATE, CDATA 비교, UPPER LIKE | namespace·resultType 점검 후 유지, 페이징 플러그인 교체 | 하 | src/main/resources/sqlmap/mappers/oracle/cpad/acptnc/CpadAcptncMapper.xml |

SQL id별 상세

| SQL id | 종류 | 대상 테이블 | 주요 조건·특징 | Oracle 종속 | 호출 위치 | 출처 |
|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_CPAD_DLBRT A ⋈ TB_CPAD_DLBRT_ACPTNC ACP, TB_COSY_CODE×3, TB_CPAD_CHKIEM, TB_COSY_PSN_USER_HIST×2, TB_COSY_PSN_DEPT_HIST | `ACP.ACPTNC_DEPT_ID = #{sdeptId}`(로그인 부서), `STAGE_CD_ID NOT IN ('CPW_118_001')`(심의요청 단계 제외), 검색 srchTy(nm/cn/cdpt/cusr)·srchKndCdId·srchAsocDlbrtAt·srchTyCdId·srchSttusCdId·srchBgnde/srchEndde, `ORDER BY A.UPD_DT DESC` | TO_CHAR(TO_DATE(..,'YYYYMMDD')), `||`, CDATA `>=`/`<=` 문자열 비교 | list.do/search.do(페이징), exceldown.do(전체), ajaxList/ajaxListAll/listAll(미사용) | XML:L6~L100 |
| view | select (CpadAcptncVO) | TB_CPAD_DLBRT ⋈ TB_CPAD_DLBRT_ACPTNC, TB_COSY_CODE, TB_COSY_PSN_USER_HIST | `ADVRTS_DLBRT_ID = #{advrtsDlbrtId} AND ACPTNC_DEPT_ID = #{acptncDeptId}` (요청 파라미터) | TO_CHAR | view.do, modify.do, popup/view.do, ajaxView(미사용) | XML:L103~L131 |
| update | update | TB_CPAD_DLBRT_ACPTNC | ACPTNC_DE(REPLACE '-'), ACPTNC_USER_ID/BGNDE, SJ, CN, UNITY_ID, SANCTN_ID, STTUS_CD_ID 모두 요청값; `regType == "Y"`면 RGS_DT/RGS_USER_ID 설정 | SYSDATE | update.do(화면), ajaxUpdate(미사용) | XML:L134~L152 |
| updateSttus | update | TB_CPAD_DLBRT_ACPTNC | STTUS_CD_ID만 변경 | - | CpadAcptncServiceImpl.sanctnAfterCall(결재 콜백), updateSttus.do/ajaxUpdateSttus.do(미사용, 상속) | XML:L155~L160 |

**${} 사용 위치 (SQL Injection 위험)**: 없음. 두 XML을 전수 검색했고 모든 파라미터가 `#{}`입니다. 다만 목록 정렬은 mybatis-paginator가 `sortString`(화면 `orderNm` 컬럼명)을 ORDER BY로 붙이므로 정렬 값 검증 여부를 확인해야 합니다(CpadAcptncList.jsp:L88~L95, GenericController.java:L798,L805, 확인 필요).

GenericMapper에는 있으나 XML에 SQL id가 **없는** 메서드: `duplchk`, `save`, `insert`, `delete`. 이 메서드를 타는 상속 URL은 호출 시 MyBatis BindingException으로 실패합니다(7.1 표 "결과" 열). 출처: GenericMapper.java:L11~L27 대비 CpadAcptncMapper.xml 전체

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut `com.tyli.cpms..*Impl.*(..)` + 클래스 @Transactional | CpadAcptncServiceImpl 전 메서드 (update, sanctnAfterCall) | @Transactional(rollbackFor=Exception.class) | GenericServiceImpl.java:L26 |
| update 처리 단위 | 첨부 저장(fileService.comFile) → 결재ID 채번(getSanctnId) → mapper.update → 결재 저장(comSanctn: TB_COSY_SANCTN, 결재선·공람자 재등록, 1인 결재면 콜백까지) | 한 트랜잭션 | 동일 경계 유지. 결재 저장 실패 시 검수 결과도 롤백되어야 함 | GenericServiceImpl.java:L123~L133, SanctnServiceImpl.java:L104~L204 |
| 결재 콜백 | SanctnService.sanctnProcs → sanctnProcsAfter → 리플렉션으로 CpadAcptncServiceImpl.sanctnAfterCall 호출 | 결재 처리 트랜잭션에 합류 (전파 REQUIRED) | 콜백 인터페이스 호출, 같은 트랜잭션 유지 | SanctnServiceImpl.java:L667~L711 |
| 채번 | EgovTableIdGnrService(blockSize 1) | TB_COCM_IDGEN 별도 커넥션 여부 확인 필요 | 결재 모듈 결정 따름 | context-idgen.xml:L22~L28 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 검수 행 키 | 채번 없음. 심의 요청 저장 시 CpadRequst가 `insertDept`로 부서별 행을 미리 만듦(STTUS 'COM_021_001') | TB_CPAD_DLBRT_ACPTNC | 유지 (CpadRequst 책임) — cpad/requst/CpadRequstMapper.xml:L558~L564 |
| 결재 ID | 상신 시 sanctnId가 비면 `sanctnIdGnrService.getNextStringId()` (SI_ + 10자리) | TB_COCM_IDGEN(SANCTN_ID) | 결재 모듈 채번 컴포넌트 | SanctnServiceImpl.java:L73~L100 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

뷰 경로 규칙: 2-인자 생성자라 `filePath = tilessub/cpad/acptnc`, `fileSuffix = CpadAcptnc`, `urlBase = /cpad/acptnc` (GenericController.java:L69~L75,L906~L936). 권한 등록 열은 TB_COSY_RSC(SECU_AT='Y') 등록 여부입니다(INSERT_CPSOL_MENU.sql:L1026~L1031).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | 권한 등록 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|---|
| CpadAcptncController(상속) | /cpad/acptnc/list.do | GET/POST | String(뷰) | tilessub/cpad/acptnc/CpadAcptncList (페이징 PageBounds) | CPS_020302 메뉴 진입, Regist "목록" | CPS_020302_01 | GET /api/cpad/acptnc?page&size&srch... (JSON) | 변경 | GenericController.java:L143; CpadAcptncRegist.jsp:L71 |
| CpadAcptncController(상속) | /cpad/acptnc/search.do | GET/POST | String(뷰) | 동일 (addReference 초기화 생략) | List "검색", View "목록" | CPS_020302_02 | 위와 통합 | 변경 | CpadAcptncList.jsp:L58, CpadAcptncView.jsp:L102 |
| CpadAcptncController(상속, addViewReference 오버라이드) | /cpad/acptnc/view.do | GET/POST | String(뷰) | tilessub/cpad/acptnc/CpadAcptncView + 모델(cpadRequstVO, clist, dptList, opnList, dscndtaList) | List 행 클릭(작성 외 상태), 저장 후 redirect | CPS_020302_03 | GET /api/cpad/acptnc/{advrtsDlbrtId}/depts/{acptncDeptId} | 변경 | GenericController.java:L203; CpadAcptncController.java:L44~L63; CpadAcptncList.jsp:L126 |
| CpadAcptncController(상속) | /cpad/acptnc/modify.do | GET/POST | String(뷰) | tilessub/cpad/acptnc/CpadAcptncRegist (view + addViewReference) | List 행 클릭(작성 상태), View "수정" | CPS_020302_04 | 위 GET 재사용(프론트 편집 모드) | 변경 | GenericController.java:L246; CpadAcptncList.jsp:L124, CpadAcptncView.jsp:L104 |
| CpadAcptncController(상속) | /cpad/acptnc/update.do | POST(multipart) | ModelAndView(RedirectView) | 성공·실패 모두 `/cpad/acptnc/view.do` redirect + Flash(resultCd, message); 검증 실패 시 Regist 뷰 | Regist "임시저장"(sttusCdId=COM_021_001), "결재상신"(COM_021_003) | **미등록** | PUT /api/cpad/acptnc/{advrtsDlbrtId}/depts/{acptncDeptId} (임시저장) + POST .../submit (상신) | 변경 | GenericController.java:L343~L367; CpadAcptncRegist.jsp:L224~L242 |
| CpadAcptncController(오버라이드) | /cpad/acptnc/exceldown.do | POST | void(Response 직접) | xlsx 15열 (service.list 전체, 페이징 없음) | List "엑셀다운" | CPS_020302_06 | GET /api/cpad/acptnc/excel | 변경 | CpadAcptncController.java:L75~L107; CpadAcptncList.jsp:L67 |
| CpadAcptncController(추가) | /cpad/acptnc/popup/view.do | POST(goPopupPost) | String(뷰) | tilespopup/cpad/acptnc/CpadAcptncPopupView, POPUP_TITLE=cpw.cpad.exmnt.result.info | **5개 메뉴 공통**: IncCpadRequstView "상세" 버튼 (CPS_020302, CPW_020301, CPS_020303, CPS_020304, CPS_020301) | **미등록** | GET /api/cpad/acptnc/{advrtsDlbrtId}/depts/{acptncDeptId}/summary (메뉴 공통) | 변경 | CpadAcptncController.java:L65~L73; IncCpadRequstView.jsp:L85 |

**(B) 상속으로 생기지만 화면에서 쓰지 않는 URL**

| URL | 결과 (소스 기준) | 권한 등록 | TO-BE | 출처 |
|---|---|---|---|---|
| /cpad/acptnc/listAll.do, searchAll.do | 동작(list SQL, 전체) | 미등록 | 제거 | GenericController.java:L174 |
| /cpad/acptnc/regist.do | 빈 VO로 Regist 뷰 표시 (SQL 없음) | 미등록 | 제거 | L228 |
| /cpad/acptnc/save.do | **실패**: XML에 `save` 없음 → BindingException, 실패 Flash 후 view.do redirect. 단, 실패 전에 첨부 저장·결재ID 채번은 수행되고 롤백 대상 | **등록됨(CPS_020302_05)** | 제거, 권한 행 정리 | L273; GenericServiceImpl.java:L95~L107 |
| /cpad/acptnc/insert.do, ajaxInsert.do | 실패(`insert` 없음) | 미등록 | 제거 | L308, L572 |
| /cpad/acptnc/updateSttus.do, ajaxUpdateSttus.do | **동작**: 요청값 sttusCdId로 검수 상태 직접 변경 (결재 우회) | 미등록 | 제거 (8.2) | L378, L642; XML:L155 |
| /cpad/acptnc/delete.do, ajaxDelete.do | 실패(`delete` 없음). 실패 전 fileService.comFile(D)·comSanctn(D, sanctnVriablNm 있을 때 결재 삭제) 수행 후 롤백 | 미등록 | 제거 | L407, L669; GenericServiceImpl.java:L142~L146 |
| /cpad/acptnc/ajaxDuplChk.do | 실패(`duplchk` 없음) | 미등록 | 제거 | L436 |
| /cpad/acptnc/ajaxList.do, ajaxListAll.do | 동작(JSON 목록) | 미등록 | 제거 | L472, L494 |
| /cpad/acptnc/ajaxView.do | 동작(JSON, addViewReference 결과까지 포함) | 미등록 | 제거 | L515 |
| /cpad/acptnc/ajaxSave.do | 실패(`save` 없음) | 미등록 | 제거 | L537 |
| /cpad/acptnc/ajaxUpdate.do | 동작(update.do와 같은 저장·결재 처리, JSON) | 미등록 | 제거 | L607 |
| /cpad/acptnc/exceldownJxls.do | 실패 가능: VO에 getExcelTmplatNm 없음 → 템플릿명 공백 | 미등록 | 제거 | L710~L729 |
| /cpad/acptnc/exceldownJsp.do | 실패: 뷰 `/CpadAcptncExcel`(pathBase 공백) JSP 없음 | 미등록 | 제거 | L739~L755 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpad/acptnc/{동작}.do, 의견은 /cpad/acptnc/opn/* | /api/cpad/acptnc/{advrtsDlbrtId}/depts/{acptncDeptId}, 의견은 하위 리소스 `/opinions` (CpadAcptncOpn 문서와 함께 결정) |
| 요청 파라미터 | @ModelAttribute VO(세션 보관), multipart form | JSON DTO + 첨부는 별도 업로드 API |
| 응답 형식 | Tiles 뷰 + ModelMap, Flash 메시지 | { code, message, data } |
| 오류 응답 | 예외를 로그 후 삼킴(view/modify), Flash 실패 메시지 | HTTP 상태 + ProblemDetail |
| 페이징 | PageBounds(pageNo, pageUnit 기본 20) | page, size, total |
| 날짜 형식 | 'YYYY-MM-DD' 문자열(TO_CHAR), 저장 시 '-' 제거 | ISO-8601 LocalDate |
| 기존 URL 호환 | - | 병행 기간 .do 유지 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 공통 전처리(메뉴 파라미터 등, 상세 확인 필요) | *.do | HandlerInterceptor 또는 필터 | dispatcher-servlet.xml:L40 |
| @InitBinder DISALLOWED_FIELDS = {} | WebDataBinder | 바인딩 차단 필드 없음 → suserId·sdeptId 등 CommonVO 필드도 요청으로 덮어쓸 수 있음 | 이 Controller 전체 | 요청 DTO에서 세션 필드 제거 | CpadAcptncController.java:L110~L115 |
| @SessionAttributes(types=CpadAcptncVO) | 세션 | VO 세션 보관 | 이 Controller 전체 | 제거 (Stateless REST) | CpadAcptncController.java:L28 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| view/modify: EgovBizException·Exception을 StringUtil.exceptionMsg로 로그 후 삼킴 → 빈 화면 | GenericController.java:L208~L216 | 조회 실패는 404/500으로 응답 |
| popup/view.do: try/catch 없이 BaseException 전파 → SimpleMappingExceptionResolver 오류 JSP | CpadAcptncController.java:L66~L73 | @RestControllerAdvice |
| update: 예외 메시지(BIZ-ERROR 접두어)를 Flash로 전달 | GenericController.java:L355~L366 | 업무 예외 코드 체계 |
| sanctnAfterCall: 모든 예외를 BaseException으로 감싸 재던짐 → 결재 처리 전체 롤백 | CpadAcptncServiceImpl.java:L66~L70 | 동일 의미 유지 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 검수 결과 첨부 업로드 | Regist 화면 `/file/fileUpload.do` include, update 시 GenericServiceImpl → fileService.comFile(request, vo, "S")가 `fileVriablNm`(unityId) 기준 저장 | pfileMaxSize·pfileAllowExtsn 공백(공통 기본값 사용, 값 확인 필요) | 업로드 API 분리, 확장자 화이트리스트·용량 명시 (CpadAcptncRegist.jsp:L60~L64, FileServiceImpl.java:L56~L80) |
| 첨부 조회 | View/PopupView `/file/fileList.do` include | - | 파일 목록 API (CpadAcptncView.jsp:L45~L47, CpadAcptncPopupView.jsp:L45) |
| 엑셀 다운로드 | ExcelUtil.excelDownload (POI XSSF), 15열, 파일·시트명 cpw.cpad.acptnc.info, 행 = service.list(vo) 전체 | 행 수 제한 없음 | POI SXSSF 스트리밍, 조회 조건 동일 적용 (CpadAcptncController.java:L75~L107) |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS | 공통 정책 따름 |
| 인증 전달 방식 | 세션 쿠키 유지 또는 JWT (8장) — 목록 조회 범위가 로그인 부서(sdeptId)에 의존하므로 서버에서 인증 주체로부터 부서를 꺼내야 함 |
| CSRF | update/submit에 CSRF 토큰 적용 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 인증 방식 | egov-security 세션, LoginVO | Spring Security 세션/JWT | context-security.xml:L28~L98 |
| 세션 사용자 사용 | CommonVO 필드 초기값 `suserId=CommonUtil.getUserId()`, `suserBgnde`, `sdeptId=CommonUtil.getDeptId()` → list SQL의 `#{sdeptId}`, update SQL의 `#{suserId}` | 서버에서 인증 주체로 설정, 요청 바인딩 금지 | cocm/com/CommonVO.java:L126,L129,L135; XML:L54,L146,L149 |
| 검수자 | 화면 hidden `acptncUserId=${user.userId}`, `acptncUserBgnde` 전송 → 그대로 저장 | 서버에서 로그인 사용자로 설정 | CpadAcptncRegist.jsp:L44~L45; XML:L137~L138 |
| URL 권한 등록 | CPS_020302 메뉴에 list/search/view/modify/save/exceldown 6개만 등록. **update.do, popup/view.do 미등록** | 화면 사용 API 전부 권한 매핑 | INSERT_CPSOL_MENU.sql:L1026~L1031, L2405~L2410 |
| 권한 부여 | CPS_020302(COM_005_003)는 ROLE_ADMIN·ROLE_MANAGE·ROLE_STOPRT(전 사용자)·ROLE_CNFIT·ROLE_COACH·ROLE_INFPT·ROLE_AUDIT·ROLE_MNGMT에 자원 전체 부여 | 역할 매핑 이관 | INSERT_CPSOL_MENU.sql:L3112~L3126, L3131 이하 |
| 미등록 URL 처리 | sqlRolesAndUrl에 없는 URL은 URL 인가 대상이 아님 (인증만 요구되는지 확인 필요) | 기본 거부(deny-by-default) | context-security.xml:L106~L134 |
| 부서 소속 검증 | 없음. view/modify/update/popup은 요청 `acptncDeptId`로 아무 부서 행이나 조회·수정 가능 | 검수부서 = 로그인 부서 검증(팝업 조회는 심의 관련자 허용 규칙 별도) | XML:L123,L130,L151 |
| 상태 기반 수정 차단 | 화면 `calBtn`으로 수정 버튼만 숨김. 서버의 결재 진행·완료 문서 저장 차단(comSanctn)은 `Globals.SanctnLogicAt=N`이라 동작하지 않음 | 서버에서 상태(COM_021_003/005) 검증 | CpadAcptncVO.java:L46~L52; SanctnServiceImpl.java:L116~L124; globals.properties:L86 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 없음. 정렬 문자열(paginator) 검증 여부 확인 필요 (6.2)
- [ ] XSS: HTMLTagFilter 입력 치환에 의존. React 전환 시 출력 이스케이프 원칙 확정. 점검항목 `cf:crlfToBr(...) escapeXml="false"`, `${r.typeDisabled}` 비이스케이프 출력은 CpadRequst 데이터(CpadAcptncRegist.jsp:L109,L111)
- [ ] CSRF: update.do 등 상태 변경 POST에 토큰 없음
- [ ] **바인딩 위조**: DISALLOWED_FIELDS가 빈 배열이라 `sdeptId`를 요청에 넣으면 다른 부서 검수 목록·엑셀이 조회되고, `suserId`를 넣으면 UPD_USER_ID/RGS_USER_ID가 위조됨 (CpadAcptncController.java:L110~L115, XML:L54,L146,L149)
- [ ] **IDOR**: acptncDeptId·advrtsDlbrtId만 알면 다른 부서 검수 결과 조회·수정 가능
- [ ] **결재 우회**: 상속 URL `updateSttus.do`/`ajaxUpdateSttus.do`가 권한 미등록 상태로 동작해 검수 상태를 임의 값(예: COM_021_005)으로 바꿀 수 있음. update.do도 `sttusCdId`를 요청값 그대로 저장
- [ ] **결재 진행 중 재저장**: sanctnLogicAt=N이면 진행 중(COM_011_003) 문서도 update.do로 다시 저장되어 결재선(deleteSanctnCom → insertSanctnUser)이 재구성됨 (SanctnServiceImpl.java:L116~L128,L190~L198)
- [ ] 오류 응답 노출: 실패 메시지에 예외 메시지 일부가 Flash로 노출 (GenericController.java:L359~L363)
- [ ] 첨부 확장자·용량 제한 공백 (7.5)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cpad/acptnc 패키지에서 @Scheduled, Quartz, JobLauncher 검색 결과 없음 |

## 10. 외부 연계

외부 시스템 연계는 없습니다. 사내 결재 모듈(com.tyli.cpms.cosy.sanctn)과 내부 연계만 있습니다.

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 검수 결과 결재 상신 | 사내 결재 모듈 | 송신 | 공통 서비스 호출(리플렉션 기반) | GenericServiceImpl.update → SanctnService.getSanctnId / comSanctn("S") | 이벤트(상신) | 결재 API 명시 호출(sanctnKndId, 제목, 연결 파라미터 DTO) | 아래 흐름 |
| 결재 사후 처리(콜백) | 사내 결재 모듈 | 수신 | TB_COSY_SANCTN_KND의 클래스명·메서드명으로 Bean 조회 후 리플렉션 호출 | SanctnServiceImpl.sanctnProcsAfter → CpadAcptncServiceImpl.sanctnAfterCall(EgovMap) | 결재 처리 시 | `SanctnCallback` 인터페이스 + 결재 종류별 Bean 등록 | |
| 심의 요청 상태 갱신 | CpadRequst(TB_CPAD_DLBRT) | 송신 | Mapper 직접 호출 | cpadRequstMapper.view / updateSttus | 콜백 시 | CpadRequst 서비스 API 호출로 변경 | CpadAcptncServiceImpl.java:L56~L65 |
| 메일 알림 | - | - | - | 이 프로그램은 직접 발송 안 함 (결재 모듈이 결재 상태별 알림 발송) | - | - | SanctnServiceImpl.java:L486~L527 |

**결재 흐름 (소스 추적)**

1. 화면: CpadAcptncRegist.jsp가 `/sanctn/incSanctnLine.do`를 `psanctnKndId=CPW_00109`, `psanctnId=${sanctnId}`, `psanctnSjNm=acptncSj`로 include → hidden `sanctnKndId`, `sanctnSjNm=acptncSj`, `sanctnSttusNm=sanctnSttusCdId`(기본), `sanctnCnncNm=cnncParam`(기본), `sanctnVriablNm=sanctnId`(기본), 결재선 `sanctnUserIdArr[]` 생성. 출처: CpadAcptncRegist.jsp:L16~L20; cosy/sanctn/ParamSanctnVO.java:L17,L26,L29,L32; WEB-INF/jsp/cosy/sanctn/IncSanctnLine.jsp:L7~L12,L54
2. "임시저장"은 sttusCdId=COM_021_001, "결재상신"은 COM_021_003 + `sanctnCheck()` + confirm 후 `/cpad/acptnc/update.do` 전송. 출처: CpadAcptncRegist.jsp:L72~L73,L224~L242
3. GenericServiceImpl.update: ① fileService.comFile ② sanctnService.getSanctnId — sanctnId가 비어 있으면 SI_ 채번 후 VO에 set ③ mapper.update (SANCTN_ID, STTUS_CD_ID 저장) ④ sanctnService.comSanctn("S"). 출처: GenericServiceImpl.java:L123~L133; SanctnServiceImpl.java:L73~L100
4. comSanctn: 제목 = `getAcptncSj()`, 연결 파라미터 = `CpadAcptncVO.getCnncParam()` → `advrtsDlbrtId=..&acptncDeptId=..`, 상신 여부 = `getSanctnSttusCdId()`(boolean, sttusCdId == COM_021_003) → sanctnSave. 출처: SanctnServiceImpl.java:L126~L143; CpadAcptncVO.java:L33~L43
5. sanctnSave: 상신이면 결재 상태 COM_011_003(진행). 결재자가 1명이면 COM_011_005(완료) + 문서번호 채번 + 즉시 sanctnProcsAfter 호출(1인 결재). 임시저장이면 COM_011_001(작성). 결재선·공람자 삭제 후 재등록. 출처: SanctnServiceImpl.java:L164~L204
6. 이후 결재자 승인·반려·회수(결재함 SanctnController) → sanctnProcs가 결재 상태를 정하고 sanctnProcsAfter 호출. 출처: SanctnServiceImpl.java:L305~L483
7. sanctnProcsAfter: 결재 정보의 CNNC_PARAM을 `&`·`=`로 분해해 EgovMap에 넣고, TB_COSY_SANCTN_KND(CPW_00109)의 STTUS_CLASS_NM `CpadAcptncServiceImpl` → Bean명 `cpadAcptncServiceImpl`, STTUS_METHOD_NM `sanctnAfterCall`을 `getDeclaredMethod`로 찾아 호출. 출처: SanctnServiceImpl.java:L667~L711; INSERT_CPSOL_BASIS.sql:L31
8. sanctnAfterCall: 결재 상태 COM_011_001~005 → 검수 상태 COM_021_001~005로 매핑해 `updateSttus`. 완료(COM_021_005)이고 심의 요청의 `ACPTNC_END_AT='Y'`(모든 검수부서 완료)이면 TB_CPAD_DLBRT.STTUS_CD_ID = CPW_120_006(검수완료). 출처: CpadAcptncServiceImpl.java:L27~L65; CpadRequstMapper.xml:L185~L190,L567~L569; INSERT_CPSOL_CODE.sql:L1003

결함 의심: 결재 상태 **COM_011_006(승인반려)** 은 매핑이 없어 `sttusCdId=""`로 updateSttus가 실행되어 검수 상태가 공백(Oracle NULL)이 됩니다. 출처: CpadAcptncServiceImpl.java:L36~L54, SanctnServiceImpl.java:L449 (승인반려가 이 결재 종류에서 실제 발생하는지는 확인 필요)

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg로 로그 후 삼킴 (GenericController 공통) | SLF4J + 예외 전파 |
| 결재 감사 | 결재 의견·이력은 결재 모듈 테이블에 저장 | 유지 |
| 접근 이력 | 검수 결과 조회 이력 없음 | 개인정보 포함 여부 확인 후 결정(확인 필요) |
| 헬스체크·모니터링 | 공통 기준선 | Actuator |

## 12. 빌드·배포·운영 환경

공통 기준선과 같습니다(Eclipse 동적 웹 프로젝트, WAR, pom.xml 없음 → TO-BE Maven/Gradle + 실행 JAR 또는 WAR). 이 프로그램 고유 항목은 없습니다.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 검수 상세 조회(view/modify)는 SQL 6회(검수 view, 심의 요청 view, 점검항목, 검수부서, 의견 목록, 확정자료)를 실행. AS-IS 이하 응답 | 평균 500ms 이내 | API 부하 테스트 |
| NF-002 | 성능 | 엑셀 다운로드는 전체 건을 메모리에 적재(XSSF) → 스트리밍 전환 | 1만 건 OOM 없음 | 대량 데이터 테스트 |
| NF-003 | 정합성 | 결재 콜백 실패 시 결재 처리와 검수 상태가 함께 롤백 | 불일치 0건 | 장애 주입 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | sanctnAfterCall 상태 매핑(001~006), ACPTNC_END_AT 분기 | 분기 100% |
| SQL 결과 비교 | list(검색조건 조합)·view 결과 AS-IS 비교 | 100% 일치 |
| API 비교 | 메뉴 5개 화면에서 검수 상세 팝업 응답 비교 | 데이터 일치 |
| 결재 통합 | 임시저장 → 상신 → 승인/반려/회수/1인결재 시나리오 | 상태 일치 |
| 보안 | 8.2 항목 (sdeptId 위조, 타 부서 수정, updateSttus 우회) | 차단 확인 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet/javax.annotation을 jakarta로 바꾸고 Java 21에서 빌드한다 | 2.1 | TC-ENV-001 | |
| REQ-LIB-001 | mybatis-paginator를 대체 페이징으로 바꾸고 정렬은 허용 컬럼만 받는다 | 3.1, 3.2, 6.2 | TC-LIB-001 | |
| REQ-LIB-002 | 검수 목록 엑셀을 POI 최신(SXSSF)으로 같은 15열·라벨로 생성한다 | 7.5 | TC-LIB-002 | |
| REQ-CFG-001 | 결재 진행·완료 문서 저장 차단 설정(Globals.SanctnLogicAt)의 TO-BE 값을 결정하고 application.yml로 옮긴다 | 4.3, 8.1 | TC-CFG-001 | |
| REQ-EGV-001 | GenericController 상속을 없애고 7.1(A)의 7개 기능만 명시 API로 만든다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EgovAbstractServiceImpl·BaseException·EgovMap 의존을 업무 예외·DTO로 바꾼다 | 5.1 | TC-EGV-002 | |
| REQ-EGV-003 | CommonVO의 세션 사용자 필드 초기화(EgovUserDetailsHelper)를 DTO에서 분리하고 서버에서 인증 주체를 주입한다 | 5.1, 8.1 | TC-EGV-003 | |
| REQ-DAT-001 | CpadAcptncMapper.xml SQL 4개를 이관하고 list·view 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 검수 결과 저장·첨부 저장·결재 저장을 한 트랜잭션으로 처리한다 | 6.3 | TC-DAT-002 | |
| REQ-DAT-003 | 결재 상태 COM_011_006(승인반려)일 때 검수 상태 처리 규칙을 정하고 공백 상태가 저장되지 않게 한다 (※ 정정 2026-12-03: AS-IS 결재 엔진은 승인반려(COM_011_006) 시 업무 콜백을 호출하지 않으므로 현재는 발생하지 않음 — blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L470-L484. TO-BE에서 모든 결재 상태를 콜백·이벤트로 전달하면 위험해지므로 매핑 규칙은 여전히 정해야 함. Sanctn_pgm_request.md 10.2 참조) | 10 (결함 의심) | TC-DAT-003 | |
| REQ-DAT-004 | 모든 검수부서 완료 시 심의 요청 상태를 CPW_120_006으로 바꾸는 규칙을 유지한다 | 10 | TC-DAT-004 | |
| REQ-WEB-001 | 검수 목록·검색 API는 로그인 부서 기준으로 조회하고 AS-IS 검색조건 7종을 지원한다 | 6.2, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 검수 상세 API는 검수 결과·심의 요청·점검항목·검수부서·의견 목록·확정자료를 제공한다 (집계 API 또는 개별 API 병렬 호출 중 결정) | 7.1 view.do | TC-WEB-002 | |
| REQ-WEB-003 | 검수 결과 상세 팝업 API를 메뉴 공통 API로 설계해 CPS_020302·CPW_020301·CPS_020303·CPS_020304·CPS_020301 화면이 같은 계약으로 호출하게 한다 | 공유 현황, 7.1 popup/view.do | TC-WEB-003 | |
| REQ-WEB-004 | 임시저장(PUT)과 결재상신(submit)을 별도 API로 나누고 상태값은 서버가 정한다 | 7.1 update.do, 8.2 | TC-WEB-004 | |
| REQ-WEB-005 | 상속 URL 중 미사용·실패 URL 18개(7.1 B)는 TO-BE에서 만들지 않는다 | 7.1(B) | TC-WEB-005 | |
| REQ-WEB-006 | 검수 의견 API(CpadAcptncOpn)와 URL 계층을 함께 설계해 경로 충돌이 없게 한다 | 공유 현황(교차 참조) | TC-WEB-006 | |
| REQ-SEC-001 | suserId·suserBgnde·sdeptId·acptncUserId는 요청에서 받지 않고 인증 주체에서 설정한다 | 7.3, 8.1, 8.2 | TC-SEC-001 | |
| REQ-SEC-002 | 수정·상신은 로그인 부서가 해당 검수부서일 때만 허용한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 검수 결과 상세 팝업 조회 권한을 메뉴별로 분리한다 (CPS_020302 검수부서, CPW_020301 관리부서, CPS_020303/304/301 의뢰부서 등 허용 규칙 정의) | 공유 현황, 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | update.do·popup/view.do에 해당하는 TO-BE API를 권한 매핑에 등록하고 미등록 URL은 기본 거부한다 | 8.1 | TC-SEC-004 | |
| REQ-SEC-005 | 결재 진행(COM_021_003)·완료(COM_021_005) 상태의 검수 결과는 서버에서 수정을 거부한다 | 8.1, 8.2 | TC-SEC-005 | |
| REQ-SEC-006 | 검수 상태 직접 변경 API(updateSttus)를 외부에 노출하지 않는다 | 7.1(B), 8.2 | TC-SEC-006 | |
| REQ-INT-001 | 결재 콜백을 리플렉션(STTUS_CLASS_NM/STTUS_METHOD_NM) 대신 인터페이스 기반으로 바꾸되 결재 종류 CPW_00109 매핑을 유지한다 | 10 | TC-INT-001 | |
| REQ-INT-002 | 결재 연결 파라미터(advrtsDlbrtId, acptncDeptId) 형식을 결재 모듈과 합의해 유지한다 | 10 | TC-INT-002 | |
| REQ-LOG-001 | 조회 실패를 삼키지 말고 공통 오류 응답으로 반환한다 | 7.4, 11 | TC-LOG-001 | |
| REQ-NF-001 | 검수 상세 조회 응답 500ms 이내 | 13 | TC-NF-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 (팝업)**: `popup/view.do`와 `addViewReference`는 5개 메뉴 화면이 함께 씀. 검수 메뉴용으로 응답 구조·필수 파라미터·권한을 바꾸면 준법심의 및 현황(CPW_020301), 확정자료 등록(CPS_020303), 협회심의필번호 등록(CPS_020304), 심의 요청(CPS_020301)의 "상세" 버튼이 깨짐 | 상 | 중 | 팝업 API 계약 고정, 5개 화면 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 (include)**: 호출 버튼이 공통 include `IncCpadRequstView.jsp`에 있어 include 하나를 고치면 9개 JSP가 함께 바뀜 | 중 | 중 | React 공통 컴포넌트 1개로 전환, 사용처 목록 관리 | |
| RSK-003 | **공유로 인한 변경 영향 (의견)**: 상세 화면의 의견 목록은 CpadAcptncOpnService를 쓰고, 같은 Service를 CpadDlbrtsttus·CpadDscndta·CpadAsoc·CpadRequst Controller도 직접 호출. Opn 쪽 변경이 이 화면과 다른 4개 진입 화면에 동시에 영향 | 중 | 중 | CpadAcptncOpn 문서와 함께 변경 관리 | |
| RSK-004 | **공유로 인한 변경 영향 (결재)**: sanctnAfterCall은 결재 모듈이 TB_COSY_SANCTN_KND 문자열로 찾음. 클래스명·메서드명·Bean명을 바꾸면 결재 완료가 반영되지 않고 결재 처리 전체가 롤백 | 상 | 중 | 기준 데이터 함께 이관, 콜백 인터페이스화 | |
| RSK-005 | 승인반려(COM_011_006) 시 검수 상태 공백 저장 (※ 정정 2026-12-03: AS-IS 결재 엔진은 승인반려(COM_011_006) 시 업무 콜백을 호출하지 않으므로 현재는 발생하지 않음 — blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java:L470-L484. TO-BE에서 모든 결재 상태를 콜백·이벤트로 전달하면 위험해지므로 매핑 규칙은 여전히 정해야 함. Sanctn_pgm_request.md 10.2 참조) | 중 | 확인 필요 | 매핑 규칙 확정(REQ-DAT-003) | |
| RSK-006 | 서버 검증 부재(부서 소속, 상태, 바인딩 위조)를 TO-BE에서 추가하면 AS-IS에서 되던 조작(예: 관리부서의 대리 수정)이 막힘 | 중 | 중 | 업무 담당자와 허용 규칙 확인 | |
| RSK-007 | 등록됐지만 실패하는 `save.do` 권한 행(CPS_020302_05)과 미등록 실사용 URL(update.do, popup/view.do)이 섞여 있어 권한 데이터 이관 시 누락 | 중 | 상 | 권한 매핑을 TO-BE API 기준으로 새로 작성 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | Globals.SanctnLogicAt 운영값과 TO-BE에서 진행 중 결재 문서 재저장 허용 여부 | 4.3, 8.1 | 업무 담당 | | 미결 | |
| 3 | 승인반려(COM_011_006)가 CPW_00109 결재에서 발생하는지, 발생 시 검수 상태 | 10 | 업무 담당 | | 미결 | |
| 4 | 미등록 URL(update.do, popup/view.do)의 AS-IS 실제 인가 동작(인증만 필요한지) | 8.1 | 운영팀 | | 미결 | |
| 5 | 검수 결과 상세 팝업을 볼 수 있는 사용자 범위(메뉴별) | 8.1, REQ-SEC-003 | 업무 담당 | | 미결 | |
| 6 | 첨부 업로드 기본 용량·확장자 값 | 7.5 | 운영팀 | | 미결 | |
| 7 | 매핑서에 없는 CPS_020301(심의 요청) 사용처를 공유 메뉴에 추가할지 | 공유 현황 | 분석 PM | | 미결 | |

## 부록 A. eGovFrame·Spring → Spring Boot 전환 매핑표 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(URL 24개 자동) | @RestController 명시 API 7개 |
| GenericServiceImpl(EgovAbstractServiceImpl) update + 첨부·결재 자동 처리 | @Service에서 FileService·SanctnService 명시 호출 |
| @SessionAttributes(types=CpadAcptncVO) | 제거 (Stateless) |
| ModelAndView/Tiles 뷰, RedirectView + Flash | JSON 응답 |
| PageBounds(mybatis-paginator) | 페이징 DTO |
| EgovMap(sanctnAfterCall 인자) | 결재 콜백 DTO |
| 리플렉션 결재 콜백(getBean + getDeclaredMethod) | 콜백 인터페이스 |
| commons-validator(CpadAcptnc.xml: acptncDe 필수, acptncSj 필수·500byte, acptncCn 4000byte) | Bean Validation(@NotBlank, 바이트 길이 커스텀 검증) |
| javax.* | jakarta.* |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 점검 결과)

- [x] extends GenericController / GenericServiceImpl(EgovAbstractServiceImpl) — 5.1
- [x] egovframework.rte.* import — CpadAcptncController.java:L24, CpadAcptncServiceImpl.java:L12~L14, CpadAcptncMapper.java:L5
- [x] `${` 검색 — Mapper XML 없음 (validator XML의 `${var:maxByte}`는 SQL 아님)
- [x] Oracle 종속 문법 — TO_CHAR/TO_DATE/SYSDATE/`||`
- [x] tx pointcut — *Impl.* 대상
- [x] 뷰 반환 — Tiles 문자열 4종(List/View/Regist/PopupView)
- [x] HttpSession·세션 사용자 — @SessionAttributes, CommonVO 세션 필드
- [x] 배치·연계 — 없음 / 결재 모듈 내부 연계만

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 검수 상세 팝업 API 계약(메뉴 공통) 확정, 사용 화면 5개 목록 고정
2. Mapper XML 4개 SQL 이관, 페이징 교체, SQL 결과 비교
3. 목록·상세·임시저장·상신·엑셀 API 작성, 세션 필드는 서버 주입
4. 결재 모듈과 상신·콜백 인터페이스 합의(CPW_00109), 승인반려 규칙 반영
5. 권한 매핑 재작성(update/popup 포함, updateSttus 등 미사용 URL 제외)
6. 5개 메뉴 화면 회귀 테스트, 결재 시나리오 테스트
