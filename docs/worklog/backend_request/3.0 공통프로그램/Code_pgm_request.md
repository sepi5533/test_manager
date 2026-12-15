# Code 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.30. 공통코드 상세(TB_COSY_CODE)를 그룹ID 기준 계층으로 조회하는 Controller(`/cosy/code/*`)입니다. 화면에서 실제로 쓰는 URL은 `ajaxListAll.do` 하나이며, 코드 저장은 같은 패키지의 CodeGroupController(`/cosy/codegroup/*`)가 CodeMapper를 직접 써서 처리합니다. 공통코드는 시스템 전체 화면이 JSP 커스텀 태그 `<ct:comm>`으로 조회하므로 **메뉴 2개 외의 조회 경로(태그 클래스·캐시 여부)** 를 아래 "시스템 전체 공유 현황"에 함께 적습니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_020101 | 시스템 운영 > 공통코드 > 코드관리 | 기타(시스템관리 COM_005_001) | 호출(코드관리 화면에서 그룹 선택 시 하위 코드 트리 ajax 조회). 진입·저장은 CodeGroupController | `/cosy/code/ajaxListAll.do` (form1, groupId) | CodeList.jsp:L355-375 (L360 `goAjaxSubmit`) — 진입 `/cosy/codegroup/listAll.do` |
| DEV_010100 | 개발가이드 > 가이드 | 기타(개발가이드, COM_005_001) | 호출(가이드 예제: 체크박스·카테고리 셀렉트 생성) | `/cosy/code/ajaxListAll.do` (groupId=COM_002, COM_010) | dev/guide/GuideList.jsp:L521-523, L553-556 |

출처(메뉴·자원): blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L40(메뉴), L205-212(COM_020101_01~08 — **_06이 `/cosy/code/ajaxListAll.do`**, 나머지는 codegroup), L634-641(COM_020101 매핑); blueit/cpms/DATABASE/ETC/10.INSERT/00.INSERT_DEV_MENU.sql:L24(DEV_010100), L34(DEV_010100_01 `/dev/guide/list.do`), L50-51(매핑 — `/cosy/code/*` 자원 없음).

### 시스템 전체 공유 현황 (공통코드 조회 경로)

| 경로 | 구현 | 호출 범위 | 캐시 | 출처 |
|---|---|---|---|---|
| **JSP 커스텀 태그 `<ct:comm>`** | BITTag.tld `comm` → `com.tyli.cpms.cosy.util.customtag.CommTag.doTag()` → WebApplicationContext에서 `commonMapper` 빈 조회 → `commonMapper.list(queryKey, map)` → `CommonMapper.xml selectCodeList`(기본 queryKey) | JSP 283개 파일, 태그 580회 사용. queryKey 분포: selectCodeList 453회, 업무 Mapper의 selectLevelList 등 기타 | **없음** — 태그가 렌더링될 때마다 DB 조회(MyBatis `<cache>`·ehcache·@Cacheable 설정 0건, sql-mapper-config.xml settings에 캐시 항목 없음) | WebContent/WEB-INF/tlds/BITTag.tld:L14-15, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/customtag/CommTag.java:L50-56, L93-96, TagSupport.java:L29, blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonMapper.java:L26-28, blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cocm/CommonMapper.xml:L44-79, blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L5-9 |
| selectCodeList 조건 | USE_AT(기본 'Y'), DEL_AT(기본 'N'), groupId, param1, param2, filterTy(in/notin)+filterVal | 태그 paramKey/paramVal(`;` 구분)로 전달 | - | CommonMapper.xml:L51-78, CommTag.java:L59-76 |
| 공통 JS ajax | `goAjax("/cosy/code/ajaxListAll.do", {groupId})` + `setCheckBox`/`setAddOption` (common.js 주석 예시) | 화면에서는 CodeList, GuideList만 사용 | 없음 | common.js:L766-769 |
| 서버 Java | UserController 엑셀 다운로드에서 `codeService.list(groupId=COM_003)` (재직상태 드롭다운) | 사용자관리 | 없음 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/psn/UserController.java:L45-46, L119-123 |
| SQL 조인 | 업무 Mapper XML 176개가 TB_COSY_CODE를 조인해 코드명 표시 | 전 업무 | - | sqlmap/mappers/oracle 전체 grep |
| 미사용 | `/cosy/code/noauth/ajaxListAll.do`(추가 매핑, 호출 화면 0건), CodeService.selectCodeList(외부 호출 0건) | - | - | CodeController.java:L27-30, CodeServiceImpl.java:L83-86 |

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 항목 | COM_020101 (코드관리) | DEV_010100 (가이드) | 근거 |
|---|---|---|---|
| 요청 | `goAjaxSubmit` — form1 전체 전송(groupId hidden + 검색 필드 등) | `goAjax` — `{groupId}`만 전송 | CodeList.jsp:L360, GuideList.jsp:L521-522 |
| 응답 사용 | 트리(LEVEL, LAST_AT)로 코드 행 편집 표 구성(codeIdArr, editTyArr) | codeId/codeNm만 사용 | CodeList.jsp:L355-375, L455-463 |
| 조회 SQL | 둘 다 CodeMapper.list: `CONNECT BY GROUP_ID = PRIOR CODE_ID START WITH GROUP_ID = #{groupId}` — 하위 코드 전체(DEL_AT='N', **USE_AT 무관**) | 동일 (가이드 체크박스에도 미사용 코드 노출) | CodeMapper.xml:L5-26 |
| URL 권한 | COM_020101_06 매핑 | **DEV_010100에는 매핑 없음** → COM_020101 권한(권한메뉴리소스 _06)이 없는 가이드 사용자는 거부(Rsc_pgm_request.md 8.1 ③) | INSERT_COMSOL_MENU.sql:L210, L639; 00.INSERT_DEV_MENU.sql:L50-51 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

표기 규칙은 템플릿 0장을 따릅니다. 출처 약어:

| 약어(파일명) | 전체 경로 |
|---|---|
| CodeController.java 외 code 패키지 Java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/code/ |
| CodeMapper.xml / CodeGroupMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/code/ |
| Code.xml (validator) | blueit/cpms/src/main/resources/validator/cosy/code/Code.xml |
| CodeList.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cosy/code/CodeList.jsp |
| GuideList.jsp | blueit/cpms/WebContent/WEB-INF/jsp/dev/guide/GuideList.jsp |
| common.js | blueit/cpms/WebContent/js/common.js |
| INSERT_COMSOL_MENU.sql / 00.INSERT_DEV_MENU.sql | blueit/cpms/DATABASE/COMSOL/20.INSERT/, DATABASE/ETC/10.INSERT/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CodeController (사용 메뉴 2개) / 공통코드 상세 조회 |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 3.x 계열 / Spring 3.2 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | `<ct:comm>` 580회를 React 공통 컴포넌트(CodeSelect/CodeRadio/CodeCheckbox) + 코드 조회 API로 대체 (JSP→React 정의서와 연계) |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CodeController(38줄), CodeService(16), CodeServiceImpl(34), CodeMapper(13), CodeVO(266), CodeMapper.xml(82줄, SQL 5개). 공통코드 조회 경로(CommTag, CommonMapper.selectCodeList)는 공유 분석 대상 |
| 제외 범위 | CodeGroupController/Service(`/cosy/codegroup/*`, 코드관리 화면 진입·저장) — 별도 프로그램, 의존 관계만(CodeMapper insert/update를 호출) |
| 전환 원칙 | 코드 조회 API를 전사 공통으로 설계하고 **캐시**를 도입. 코드 변경 시 캐시 무효화 |
| 전제 조건 | TB_COSY_CODE / TB_COSY_CODE_GROUP 스키마 유지 |
| 제약 사항 | 코드ID 체계(`COM_005_001` 등)를 업무 소스가 상수로 사용 → ID 변경 금지 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 공통코드 | TB_COSY_CODE. CODE_ID, CODE_CD, CODE_NM, SORT_SN, USE_AT, GROUP_ID(상위 그룹 또는 상위 코드ID), DEL_AT, PARAM1/2 |
| 코드그룹 | TB_COSY_CODE_GROUP. GROUP_ID(EgovIdGnr 채번), GROUP_CD(`CGI_nnn`) |
| ct:comm | BITTag.tld의 공통코드 select/radio/checkbox 출력 태그 |

## 2. AS-IS 시스템 현황

공통 기준선. 고유 사항:

| 항목 | 내용 | 출처 |
|---|---|---|
| 세션 사용 | `@SessionAttributes(types=CodeVO.class)` (CodeGroupController도 같은 VO 타입 → 세션 키 codeVO 공유) | CodeController.java:L20, CodeGroupController.java:L126 |
| 소스 규모 | Java 5개 367줄 / 추가 매핑 1(noauth/ajaxListAll.do) / SQL 5개(select 3, insert 1, update 1) / 전용 JSP 없음 | |
| 의존 | CodeGroupServiceImpl이 CodeMapper(insert/update) 주입, CodeGroupController가 CodeService.getCodeCnt 주입 | CodeGroupServiceImpl.java:L28-29, L48-78, CodeGroupController.java:L129-130, L180-188 |

## 3. 의존성·라이브러리 분석

공통 기준선. 커스텀 태그는 JSP SimpleTagSupport 계열(javax.servlet.jsp) — React 전환 시 제거.

## 4. 설정 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| BITTag.tld | `comm` 태그(속성 30여 개: tagType, comType, queryKey, paramKey, paramVal, filterTy, removeVal 등) | 코드 출력 | React 공통 컴포넌트 | 제거 | WebContent/WEB-INF/tlds/BITTag.tld:L14-194 |
| sql-mapper-config.xml | mapUnderscoreToCamelCase, jdbcTypeForNull, 플러그인(OffsetLimitInterceptor, ResultSetInterceptor) | MyBatis | mybatis.configuration.* | 변경 | L5-29 |
| context-idgen.xml | codeGroupIdGnrService (그룹ID) | 채번 | 시퀀스 | 대체 | CodeGroupServiceImpl.java:L25-26 (빈 정의는 context-idgen.xml) |
| validator | Code.xml form `codeVO`: groupKndCdId, groupCd, groupNm required (그룹 기준) | 그룹 저장 검증 | Bean Validation (그룹/코드 DTO 분리) | 대체 | Code.xml:L8-17 |

## 5. eGov 프레임워크 의존 코드 분석

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController | 상속 | CodeController.java:L21 | ajaxListAll 외 상속 URL | REST Controller | 하 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CodeServiceImpl.java:L70 | list | 일반 @Service | 하 |
| EgovAbstractMapper | 상속 | CommonMapper.java (CommTag가 사용) | 동적 statement id 조회 | 코드 조회 전용 Mapper | 중 |
| EgovIdGnrService | 주입 | CodeGroupServiceImpl.java:L26 (의존) | 그룹ID | 시퀀스 | 중 |
| egovframework @Mapper / EgovMap | 어노테이션·반환 | CodeMapper.java, CodeMapper.xml:L5 | MyBatis | DTO | 하 |

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 dataSource 1개.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cosy/code/CodeMapper.xml | MyBatis | CodeMapper | 5 | **CONNECT BY / START WITH / ORDER SIBLINGS BY / CONNECT_BY_ISLEAF / LEVEL**, DECODE, ROWNUM, LPAD/SUBSTR 채번 | Oracle 유지 시 이관, 타 DB면 재귀 CTE | 중 | L1-82 |
| (공유) cocm/CommonMapper.xml selectCodeList | MyBatis | CommonMapper | 1 | 다중컬럼 IN `(1, CODE_ID) IN ((1,#{item}),...)` | 코드 캐시 서비스로 대체 | 중 | L44-79 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| list | select (EgovMap) | TB_COSY_CODE | ajaxListAll.do(COM_020101, DEV_010100), noauth/ajaxListAll.do(미사용), UserController 엑셀 | groupId (UserController가 넣는 srchUseAt은 SQL에서 미사용) | CONNECT BY, ORDER SIBLINGS BY, DECODE(CONNECT_BY_ISLEAF) | 없음 | USE_AT 조건 없음 → 미사용 코드도 반환. UserController는 재직상태 드롭다운에 미사용 코드까지 포함 | L5-26 |
| getCodeCnt | select int | TB_COSY_CODE | CodeGroupController.ajaxDelete(그룹 삭제 전 하위 코드 확인) | groupId | ROWNUM = 1 | 없음 | | L28-30 |
| insert | insert (+selectKey) | TB_COSY_CODE | CodeGroupServiceImpl.comSave(editTy=I), 상속 insert/ajaxInsert(미등록) | groupId, codeCd, codeNm, sortSn, useAt, delAt, param1/2, suserId | DECODE(LENGTH(groupId),7,...), LPAD, SUBSTR(MAX(CODE_ID)) | 없음 | 채번 6.4 | L32-45 |
| update | update | TB_COSY_CODE | comSave(editTy=U/UD, UD는 DEL_AT='Y' 논리삭제), 상속 update/ajaxUpdate(미등록) | 전 컬럼 + codeId | SYSDATE | 없음 | GROUP_ID까지 갱신 | L47-62 |
| view | select (VO) | TB_COSY_CODE | 상속 view/ajaxView(미사용) | codeId | - | 없음 | | L64-80 |

- XML에 없는 GenericMapper id: duplchk, save, updateSttus, **delete** → 상속 delete/ajaxDelete/save/updateSttus/ajaxDuplChk는 실패(예외 삼킴).
- `${}` 0건.

### 6.3 트랜잭션

GenericServiceImpl @Transactional + `*Impl.*` AOP. 코드 저장은 CodeGroupServiceImpl.update/insert 한 트랜잭션에서 그룹 + 코드 행 여러 건 처리(CodeGroupServiceImpl.java:L31-78).

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| CODE_ID | selectKey: groupId 길이 7(`COM_005`)이면 `groupId_` + `MAX(CODE_ID)` 9~11자리+1(3자리), 하위 코드면 groupId 앞 8자리 + 9번째 자리+1 + 2자리 순번 — 같은 접두어 `LIKE SUBSTR(groupId,0,9)||'%'` 범위 MAX+1 | TB_COSY_CODE | 규칙 유지(업무 상수 의존) + 잠금 하 채번. 999개 초과 시 자리 넘침 검증 |
| GROUP_ID / GROUP_CD | EgovIdGnr(codeGroupIdGnrService) / `CGI_`+MAX+1 | TB_COSY_CODE_GROUP | 시퀀스 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cosy/code/*")` (CodeController.java:L19). 전용 JSP 없음.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 ajaxListAll | /cosy/code/ajaxListAll.do | POST(goAjaxSubmit / goAjax) | jsonView | {list:[codeId, codeCd, codeNm, sortSn, useAt, groupId, delAt, param1, param2, lastAt, level ...]} | CodeList.jsp:L360 (COM_020101), GuideList.jsp:L522, L555 (DEV_010100) | GET /api/codes/{groupId}/tree (관리용), GET /api/codes?groupId= (조회용, 캐시) | 변경 | GenericController.java:L494-505 |

**(B) 추가 매핑**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CodeController.ajaxListAllNoAuth | /cosy/code/noauth/ajaxListAll.do | POST | jsonView | ajaxListAll과 동일 | 없음(미사용). 이름은 "권한 없음"이나 실제로도 TB_COSY_RSC 미등록이라 로그인 사용자 누구나 호출 가능 | 공개 코드 조회 API로 통합 | 제거 | CodeController.java:L27-30 |

**(C) 상속만 된 URL**: list/search/listAll/view/regist/modify(뷰 JSP 없음 → 오류 화면), **insert.do / update.do / ajaxInsert.do / ajaxUpdate.do (CodeMapper에 SQL 있음 → 실제로 TB_COSY_CODE 변경 가능, 미등록 URL이라 로그인 사용자 누구나 호출 가능 — 확인 필요: validator가 codeVO 그룹 필드 필수라 그룹 필드를 함께 보내야 통과)**, ajaxView(동작), delete/ajaxDelete/save/updateSttus/ajaxDuplChk(SQL 없음 → 실패), exceldown 계열.

### 7.2 API 설계 원칙

공통 원칙. 고유: 조회용 코드 API는 ① 그룹별 평면 목록(USE_AT='Y', DEL_AT='N', SORT_SN 정렬, param1/param2/filter 지원) ② 관리용 트리 목록을 분리. 조회용은 ETag/Cache-Control 지원 검토.

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | 차단 없음 → suserId, delAt 등 바인딩 | 전체 | DTO | CodeController.java:L32-37 |
| CommTag | JSP 태그 | 렌더링 시 DB 조회 | JSP 283개 | React 컴포넌트 + 캐시 API | CommTag.java:L50-128 |

### 7.4 예외 처리

공통(예외 삼킴). CommTag는 조회 실패 시 로그만 남기고 빈 select 출력(CommTag.java:L120-125) → 화면에서 코드 누락이 조용히 발생.

### 7.5 파일 업로드·다운로드·엑셀

해당 없음(CodeController). 의존: UserController 엑셀 드롭다운이 CodeService.list 사용.

### 7.6 CORS·세션 (React 연계)

React는 앱 기동 시 또는 화면별로 필요한 코드 그룹을 일괄 요청(`GET /api/codes?groupIds=COM_019,COM_021`)하는 방식 권장 — AS-IS는 화면당 태그 수만큼 DB 왕복.

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 자원 | COM_020101_06 `/cosy/code/ajaxListAll.do` (SECU_AT='Y') | 조회용 코드 API는 인증 사용자 전원, 관리용(트리·저장)은 COM_020101 권한 | INSERT_COMSOL_MENU.sql:L210 |
| 메뉴별 | COM_020101만 매핑. DEV_010100 미매핑 → 가이드 화면의 코드 조회는 COM_020101 권한 보유자만 성공 | 공통 조회 API 분리로 해소 | L639, 00.INSERT_DEV_MENU.sql:L50-51 |
| ct:comm 경로 | 서버 내부 조회라 URL 권한과 무관(화면 진입 권한만 필요) | - | CommTag.java |
| **미등록 쓰기 URL** | insert.do/update.do/ajaxInsert.do/ajaxUpdate.do 상속 → 로그인 사용자 누구나 공통코드 추가·수정·논리삭제(delAt='Y') 가능(Rsc_pgm_request.md 8.1 ③). 코드관리 정식 저장은 `/cosy/codegroup/ajaxUpdate.do`(등록 자원) | 상속 URL 제거 | 7.1 (C) |
| queryKey | ct:comm queryKey는 JSP에 고정된 서버측 속성(사용자 입력 아님). 단 CommonMapper.list는 임의 statement id 실행 구조 | TO-BE에서 허용 목록 기반 조회 | CommTag.java:L95 |
| 감사 위조 | suserId 바인딩 가능 | 서버 세션 사용자 | CodeMapper.xml:L44, L59 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건 (CodeMapper, selectCodeList)
- [ ] 미등록 상속 쓰기 URL로 공통코드 변조(8.1) — 전 화면 영향
- [ ] XSS: 코드명은 CommTag가 HTML 문자열로 직접 출력(CommTag getSelect/getRadio — 이스케이프 여부 확인 필요), 관리자 입력 데이터
- [ ] 공통코드 조회 응답에 RGS_USER_ID/UPD_USER_ID 노출(CodeMapper.xml:L15-18)

## 9. 배치·스케줄러

해당 없음(code 패키지 org.quartz/@Scheduled 0건).

## 10. 외부 연계

해당 없음.

## 11. 로깅·예외·모니터링

ajaxListAll.do는 CustomInterceptor getUrls 목록에 있어(COM_004_001) **호출마다 TB_COSY_LOG 기록**(blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L48, L131-163). 코드 조회는 감사 가치가 낮으므로 TO-BE에서 조회 로그 제외 검토. 코드 변경 이력은 감사 로그로 기록(REQ-LOG-001).

## 12. 빌드·배포·운영 환경

공통 기준선. 고유: 코드 캐시를 도입하면 다중 노드 무효화 방식 필요.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 코드 그룹 조회(캐시 적중) | 10ms 이내 | 부하 테스트 |
| NF-002 | 정합성 | 코드 변경 후 전 노드 캐시 반영 | 5초 이내 | 다중 노드 테스트 |
| NF-003 | 성능 | 화면당 코드 조회 DB 왕복 | AS-IS 대비 감소(태그 수 → 0~1회) | APM |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | list(트리 순서·LEVEL·LAST_AT), getCodeCnt, insert 채번(1·2단계), update | AS-IS 일치 |
| 조회 비교 | selectCodeList 대표 그룹(COM_019, COM_021, COM_057 등)과 filterTy in/notin 결과 비교 | 100% 일치 |
| 메뉴별 | COM_020101 트리 조회·저장, DEV_010100 체크박스·카테고리 | 같은 API로 동작 |
| 화면 회귀 | ct:comm 사용 283개 JSP의 React 대체 컴포넌트가 같은 옵션 출력 | 샘플링 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 공통코드 조회 API를 전사 공통(조회용 `GET /api/codes`)과 관리용(`GET /api/codes/{groupId}/tree`)으로 나누고, 코드관리·개발가이드·모든 업무 화면이 조회용 API를 같이 쓴다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | ct:comm의 기능(select/radio/checkbox, paramKey 다중 조건, filterTy in/notin, removeVal, 월·일·시·분·주 목록)을 React 공통 컴포넌트로 동일하게 제공한다 | 공유 현황, 4 | TC-WEB-002 | |
| REQ-WEB-003 | 상속으로만 생긴 쓰기 URL(insert/update/ajaxInsert/ajaxUpdate)과 미사용 noauth URL을 만들지 않는다 | 7.1 (B)(C) | TC-WEB-003 | |
| REQ-DAT-001 | CodeMapper.xml SQL 5개를 이관하고 CONNECT BY 트리 결과 순서가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | selectCodeList 조회 결과(기본 USE_AT='Y', DEL_AT='N', SORT_SN 정렬)를 TO-BE 조회 API가 동일하게 반환한다 | 공유 현황 | TC-DAT-002 | |
| REQ-DAT-003 | CODE_ID 채번 규칙을 유지하고 동시성·자리 넘침을 검증한다 | 6.4 | TC-DAT-003 | |
| REQ-NF-001 | 공통코드 조회에 캐시를 도입하고 코드 저장 시 무효화한다 (AS-IS 캐시 없음) | 공유 현황 | TC-NF-001 | |
| REQ-SEC-001 | 조회용 코드 API는 인증 사용자 전원, 관리용(트리·저장)은 COM_020101 권한으로 분리한다 (DEV_010100 미매핑 문제 해소) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | RGS/UPD_USER_ID는 서버 세션 사용자로 기록한다 | 8.1 | TC-SEC-002 | |
| REQ-LOG-001 | 코드 변경 이력을 감사 로그로 남기고, 코드 조회는 시스템 로그 대상에서 제외 여부를 결정한다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 트리 SQL**: 코드관리 화면용으로 list SQL에 USE_AT 필터를 추가하면 관리 화면에서 미사용 코드가 사라져 다시 사용 처리할 수 없고, 반대로 가이드·UserController 엑셀은 미사용 코드를 계속 노출. 한 SQL을 관리·조회 양쪽이 공유 | 중 | 상 | REQ-WEB-001 조회/관리 분리 | |
| RSK-002 | **공유로 인한 변경 영향 — 전 화면**: TB_COSY_CODE 구조·코드ID·selectCodeList 조건을 바꾸면 ct:comm 580회 사용처와 176개 Mapper 조인이 영향 | 상 | 중 | 코드ID 불변 원칙, selectCodeList 결과 비교 테스트 | |
| RSK-003 | **공유로 인한 변경 영향 — 권한**: 코드 조회 URL 권한을 코드관리 메뉴에 묶어 둔 AS-IS 구조를 그대로 옮기면 가이드·업무 화면의 ajax 코드 조회가 403 | 중 | 중 | REQ-SEC-001 | |
| RSK-004 | 캐시 도입 후 무효화 누락으로 오래된 코드 표시 | 중 | 중 | 저장 API에서 무효화, TTL 병행 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 코드 캐시 방식(로컬 Caffeine + 이벤트 / Redis) | 13 | 아키텍트 | | 미결 | |
| 2 | 개발가이드(DEV_*) 메뉴를 운영 TO-BE에 포함할지 | 공유 현황 | PM | | 미결 | |
| 3 | 상속 insert/update URL로 실제 코드 변경이 가능한지 운영 검증(validator 통과 조건) | 7.1 (C) | 개발팀 | | 미결 | |
| 4 | CommTag 출력의 HTML 이스케이프 여부 | 8.2 | 개발팀 | | 미결 | |

## 부록 A. 전환 매핑

| AS-IS | TO-BE |
|---|---|
| `/cosy/code/ajaxListAll.do` (CONNECT BY) | GET /api/codes/{groupId}/tree |
| `<ct:comm queryKey="selectCodeList">` / CommonMapper.selectCodeList | GET /api/codes?groupIds=... (캐시) + React CodeSelect |
| `<ct:comm comType="hour|minute|...">` | 프론트 상수 컴포넌트 |
| noauth/ajaxListAll.do | 제거 |

## 부록 B. 소스 분석 체크리스트

- [x] eGov 상속: GenericController/GenericServiceImpl, EgovAbstractMapper(CommonMapper), @Mapper, EgovMap
- [x] javax: javax.servlet.http.HttpServletRequest(CodeController), javax.servlet.jsp(CommTag)
- [x] `${}` 0건 / Oracle: CONNECT BY, ORDER SIBLINGS BY, CONNECT_BY_ISLEAF, DECODE, ROWNUM
- [x] SQL 없는 상속 Mapper id: duplchk, save, updateSttus, delete
- [x] DISALLOWED_FIELDS 빈 배열
- [x] 캐시: 없음(전수 grep)
- [x] 배치·외부 연계·결재·파일: 없음

## 부록 C. 전환 작업 단계

1. 조회용 코드 API + 캐시 구현, selectCodeList 결과 비교
2. React 공통 코드 컴포넌트 개발(ct:comm 기능 매핑)
3. 관리용 트리 API(CodeGroup 문서와 함께) 구현, 저장 시 캐시 무효화
4. 화면별 ct:comm 대체 후 회귀 테스트
