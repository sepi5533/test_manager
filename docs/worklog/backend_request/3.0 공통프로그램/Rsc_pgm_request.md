# Rsc 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.67. URL 권한 리소스(TB_COSY_RSC: 자원ID·자원명·자원패턴(URL)·버튼유형·보안여부·사용여부)를 관리하는 Controller(`/cosy/rsc/*`)입니다. TB_COSY_RSC는 egov-security의 URL 인가 규칙(`sqlRolesAndUrl`)의 원천 데이터이므로, **이 프로그램의 데이터 변경은 시스템 전체 URL 접근 통제를 바로 바꿉니다.** 8장에 "권한 리소스 미등록 URL을 egov-security가 어떻게 처리하는가"에 대한 소스 근거 답을 정리했습니다(다른 요구사항 정의서의 공통 미결 사항).

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_020204 | 시스템 운영 > 메뉴권한 > 자원관리 | 기타(시스템관리 COM_005_001) | 진입(목록·상세·등록·수정·삭제) | `/cosy/rsc/list.do`, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, ajaxDuplChk.do | RscList.jsp:L23, L29, L78 / RscView.jsp:L43-46 / RscRegist.jsp:L76, L79, L101, L106 |
| COM_020203 | 시스템 운영 > 메뉴권한 > 메뉴관리 | 기타(시스템관리 COM_005_001) | 팝업(리소스 다중 선택, incOpenTy=M) | `/cosy/rsc/popup/list.do`, `/cosy/rsc/popup/search.do` | MenuList.jsp:L285-302 → common.js:L2042-2045 `goRrscPopup` / RscPopup.jsp:L31, L179-200 (`opener.fn_setRscPopup`) |
| (매핑서 외) COM_020301 | 시스템 운영 > 결재 > 결재문서관리 | 기타(시스템관리) | 팝업(리소스 단건 선택) | `/cosy/rsc/popup/list.do` | SanctnKndRegist.jsp:L103, L354-357 (연계 리소스 선택) |

출처(메뉴·자원): blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L46-47(메뉴), L240(COM_020203_07 `/cosy/rsc/popup/list.do`), L246-254(COM_020204_01~09), L665-671(COM_020203 매핑), L675-683(COM_020204 매핑), L51·L686-696(COM_020301 매핑: COM_020203_07 없음).

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 항목 | COM_020204 (자원관리) | COM_020203 (메뉴관리 팝업) | COM_020301 (결재문서관리 팝업) | 근거 |
|---|---|---|---|---|
| 진입 URL | list.do (GenericController.list, 20건 페이징) | popup/list.do (`popupList`, 내부에서 super.list 호출) | popup/list.do | RscController.java:L39-46 |
| 선택 모드 | - | `incOpenTy=M` → 체크박스 다중 선택, 기존 선택 목록(`@CommandArray selectedList`)을 우측에 표시 | incOpenTy 없음 → 행 클릭 단건 선택 | MenuList.jsp:L298-301, RscPopup.jsp:L36-61, L131-160, L246-253 |
| 결과 전달 | redirect/view | `opener.fn_setRscPopup(arr)` | `opener.fn_setRscPopup(vo)` (SanctnKndRegist 쪽 콜백은 `if(vo == null){ vo.rscId }`로 조건이 뒤집힌 결함) | RscPopup.jsp:L198-199, SanctnKndRegist.jsp:L354-357 |
| 검색 조건 | srchTy(id/nm/pt) + srchWrd | 동일 | 동일 | RscMapper.xml:L22-30 |
| URL 권한 | _01~_09 (list, search, view, regist, modify, insert, update, delete, ajaxDuplChk) | COM_020203_07(popup/list.do)만. **popup/search.do 미등록** | **COM_020203_07 미매핑** → 결재문서관리 권한만 가진 사용자는 팝업 접근 거부(8.1 규칙 ③) | INSERT_COMSOL_MENU.sql:L240, L246-254, L665-696 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

표기 규칙(REQ-[구분]-[순번], 전환 방식, 우선순위·난이도)은 템플릿 0장을 따릅니다. 출처 약어:

| 약어(파일명) | 전체 경로 |
|---|---|
| RscController.java 외 Java (Service, ServiceImpl, Mapper, VO) | blueit/cpms/src/main/java/com/tyli/cpms/cosy/rsc/ |
| RscMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/rsc/RscMapper.xml |
| Rsc.xml (validator) | blueit/cpms/src/main/resources/validator/cosy/rsc/Rsc.xml |
| Rsc{List,View,Regist,Popup}.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cosy/rsc/ |
| MenuList.jsp / SanctnKndRegist.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cosy/menu/, cosy/sanctn/ |
| common.js | blueit/cpms/WebContent/js/common.js |
| context-security.xml | blueit/cpms/src/main/resources/spring/context-security.xml |
| CustomInterceptor.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java |
| AuthMenuRscMapper.xml / MenuRscMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/auth/, cosy/menu/ |
| INSERT_COMSOL_MENU.sql / CREATE_TB_COSOL.sql | blueit/cpms/DATABASE/COMSOL/20.INSERT/, 10.CREATE_ORACLE/ |
| GenericController.java / GenericServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — RscController (사용 메뉴 2개) / URL 권한 리소스(TB_COSY_RSC) 관리 |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 3.x 계열(egov-security-3.0.xsd) / Spring 3.2 / Spring Security 3.2 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Spring Security 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 4개(목록·상세·등록 + 선택 팝업)를 React 관리 화면·선택 모달로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | RscController(93줄), RscService(7), RscServiceImpl(38), RscMapper(10), RscVO(75), RscMapper.xml(88줄, SQL 6개), Rsc.xml validator, JSP 4개(492줄), 그리고 TB_COSY_RSC를 소비하는 URL 인가 구성(context-security.xml `sqlRolesAndUrl`) 분석 |
| 제외 범위 | 메뉴관리(MenuController), 권한그룹·권한메뉴·권한메뉴리소스(AuthController 계열) — 의존 관계만 |
| 전환 원칙 | TB_COSY_RSC 기반 DB 인가 모델을 유지할지, Spring Security `AuthorizationManager`로 재구성할지 결정(5.3, 8장). 어느 쪽이든 **기본 거부(deny-by-default)** 로 바꾼다 |
| 전제 조건 | TB_COSY_RSC / TB_COSY_MENU_RSC / TB_COSY_AUTH_MENU_RSC 스키마 변경 없음 |
| 제약 사항 | 리소스 데이터 변경이 즉시 인가 규칙에 반영되어야 함(AS-IS reload 동작 유지), 다중 WAS 동기화 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 자원(RSC) | TB_COSY_RSC. PK RSC_ID. RSC_PTTRN(URL 정규식 원문), SECU_AT(보안여부), USE_AT(사용여부), BTN_TY_CD_ID(버튼유형, COM_020) (CREATE_TB_COSOL.sql:L681-707) |
| 메뉴자원 / 권한메뉴자원 | TB_COSY_MENU_RSC(메뉴↔자원), TB_COSY_AUTH_MENU_RSC(권한·메뉴↔자원) |
| sqlRolesAndUrl | egov-security가 기동 시 읽는 "URL 정규식 → 권한" 목록 SQL (context-security.xml:L106-134) |
| reload | `EgovReloadableFilterInvocationSecurityMetadataSource.reload()` — 인가 규칙 맵을 DB에서 다시 읽음 |

## 2. AS-IS 시스템 현황

공통 기준선(실행 환경, web.xml, dispatcher-servlet.xml)을 따릅니다. 이 프로그램 고유 사항만 적습니다.

| 항목 | 내용 | 출처 |
|---|---|---|
| 세션 사용 | `@SessionAttributes(types=RscVO.class)` — view/modify 후 VO가 세션에 남아 insert/update/delete에 재사용 | RscController.java:L29 |
| 보안 메타데이터 주입 | `@Resource EgovReloadableFilterInvocationSecurityMetadataSource databaseSecurityMetadataSource` | RscController.java:L25, L32-33 |
| 소스 규모 | Java 5개 223줄 / 오버라이드 3개(insert, update, delete) + 추가 매핑 1개(popup/list·search) / SQL 6개(select 3, insert 1, update 1, delete 1) / JSP 4개 | |
| 연관 Mapper | RscServiceImpl이 AuthMenuRscMapper, MenuRscMapper를 주입해 삭제 시 연쇄 삭제 | RscServiceImpl.java:L11-13, L23-27, L30-36 |

## 3. 의존성·라이브러리 분석

공통 기준선과 같음(eGov RTE, Spring Security 3.2, mybatis-paginator, commons-validator). 고유: `egovframework.rte.fdl.security`(EgovReloadableFilterInvocationSecurityMetadataSource, egov-security 스키마). WEB-INF/lib가 저장소에 없어 egov-security 정확한 버전은 확인 필요(15.2 미결 1).

## 4. 설정 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-security.xml | `security:http pattern=... security="none"` 8개(/images, /js, /css, /html, /resource, /environment.do, /WEB-INF/jsp/**) | 정적 자원 보안 제외 | `WebSecurityCustomizer.ignoring()` 또는 permitAll | 변경 | L18-25 |
| context-security.xml | `egov-security:config` — loginUrl, accessDeniedUrl=/sec/ram/accessDenied.do, jdbcUsersByUsernameQuery, jdbcAuthoritiesByUsernameQuery(위임 반영), **requestMatcherType="regex"**, hash="plaintext", concurrentMaxSessons=999 | 인증·인가 공통 | SecurityFilterChain Java Config | 변경 | L28-98 |
| context-security.xml | `egov-security:secured-object-config` — sqlHierarchicalRoles(`'' child, ROLE_ADMIN parent`), **sqlRolesAndUrl** | URL→권한 규칙 원천 | DB 기반 `AuthorizationManager<RequestAuthorizationContext>` | 변경 | L102-135 |
| context-security.xml | `egov-security:initializer supportMethod="false" supportPointcut="false"` | 메서드·포인트컷 보안 미사용 | - | 제거 | L138 |
| dispatcher-servlet.xml | CustomInterceptor(로그인 확인·시스템 로그) | 2차 로그인 확인 | Security 필터로 일원화 | 대체 | WebContent/WEB-INF/config/dispatcher-servlet.xml:L37, L56-63 |
| validator | Rsc.xml form `rscVO`: rscId, rscNm, rscPttrn, secuAt, useAt required | 입력 검증 | Bean Validation | 대체 | Rsc.xml:L8-22 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController | 상속 | RscController.java:L30 | 상속 URL + 오버라이드 | 상속 제거, REST Controller | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | RscServiceImpl.java:L17 | 공통 CRUD | 일반 @Service | 하 |
| **EgovReloadableFilterInvocationSecurityMetadataSource** | 주입·reload() 호출 | RscController.java:L33, L52, L65, L78 (동일 패턴: AuthController.java:L52·65·78, AuthMenuController.java:L35·48, AuthMenuRscController.java:L35, MenuController.java:L61·74·87) | 인가 규칙 캐시 갱신 | 자체 `RscAuthorizationRuleCache.refresh()` + 다중 노드 이벤트 전파 | 상 |
| egov-security:config / secured-object-config | XML 스키마 | context-security.xml:L28-135 | 인증·인가 자동 구성 | Spring Security 7 Java Config | 상 |
| egovframework @Mapper / EgovMap | 어노테이션·반환 | RscMapper.java:L5-8, RscMapper.xml:L5 | MyBatis | @Mapper, DTO | 하 |
| BaseException / EgovBizException | throws/catch | RscController.java:L54-57 등 | 예외 래핑 | 업무 예외 | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 권한관리(egov-security DB 인가) | egovframework.rte.fdl.security | Y (SQL 전면 커스텀) | 시스템 전체 | Spring Security DB 인가 재구성 | 8장 |
| 첨부·결재 | GenericServiceImpl 경유 | - | 해당 없음 (sanctnVriablNm·파일 파라미터 미전송) | - | |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| URL 인가 모델 | ① TB_COSY_RSC 정규식 모델 유지(AuthorizationManager로 이식) ② 코드 기반 권한(@PreAuthorize)+메뉴 권한 테이블 ③ 혼합 | (미결) | React 전환으로 URL 체계가 `/api/**`로 바뀌므로 RSC_PTTRN 전면 재등록 필요 — 15.2 미결 2 |
| 미매칭 요청 정책 | AS-IS 허용(8.1) → TO-BE 기본 거부 | 기본 거부(권고) | REQ-SEC-001 |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 dataSource 1개(공통 기준선). egov-security도 같은 `dataSource`로 sqlRolesAndUrl을 실행(context-security.xml:L34).

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cosy/rsc/RscMapper.xml | MyBatis | RscMapper | 6 | SYSDATE, `'%'\|\|...\|\|'%'` | 이관 | 하 | L1-88 |
| context-security.xml (sqlRolesAndUrl, 인라인 SQL) | JDBC(egov) | SecuredObjectDAO(egov 내부) | 1 (+계층 1) | `\|\|`, NVL2, UNION ALL, 정렬 의존 | Java 인가 로더로 이식 | 상 | L103-134 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_COSY_RSC, TB_COSY_CODE | list/search.do(COM_020204), popup/list·search.do(COM_020203·COM_020301) | srchTy(id/nm/pt), srchWrd | `\|\|` LIKE | 없음 | ORDER BY 없음(페이징 결과 순서 비결정) | L5-31 |
| view | select (VO) | 동일 | view.do, modify.do | rscId | - | 없음 | | L33-51 |
| duplchk | select int | TB_COSY_RSC | ajaxDuplChk.do | rscId | - | 없음 | | L53-55 |
| insert | insert | TB_COSY_RSC | insert.do | 입력 필드, suserId | SYSDATE | 없음 | RSC_PTTRN 형식 검증 없음(정규식 오류 시 reload 실패 가능, 확인 필요) | L57-66 |
| update | update | TB_COSY_RSC | update.do | 입력 필드, suserId, rscId | SYSDATE | 없음 | | L68-81 |
| delete | delete | TB_COSY_RSC | delete.do (RscServiceImpl에서 map으로 호출) | rscId | - | 없음 | | L83-86 |
| (외부) AuthMenuRscMapper.delete | delete | TB_COSY_AUTH_MENU_RSC | RscServiceImpl.delete | rscId | - | 없음 | 조건 모두 비면 별도 분기(L66) | AuthMenuRscMapper.xml:L54-66 |
| (외부) **MenuRscMapper.delete** | delete | TB_COSY_MENU_RSC | RscServiceImpl.delete | rscId | - | 없음 | **menuId·rscId가 모두 비면 WHERE 없는 전체 삭제** (trim 안 if 2개뿐) | MenuRscMapper.xml:L27-37 |
| (보안) sqlRolesAndUrl | select | TB_COSY_RSC, MENU_RSC, MENU, AUTH_MENU, AUTH, AUTH_MENU_RSC | 기동 시·reload() 시 | - | `RSC_PTTRN\|\|'.*'`, `NVL2(MENU_PARAM, '\'\|\|MENU_PARAM, '')` | 없음 | 8.1 상세 | context-security.xml:L106-134 |

- XML에 없는 GenericMapper id: save, updateSttus → save.do/ajaxSave.do/updateSttus.do/ajaxUpdateSttus.do 호출 시 MyBatis BindingException(예외는 GenericController에서 삼킴).
- `${}` 0건.

### 6.3 트랜잭션

GenericServiceImpl 클래스 레벨 `@Transactional` + `execution(* com.tyli.cpms..*Impl.*(..))` AOP. delete는 AUTH_MENU_RSC → MENU_RSC → RSC 3개 DELETE가 한 트랜잭션(RscServiceImpl.java:L130-137). **reload()는 Controller에서 서비스 트랜잭션 커밋 후 호출**되므로 새 규칙이 반영됨(RscController.java:L51-52). 단, super.insert 등이 예외를 내부에서 삼키므로 저장 실패 시에도 reload는 실행됨(무해).

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| RSC_ID | 화면 입력(관례: `{메뉴ID}_{순번}`), ajaxDuplChk로 중복 확인 | TB_COSY_RSC | 유지 + 서버 측 중복 검사(PK 위반 메시지 처리) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cosy/rsc/*")` (RscController.java:L28). 생성자에 jsp 경로 미지정 → 뷰 `tilessub/cosy/rsc/Rsc{List,View,Regist}`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cosy/rsc/list.do, search.do | POST(goAction) | String(뷰) | RscList (20건 페이징) | 메뉴 진입, RscList.jsp:L23, RscRegist.jsp:L76, RscView.jsp:L43 (COM_020204) | GET /api/security/resources?type&keyword&page | 변경 | GenericController.java:L143-164 |
| 추가 popupList | /cosy/rsc/popup/list.do, popup/search.do | POST(goPopupPost) | String(뷰) | `tilespopup/cosy/rsc/RscPopup`, 모델 incOpenTy, selectedList(@CommandArray), POPUP_TITLE | common.js:L2042-2045 ← MenuList.jsp:L302(COM_020203), SanctnKndRegist.jsp:L103(COM_020301); RscPopup.jsp:L31 | 위 목록 API 재사용 | 변경 | RscController.java:L39-46 |
| 상속 view | /cosy/rsc/view.do | POST | String(뷰) | RscView | RscList.jsp:L78 | GET /api/security/resources/{rscId} | 변경 | GenericController.java:L203-218 |
| 상속 regist / modify | /cosy/rsc/regist.do, modify.do | POST | String(뷰) | RscRegist (registFlag = rscId 유무) | RscList.jsp:L29, RscView.jsp:L44-45 | (React 폼) | 제거 | GenericController.java:L228-261, RscRegist.jsp:L7-10 |
| **오버라이드** insert / update | /cosy/rsc/insert.do, update.do | POST | RedirectView → view.do | 검증(Rsc.xml) → DML → **reload()** | RscRegist.jsp:L101 (`/cosy/rsc/${registFlag}.do`) | POST / PUT /api/security/resources[/{rscId}] + 규칙 캐시 갱신 | 변경 | RscController.java:L48-72 |
| **오버라이드** delete | /cosy/rsc/delete.do | POST(goDelete) | RedirectView → list.do | AUTH_MENU_RSC·MENU_RSC·RSC 삭제 → reload() | RscRegist.jsp:L79, RscView.jsp:L46 | DELETE /api/security/resources/{rscId} | 변경 | RscController.java:L74-85, RscServiceImpl.java:L130-137 |
| 상속 ajaxDuplChk | /cosy/rsc/ajaxDuplChk.do | POST | jsonView | {resultCd, message} | RscRegist.jsp:L106 | GET /api/security/resources/{rscId}/exists | 변경 | GenericController.java:L436-462 |

**(B) 추가 매핑**: popup/list.do·popup/search.do(위 표).

**(C) 상속만 된 URL(화면 미사용)**: listAll/searchAll, ajaxList/ajaxListAll/ajaxView(동작), **ajaxInsert/ajaxUpdate/ajaxDelete(동작하지만 reload를 호출하지 않음 → DB와 인가 규칙 불일치 유발)**, save/ajaxSave/updateSttus/ajaxUpdateSttus(SQL 없음 → 실패), exceldown 계열. 모두 TB_COSY_RSC 미등록(8.1 규칙 ① → 인가 검사 없음).

### 7.2 API 설계 원칙

공통 원칙(REST, JSON, 공통 응답, ProblemDetail) 따름. 고유: 리소스 패턴 저장 API는 **정규식 컴파일 검증**을 서버에서 수행하고, 저장 성공 응답 후 규칙 캐시 갱신 결과(성공/실패)를 함께 반환.

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | `@CommandArray ArrayList<RscVO> selectedList` — 팝업에 기존 선택 목록 전달 | popup/list.do | JSON 배열 요청 바디 | RscController.java:L40, dispatcher-servlet.xml:L32 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | 차단 필드 없음 → suserId, secuAt, useAt 등 임의 바인딩 | 전체 | DTO 화이트리스트 | RscController.java:L87-92 |
| CustomInterceptor | Interceptor | 로그인 확인(미인증이면 /login.do forward), 시스템 로그 | *.do | Security로 일원화 | CustomInterceptor.java:L169-217 |

### 7.4 예외 처리

공통(예외 삼킴 + FlashAttribute 메시지). 오버라이드 3개는 BaseException으로 재포장하지만 super가 이미 예외를 삼키므로 실질 효과 없음(RscController.java:L50-58).

### 7.5 파일 업로드·다운로드·엑셀

해당 없음(Rsc JSP·Controller에 파일·엑셀 호출 없음, exceldown 계열은 상속만 됨).

### 7.6 CORS·세션 (React 연계)

팝업 + `opener.fn_setRscPopup` 콜백 → React 선택 모달(onSelect). 세션 VO(@SessionAttributes) 제거. 다중 선택 팝업의 "이미 선택된 목록"은 클라이언트 상태로 관리.

## 8. 보안·인증·권한

### 8.1 egov-security URL 인가 동작 — 소스 근거 정리 (공통 미결 사항 답변)

다른 정의서들이 공통으로 남긴 "권한 리소스(TB_COSY_RSC) 미등록 URL을 egov-security가 어떻게 처리하는지"를 아래와 같이 정리합니다. **프로젝트 소스로 확인한 사실**과 **egov RTE/Spring Security 3.2 라이브러리 동작(WEB-INF/lib 미보유로 공개 소스 기준, 런타임 검증 필요)** 을 구분해 적습니다.

**① 인가 규칙 맵을 만드는 방법 (프로젝트 소스 사실)**

| 항목 | 내용 | 출처 |
|---|---|---|
| 규칙 원천 | `sqlRolesAndUrl` 1개 SQL. 결과 컬럼 `url`(정규식), `authority` | context-security.xml:L106-134 |
| 1번 블록 (보안 자원 기본 거부) | `SELECT RSC_PTTRN, RSC_PTTRN\|\|'.*' url, 'ROLE_' authority FROM TB_COSY_RSC WHERE SECU_AT='Y'` — **USE_AT 조건 없음** | L109-111 |
| 2번 블록 (메뉴 권한별 허용) | RSC ⨝ MENU_RSC ⨝ MENU ⨝ AUTH_MENU ⨝ AUTH ⨝ AUTH_MENU_RSC, `url = RSC_PTTRN \|\| NVL2(MENU_PARAM, '\'\|\|MENU_PARAM, '')`, authority = AUTH_ID. 조건 RSC.USE_AT='Y', RSC.SECU_AT='Y', MENU.USE_AT='Y', AUTH.USE_AT='Y', AUTH_MENU_RSC.USE_AT='Y'. `GROUP BY RSC_PTTRN, MENU_PARAM, AUTH_ID` | L113-132 |
| 정렬 | `ORDER BY pttrn, url\|\|authority desc` + 주석 "sqlRolesAndUrl 반드시 URL로 ORDER BY 해야됨" | L101, L134 |
| 매처 | `requestMatcherType="regex"` → 각 url을 정규식 RequestMatcher로 등록 | L93 |
| 권한 계층 | `'' child, 'ROLE_ADMIN' parent` 1행 → 실질 계층 없음(ROLE_ADMIN도 'ROLE_'를 얻지 못함) | L103-105 |
| MENU_PARAM 예 | `'?srchJobSeCdId=CPW_301_003'`, `'?boardId=COM_00001'` | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql (CPW_040102 등), DATABASE/ETC/10.INSERT/00.INSERT_DEV_MENU.sql:L27-28 |
| 화면의 요청 형태 | `goAction`은 폼 POST이며 세션의 `selectedMenuParam`(=MENU_PARAM)을 action URL 뒤에 붙임 → 메뉴 파라미터가 있는 메뉴만 쿼리스트링이 생김. `goAjax`/`goPopupPost`는 쿼리스트링 없이 POST | common.js:L448-482, L546-555, L1427-1475 |

**② 요청 1건의 판정 순서 (라이브러리 동작, 공개 소스 기준)**

1. `EgovReloadableFilterInvocationSecurityMetadataSource.getAttributes()`가 위 정렬 순서(LinkedHashMap)대로 매처를 돌며 **처음 일치한 규칙의 권한 목록**을 반환. 같은 url이 연속된 행은 권한 목록 하나로 합쳐짐(정렬 필수 주석의 이유).
2. Spring Security 3.2 `RegexRequestMatcher`는 **servletPath + pathInfo + ("?" + queryString)** 전체에 대해 `Pattern.matcher(url).matches()`(전체 일치, 대소문자 구분)로 판정. 즉 **쿼리스트링이 매칭 대상에 포함**됨. POST 바디 파라미터는 포함되지 않음.
3. 일치 규칙이 있으면 AccessDecisionManager(RoleVoter 계열)가 사용자 권한과 비교. `ROLE_`도 접두어가 `ROLE_`라 RoleVoter가 판정하고, 이 권한을 가진 사용자가 없으므로 **거부**(accessDeniedUrl /sec/ram/accessDenied.do).
4. **일치 규칙이 없으면(null) `AbstractSecurityInterceptor`는 "public invocation"으로 보고 인가 검사를 하지 않고 통과**시킴(rejectPublicInvocations 기본 false. egov 설정에서 이를 켜는 항목 없음 — context-security.xml 전체에 해당 설정 없음).

**③ 결과적으로 URL별 판정 (답)**

| 경우 | 판정 | 근거 |
|---|---|---|
| **TB_COSY_RSC 미등록 URL** (예: 상속 ajaxDelete.do, ajaxListAll.do, popup/search.do 등) | **security 필터 단계에서 인가 검사 없이 통과.** 익명 사용자도 필터는 통과하며, 그 뒤 CustomInterceptor가 `EgovUserDetailsHelper.isAuthenticated()`가 false면 `/login.do`로 forward. 즉 **"로그인만 하면 누구나 호출 가능"** | ② 4, CustomInterceptor.java:L188-212 |
| SECU_AT='N' 자원 (예: COM_010301_11 `/cosy/restde/ajaxListAll.do`, `/excel/upload.do`, `/excel/ajaxUploadSave.do` 등 60건) | 두 블록 모두 `SECU_AT='Y'` 조건으로 제외 → **미등록과 동일(로그인만 확인)** | context-security.xml:L111, L128; INSERT 스크립트 전체 1,456건 중 60건 |
| SECU_AT='Y', 메뉴·권한 매핑 있음, 요청 URL이 매핑 url과 **정확히 일치** | 해당 AUTH_ID 보유자만 허용(여러 권한이면 OR) | ① 2번 블록 |
| SECU_AT='Y', 요청 URL에 **추가 쿼리스트링**이 붙음 (예: `/cosy/rsc/list.do?x=1`, `?language=en`), 또는 메뉴 파라미터가 다름 | 2번 블록(접미사 없는 정확 일치)과 불일치 → 1번 블록 `RSC_PTTRN.*` / `ROLE_`에 걸려 **전원 거부** | ① 1번 블록, ② 2·3 |
| SECU_AT='Y'인데 어떤 메뉴에도 매핑되지 않았거나, 매핑 메뉴·권한이 USE_AT='N' | 1번 블록만 남아 **전원 거부** (ROLE_ADMIN 포함) | ① 1·2번 블록 조건 |
| SECU_AT='Y', **USE_AT='N'** 자원 | 2번 블록 제외, 1번 블록은 USE_AT 조건이 없어 남음 → **전원 거부**. 즉 USE_AT='N'은 "보호 해제"가 아니라 "차단" | L109-111, L127 |
| 정렬 효과 | 같은 pttrn 안에서 `url\|\|authority` 내림차순: `\`(0x5C, 메뉴 파라미터 규칙) > `R`(0x52, 정확 일치 규칙) > `.`(0x2E, `.*` 거부 규칙) 순 → 허용 규칙이 거부 규칙보다 먼저 평가됨. **DB 정렬이 BINARY일 때만 성립**(NLS_SORT가 언어 정렬이면 순서가 바뀔 수 있음, 확인 필요) | L134 |
| 정규식 이스케이프 | RSC_PTTRN의 `.`은 이스케이프되지 않아 "임의 1문자"로 해석(예: `/cosy/rsc/list.do`는 `/cosy/rsc/listXdo`와도 일치). 현재 데이터에 `? * + ( \|` 등 다른 메타문자를 쓴 RSC_PTTRN은 없음(INSERT 스크립트 grep 0건) | INSERT_COMSOL_MENU.sql 등 |
| 접두 중첩 | 1번 블록 `.*` 때문에 pttrn A가 pttrn B의 접두어이면 A의 거부 규칙이 B URL에도 일치할 수 있음. 정렬상 A가 먼저 오므로 B의 허용 규칙보다 먼저 평가되어 B가 거부될 수 있음(현재 데이터에서 실제 충돌 여부 확인 필요) | ② 1 |

**④ 캐시 갱신 시점 (프로젝트 소스 사실 + 라이브러리 동작)**

| 시점 | 내용 | 출처 |
|---|---|---|
| 애플리케이션 기동 | egov-security가 sqlRolesAndUrl을 실행해 메모리 맵 생성(라이브러리 동작) | context-security.xml:L102-135 |
| 자원 등록·수정·삭제 | RscController insert/update/delete 오버라이드에서 `reload()` | RscController.java:L52, L65, L78 |
| 메뉴·권한 변경 | MenuController(L61, L74, L87), AuthController(L52, L65, L78), AuthMenuController(L35, L48), AuthMenuRscController(L35)에서 `reload()` | 각 Controller |
| **갱신되지 않는 경우** | (a) 상속 ajaxInsert/ajaxUpdate/ajaxDelete 경유 변경, (b) DB 직접 수정·SQL 스크립트 배포 → **WAS 재기동 전까지 반영 안 됨**, (c) **다중 WAS 환경에서 다른 노드는 reload되지 않음**(노드 간 전파 코드 없음) | RscController.java 전체, 프로젝트 내 reload 호출 위치 grep 결과 |

**⑤ 보충: 로그인 확인 단계의 결함 (프로젝트 소스 사실)**

- CustomInterceptor.preHandle은 미인증 시 `/login.do`로 forward한 뒤 **return true**를 그대로 반환합니다(CustomInterceptor.java:L196-198, L216). 따라서 미등록 URL에 익명 요청이 오면 로그인 화면으로 forward된 뒤에도 **Controller 메서드가 실행될 수 있습니다**(응답 커밋 후 실행, 부작용 발생 가능). 런타임 검증 필요.
- `noneSecureUrl`(login, logout, expired, **ajaxExecut**, environment 등 16개)은 URL 마지막 세그먼트 이름만으로 로그인 확인을 건너뜁니다(L40, L188-189). 예: `/cosy/batch/ajaxExecut.do`, `/cosy/intrfc/ajaxExecut.do`는 TB_COSY_RSC 미등록이면서 로그인 확인도 생략 → **익명 호출 가능**(BatchResult_pgm_request.md 8.1 참조).

### 8.2 이 프로그램의 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 자원 | COM_020204_01~09 (list, search, view, regist, modify, insert, update, delete, ajaxDuplChk) | 사용 API만 등록 | INSERT_COMSOL_MENU.sql:L246-254 |
| 메뉴별 | COM_020204: _01~_09 / COM_020203: _07(popup/list.do) | REQ-SEC-003 | L665-683 |
| 미등록 URL | popup/search.do(팝업 검색), ajaxInsert/ajaxUpdate/ajaxDelete/ajaxView/ajaxList 등 상속 URL → 로그인 사용자 누구나 호출 가능(8.1 ③). **ajaxDelete.do로 자원 삭제 시 AUTH_MENU_RSC·MENU_RSC 연쇄 삭제 후 reload 없음** | 상속 URL 제거, 모든 API 명시 권한 | RscServiceImpl.java:L130-137 |
| **전체 메뉴자원 삭제 위험** | delete 시 rscId가 빈 값이면 `MenuRscMapper.delete`가 WHERE 없이 TB_COSY_MENU_RSC 전체 삭제(AuthMenuRsc는 L66 분기로 방어). rscId는 세션 VO 또는 요청 파라미터에서 오며, 세션 VO 없이 ajaxDelete.do/delete.do를 rscId 없이 호출하면 발생 가능(확인 필요) | 서버에서 rscId 필수 검증, 조건 없는 DELETE 금지 | MenuRscMapper.xml:L27-37, RscServiceImpl.java:L132-135 |
| 감사 위조 | DISALLOWED_FIELDS 빈 배열 → `suserId` 파라미터로 RGS_USER_ID/UPD_USER_ID 위조 가능 | 서버 세션 사용자 | RscMapper.xml:L64, L78 |
| 입력 검증 | Rsc.xml로 필수값만. RSC_PTTRN 정규식 유효성 검증 없음 | 정규식 컴파일 검증, 중복 패턴 경고 | Rsc.xml:L9-22 |

### 8.3 보안 취약점 점검

- [x] SQL Injection: RscMapper.xml `${}` 0건
- [ ] **인가 기본 정책: 미등록·SECU_AT='N' URL 허용(8.1 ③)** → TO-BE 기본 거부
- [ ] 쿼리스트링 포함 매칭으로 정상 요청이 거부되거나, 정렬(NLS_SORT)에 따라 규칙 평가 순서가 바뀌는 문제
- [ ] 로그인 미확인 시 forward 후 핸들러 실행(8.1 ⑤)
- [ ] 전체 메뉴자원 삭제 위험(8.2)
- [ ] XSS: RscPopup·RscList는 `<c:out>` 사용(RscPopup.jsp:L97, L152-154) — 양호
- [ ] 비밀번호 hash="plaintext"(context-security.xml:L94) — 인증 쪽 공통 과제(공통 문서)

## 9. 배치·스케줄러

해당 없음(rsc 패키지 org.quartz/@Scheduled 0건).

## 10. 외부 연계

해당 없음. 결재 모듈은 GenericServiceImpl.insert/update에서 호출되지만 `sanctnVriablNm` 미전송으로 무동작.

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 시스템 로그 | CustomInterceptor가 list/search/view/insert/update/delete.do를 TB_COSY_LOG에 기록(COM_004_001~005). popup/list.do도 `list.do`로 끝나 기록 | 권한 리소스 변경은 **보안 감사 로그**(변경 전·후 RSC_PTTRN, SECU_AT, USE_AT)로 별도 기록 (REQ-LOG-001) |
| reload 실패 | 예외를 BaseException으로 던지나 화면은 이미 저장 성공 메시지 Flash 설정 후 | 갱신 실패 시 알림·재시도 |

## 12. 빌드·배포·운영 환경

공통 기준선. 고유: 다중 WAS 운영 시 인가 규칙 캐시 동기화 방식(재기동/이벤트 브로드캐스트) 결정 필요(15.2 미결 3).

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 보안 | 인가 규칙이 없는 API 요청은 거부 | 미등록 URL 200 응답 0건 | 전 URL 크롤링 테스트 |
| NF-002 | 정합성 | 자원·메뉴·권한 변경 후 모든 노드에 규칙 반영 | 5초 이내 | 다중 노드 테스트 |
| NF-003 | 성능 | 규칙 1,500건 이상에서 요청당 인가 판정 | 1ms 이하 | 마이크로 벤치마크 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | list/view/duplchk/insert/update/delete, 연쇄 삭제 | 일치 |
| 인가 회귀 | AS-IS sqlRolesAndUrl 결과(약 1,400행)를 덤프해 TO-BE 규칙과 비교: 메뉴별 허용 URL 집합이 같아야 함 | 차이 0 (의도된 기본 거부 제외) |
| 메뉴별 | COM_020204: 자원 CRUD / COM_020203: 팝업 선택 후 메뉴에 반영 / COM_020301: 팝업 접근 가능 여부(AS-IS는 거부) | 권한 매트릭스 |
| 경계 | 쿼리스트링 추가 요청, USE_AT='N' 자원, 메뉴 미매핑 자원 | 8.1 ③ 표대로 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-SEC-001 | TO-BE 인가는 기본 거부로 구성한다. 규칙이 없는 API·SECU_AT='N' 자원은 명시적 permitAll 목록에 있을 때만 허용한다 | 8.1 ③ | TC-SEC-001 | |
| REQ-SEC-002 | 인가 매칭은 경로(메서드 포함) 기준으로 하고 쿼리스트링에 의존하지 않는다. 메뉴 파라미터별 권한(MENU_PARAM)은 API 파라미터 검증으로 대체한다 | 8.1 ②·③ | TC-SEC-002 | |
| REQ-SEC-003 | 자원 관리 API는 COM_020204 권한, 리소스 선택 API는 COM_020203 또는 COM_020301 권한 보유자에게 허용한다 (공유 API의 메뉴별 권한 분리) | 공유 현황, 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | RSC_PTTRN 저장 시 정규식(또는 TO-BE 경로 패턴) 유효성을 서버에서 검증한다 | 8.2 | TC-SEC-004 | |
| REQ-SEC-005 | 자원 삭제는 rscId 필수 검증 후 수행하고, 조건 없는 MENU_RSC 삭제가 일어나지 않게 한다 | 8.2, 6.2 | TC-SEC-005 | |
| REQ-SEC-006 | USE_AT='N'의 의미(차단/비활성)를 정의하고 TO-BE 규칙 로더에 동일하게 반영한다 | 8.1 ③ | TC-SEC-006 | |
| REQ-SEC-007 | 미인증 요청은 핸들러 실행 전에 차단한다 (AS-IS forward 후 실행 결함 해소) | 8.1 ⑤ | TC-SEC-007 | |
| REQ-DAT-001 | RscMapper.xml SQL 6개를 이관하고 결과가 AS-IS와 같아야 한다 (목록에 정렬 기준 추가) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | RGS_USER_ID/UPD_USER_ID는 서버 세션 사용자로 기록한다 | 8.2 | TC-DAT-002 | |
| REQ-WEB-001 | 자원 CRUD·선택 팝업을 `/api/security/resources` 하나로 제공하고 두 메뉴(및 결재문서관리)가 같은 목록 API를 쓴다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 상속으로만 생긴 ajax*/save/updateSttus/exceldown URL을 만들지 않는다 | 7.1 (C) | TC-WEB-002 | |
| REQ-CFG-001 | 자원·메뉴·권한 변경 시 인가 규칙 캐시를 갱신하고 다중 노드에 전파한다 | 8.1 ④ | TC-CFG-001 | |
| REQ-EGV-001 | EgovReloadableFilterInvocationSecurityMetadataSource 의존(5개 Controller)을 자체 규칙 캐시 컴포넌트로 대체한다 | 5.1 | TC-EGV-001 | |
| REQ-LOG-001 | 권한 리소스 변경 이력을 보안 감사 로그로 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 팝업 계약**: popup/list.do는 메뉴관리(다중 선택, incOpenTy=M, selectedList, `fn_setRscPopup(arr)`)와 결재문서관리(단건, `fn_setRscPopup(vo)`)가 서로 다른 계약으로 씀. 한쪽에 맞춰 응답 형태·파라미터를 바꾸면 다른 쪽 선택 결과가 깨짐 | 중 | 중 | 선택 모드를 명시 파라미터로 정의하고 두 화면 동시 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 시스템 전체 인가**: 자원 데이터·인가 로더를 바꾸면 Rsc 화면 2개뿐 아니라 시스템 모든 메뉴 접근이 바뀜(특히 기본 거부 전환 시 미등록 URL을 쓰던 화면이 일제히 403) | 상 | 상 | 전 화면 호출 URL 목록(각 정의서 7.1)을 모아 권한 등록 후 전환, 8.1 비교 테스트 | |
| RSK-003 | 정렬·정규식 의존 규칙을 Java로 옮길 때 평가 순서가 달라져 허용/거부가 뒤바뀜 | 상 | 중 | AS-IS 규칙 덤프 기반 비교 자동화 | |
| RSK-004 | 다중 WAS에서 reload 미전파로 노드별 권한 상이 | 중 | 중 | REQ-CFG-001 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | egov-security(RTE) jar 버전과 AccessDecisionManager·rejectPublicInvocations 실제 설정 확인 (공개 소스 기준 분석의 런타임 검증: 익명으로 미등록 URL 호출 테스트) | 8.1 ② | 개발팀 | | 미결 | |
| 2 | TO-BE URL 인가 모델(TB_COSY_RSC 유지 / 코드 기반) | 5.3 | 아키텍트·보안 | | 미결 | |
| 3 | 운영 WAS 대수와 reload 전파 방식 | 8.1 ④, 12 | 운영팀 | | 미결 | |
| 4 | 운영 DB NLS_SORT 값(BINARY 여부)과 sqlRolesAndUrl 실제 정렬 결과 | 8.1 ③ | DBA | | 미결 | |
| 5 | 결재문서관리(COM_020301) 사용자의 리소스 팝업 접근 허용 여부 (AS-IS는 COM_020203 권한이 없으면 거부) | 공유 현황 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑

| AS-IS | TO-BE |
|---|---|
| list/search.do, popup/list·search.do | GET /api/security/resources |
| view.do / modify.do | GET /api/security/resources/{rscId} |
| insert/update/delete.do + reload() | POST/PUT/DELETE + 규칙 캐시 refresh 이벤트 |
| ajaxDuplChk.do | GET /api/security/resources/{rscId}/exists |
| egov-security sqlRolesAndUrl + RegexRequestMatcher | DB 로딩 `AuthorizationManager` + PathPattern, 기본 거부 |

## 부록 B. 소스 분석 체크리스트

- [x] eGov 상속: GenericController/GenericServiceImpl, @Mapper, EgovMap, EgovReloadableFilterInvocationSecurityMetadataSource
- [x] javax: javax.annotation.Resource, javax.servlet.http.HttpServletRequest (RscController.java:L5-6)
- [x] `${}` 0건 / Oracle: SYSDATE, `||`, NVL2(보안 SQL)
- [x] SQL 없는 상속 Mapper id: save, updateSttus
- [x] DISALLOWED_FIELDS 빈 배열
- [x] 배치·외부 연계·결재·파일: 없음

## 부록 C. 전환 작업 단계

1. AS-IS sqlRolesAndUrl 결과 덤프, 각 정의서 7.1의 화면 호출 URL과 대조해 미등록 URL 목록 확정
2. TO-BE 인가 로더·캐시·전파 구현(기본 거부)
3. 자원 관리 API·선택 모달 구현
4. 메뉴·권한 Controller의 reload 호출을 규칙 캐시 이벤트로 교체
5. 8.1 ③ 표 기반 회귀 테스트 후 전환
