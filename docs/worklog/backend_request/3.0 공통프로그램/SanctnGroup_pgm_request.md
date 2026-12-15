# SanctnGroup 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

> 결재선 그룹(자주 쓰는 결재선 저장) 관리 프로그램입니다. 결재 엔진 자체는 기준 문서 [Sanctn_pgm_request.md](Sanctn_pgm_request.md)를 따릅니다. 이 그룹은 업무 화면의 결재선 지정 include(IncSanctnLine)에서 팝업으로 불러 결재자 목록을 채우는 데 쓰입니다.

## 공유 현황

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_910103 | 나의 업무(관리부서) > 결재함 > 결재선 그룹 관리 | 관리부서 (MENU_TY COM_005_002) | 진입 | /sanctn/group/list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do | {J}/cosy/sanctn/SanctnGroupList.jsp:L33, L39, L95, {J}/cosy/sanctn/SanctnGroupView.jsp:L60-63, {J}/cosy/sanctn/SanctnGroupRegist.jsp:L12-14, L136-137 / 메뉴 blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L95, 자원 연결 L842-850 |
| COM_920103 | 나의 업무(현업부서) > 결재함 > 결재선 그룹 관리 | 현업 (COM_005_003) | 진입 | COM_910103과 동일 | 동일 / INSERT_COMSOL_MENU.sql:L137, L981-989 |
| (업무 화면 53곳) | 업무 등록 화면의 결재선 지정 → "결재선 그룹" 버튼 | 관리부서·현업 전체 | 팝업 + 호출 | /sanctn/group/findSanctnGroup.do (팝업), /sanctn/group/ajaxGroupUserList.do (선택 시 결재자 목록) | {J}/cosy/sanctn/IncSanctnLine.jsp:L453, {J}/cosy/sanctn/IncSanctnLineBase.jsp:L387, {J}/cosy/sanctn/FindSanctnGroup.jsp:L20, L54. include 사용 업무 목록은 Sanctn_pgm_request.md 공유 현황 (3) |

URL 자원: COM_000003_01~09(list, search, view, regist, modify, insert, update, delete, findSanctnGroup) 모두 SECU_AT='N', COM_000003_10(ajaxGroupUserList)은 자원만 있고 메뉴 연결 없음 (INSERT_COMSOL_MENU.sql:L421-432).

메뉴·호출 경로별 분기:

| 구분 | 같은 URL | 분기 파라미터 | 동작 차이 | 출처 |
|---|---|---|---|---|
| 관리부서 vs 현업 메뉴 | /sanctn/group/* | 없음 | **분기 없음**. 목록은 세션 사용자 본인이 만든 그룹만 | {X}/SanctnGroupMapper.xml:L24 |
| 관리 목록 vs 선택 팝업 | list.do vs findSanctnGroup.do | URL | 관리 목록: 본인 그룹 전체(사용 여부 무관). 팝업: 사용(USE_AT='Y') + 공개 범위(A 전체 / D 같은 부서 / 본인) + 결재자 2명 이상 | {X}/SanctnGroupMapper.xml:L5-35, L88-122 |
| 공개 범위 | othbcTy | A(전체 공개) / D(부서 공개) / N(비공개, 기본) | 팝업 노출 대상 결정 | {J}/cosy/sanctn/SanctnGroupRegist.jsp:L38-45 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...:L라인`. 줄임: {S}=blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn, {G}=blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic, {X}=blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/sanctn, {J}=blueit/cpms/WebContent/WEB-INF/jsp |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상 · 중 · 하 |
| 난이도 | 상 · 중 · 하 |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — SanctnGroupController (사용 메뉴 2개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | SanctnGroupList/View/Regist.jsp, FindSanctnGroup.jsp(팝업) → React. 팝업은 React 결재선 공통 컴포넌트 안의 모달로 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | SanctnGroupController(98줄), SanctnGroupService(16)/Impl(67), SanctnGroupMapper(23), SanctnGroupVO(64), SanctnGroupMapper.xml(166줄, SQL 9개 + selectKey 1), validator/cosy/sanctn/SanctnGroup.xml(29줄), JSP 4개 |
| 제외 범위 | 결재선 지정 include(IncSanctnLine — Sanctn 문서), 결재자 찾기 팝업 /find/sanctn/*(FindController) |
| 전환 원칙 | 그룹 CRUD·공개 범위 규칙 유지, 소유자 검증 추가 |
| 전제 조건 | TB_COSY_SANCTN_GROUP(_USER) 스키마 변경 없음 |
| 제약 사항 | 업무 화면 53곳의 결재선 지정 컴포넌트가 그룹 선택 API를 사용 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 결재선 그룹 | 사용자가 저장한 결재자 순서 묶음. TB_COSY_SANCTN_GROUP(PK SANCTN_GROUP_ID, SGI_+10자리) |
| 그룹 결재자 | TB_COSY_SANCTN_GROUP_USER(PK SANCTN_GROUP_ID, SANCTN_USER_ID), 결재 구분 COM_008, SORT_SN |
| 공개 범위(OTHBC_TY) | A 전체, D 같은 부서, N 비공개 |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | {S}/SanctnGroupController.java:L6 |
| 퍼시스턴스 | MyBatis + PageBounds | MyBatis 3.5+ | 변경 | |
| 입력 검증 | commons-validator (SanctnGroup.xml) | Bean Validation | 대체 | |
| 뷰 | JSP + Tiles | REST + React | 제거 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 세션 방식 | WAS 세션 (공통) |
| 이 프로그램의 세션 사용 | @SessionAttributes(types=SanctnGroupVO.class) → VO를 세션에 보관 ({S}/SanctnGroupController.java:L24). 세션 사용자 ID·부서는 CommonVO 기본값(suserId, sdeptId) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cosy.sanctn (Group*) | 결재선 그룹 | 5 | |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 | |
| Controller 수 / URL 수 | 1 / 자체 2 + 오버라이드 2 + 상속 20 | 화면 사용 10 |
| SQL Mapper XML / SQL 문 수 | 1 / 9 (+selectKey 1) | |
| JSP 수 | 4 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | BaseException, EgovMap | 자체 예외, DTO | - | 대체 | {S}/SanctnGroupServiceImpl.java |
| 2 | mybatis-paginator | 미확인 | groupOthbcList(PageBounds) | 공통 페이징 | - | 대체 | {S}/SanctnGroupMapper.java:L19 |
| 3 | **org.apache.poi (formula.functions.T)** | 미확인 | SanctnGroupService/Mapper의 `List<T>` 반환 타입이 POI 클래스 `T`를 import해서 사용 (실수로 보임) | `List<SanctnGroupUserDto>` | - | 제거 | {S}/SanctnGroupService.java:L5, L14 (Mapper도 동일 import, {S}/SanctnGroupMapper.java:L17) |
| 4 | commons-validator | 미확인 | sanctnGroupVO 폼 검증 | Bean Validation | - | 대체 | blueit/cpms/src/main/resources/validator/cosy/sanctn/SanctnGroup.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| (공통 기준선 참조) | 미확인 | - | - | |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | import 검색 결과 없음 |

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Servlet | action | DispatcherServlet | *.do | REST | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-validator.xml | beanValidator (ComDefaultBeanValidator) | 폼 이름 기본값 = VO 단순 클래스명 첫 글자 소문자(sanctnGroupVO). CommonVO.validateFormNm이 있으면 그 이름 (요청 바인딩 가능) | Bean Validation 어노테이션 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ComDefaultBeanValidator.java:L49-57 |
| context-security.xml | sqlRolesAndUrl(SECU_AT='Y'만) | 이 URL 권한 매핑 제외 | 8장 | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-135 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | 설정값 사용 없음 | - | |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 클래스 수 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController / GenericServiceImpl(EgovAbstractServiceImpl) | 상속 | 2 | CRUD 공통 | 상속 제거 | 하 |
| EgovMap | 사용 | 2 | 그룹 결재자 행 입력·조회 | DTO | 하 |
| EgovWebUtil.getNewArray | 정적 호출 | 1 | sanctnUserIdArr/SeCdIdArr 배열 | DTO 배열 | 하 |
| EgovMessageSource | 주입 | 1 | 팝업 제목 sanctnGroup.info | MessageSource | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| 그룹 API 위치 | ① 결재 엔진 API 하위(/api/approvals/line-groups) ② 별도 | ① 권장 | 결재선 컴포넌트와 함께 사용 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | 공통 | 공통 | Hikari | |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| cosy/sanctn/SanctnGroupMapper.xml | MyBatis | SanctnGroupMapper | 9 (+selectKey 1) | SYSDATE, `\|\|`, LPAD/NVL/MAX/TO_NUMBER/SUBSTR 채번, 스칼라 서브쿼리 COUNT | 유지, 채번 변경 | 하 | {X}/SanctnGroupMapper.xml |

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| list | select EgovMap | TB_COSY_SANCTN_GROUP, TB_COSY_PSN_USER, 서브쿼리 GROUP_USER | list.do/search.do | `'%'\|\|UPPER()\|\|'%'` | 없음 | `WHERE A.USER_ID = #{suserId}` — suserId 요청 바인딩 가능 | {X}/SanctnGroupMapper.xml:L5-35 |
| view | select SanctnGroupVO | 동일 | view.do, modify.do, ajaxView.do | - | 없음 | **소유자 조건 없음** | L37-57 |
| insert (selectKey) | selectKey BEFORE | TB_COSY_SANCTN_GROUP | insert.do | `'SGI_'\|\|LPAD(NVL(MAX(TO_NUMBER(SUBSTR(ID,5))),0)+1,10,'0')` | 없음 | MAX+1 채번 → 동시 등록 시 PK 중복 | L60-62 |
| insert | insert | TB_COSY_SANCTN_GROUP | insert.do | SYSDATE | 없음 | USER_ID=#{suserId} | L59-68 |
| update | update | TB_COSY_SANCTN_GROUP | update.do | SYSDATE | 없음 | **소유자 조건 없음, USER_ID=#{suserId}로 소유자 덮어씀** | L70-79 |
| delete | delete | TB_COSY_SANCTN_GROUP | delete.do | - | 없음 | 소유자 조건 없음 | L81-84 |
| groupOthbcList | select egovMap (PageBounds) | GROUP, PSN_USER, 서브쿼리 | findSanctnGroup.do | 인라인 뷰 + COUNT | 없음 | USE_AT='Y' AND (A 전체 OR 본인 OR (D AND 같은 부서 #{sdeptId})) AND 결재자 수 > 1 | L88-122 |
| groupUserList | select egovMap | GROUP_USER, TB_COSY_PSN_USER_HIST(HIST_ENDDE='99991231'), CODE | view/modify, ajaxGroupUserList.do | - | 없음 | 현재 인사 이력과 INNER JOIN → 퇴직·이력 없는 결재자는 빠짐 | L127-150 |
| insertGroupUser | insert | TB_COSY_SANCTN_GROUP_USER | comSave | - | 없음 | PK(GROUP_ID, USER_ID) → 같은 사람 중복 지정 시 PK 위반 | L153-159 |
| deleteGroupUser | delete | TB_COSY_SANCTN_GROUP_USER | update, delete | - | 없음 | | L162-165 |

- GenericMapper에 있고 XML에 없는 id: `save`, `duplchk`, `updateSttus` → 상속 save.do/ajaxSave.do/ajaxDuplChk.do/updateSttus.do/ajaxUpdateSttus.do는 BindingException.
- `${}` 사용 0건.
- 테이블: TB_COSY_SANCTN_GROUP(SANCTN_GROUP_ID PK, NM 200, DC 4000, OTHBC_TY, USE_AT, USER_ID, RGS_DT, UPD_DT), TB_COSY_SANCTN_GROUP_USER(PK GROUP_ID+USER_ID, SE_CD_ID, SORT_SN) (blueit/cpms/DATABASE/COMSOL/10.CREATE_ORACLE/CREATE_TB_COSOL.sql:L1032-1065).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | *Impl REQUIRED rollback-for=Exception | insert(그룹+결재자), update(결재자 삭제→재입력→그룹), delete(결재자→그룹) | @Transactional | {S}/SanctnGroupServiceImpl.java:L24-57 |
| 결재 자동 호출 | super.insert/update/delete가 fileService.comFile·sanctnService.getSanctnId/comSanctn 호출 — 요청에 sanctnVriablNm이 없으므로 결재는 동작하지 않음 (첨부 처리는 요청 의존, 확인 필요) | | 결재·첨부 호출 제거 | {G}/GenericServiceImpl.java:L110-146 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| SANCTN_GROUP_ID | selectKey MAX+1, 'SGI_'+10자리 | TB_COSY_SANCTN_GROUP | DB 시퀀스 또는 채번 테이블 (형식 유지) |
| 결재자 SORT_SN | 요청 배열 순서 i+1 | TB_COSY_SANCTN_GROUP_USER | 유지 |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@Controller @RequestMapping("/sanctn/group/*") @SessionAttributes(types=SanctnGroupVO.class)`, `GenericController<SanctnGroupVO, SanctnGroupService>` 상속, 뷰 경로 `/cosy/sanctn/`(끝 슬래시 → 뷰 이름에 `//` 생김, Tiles 매칭 확인 필요) + 접두어 `SanctnGroup` ({S}/SanctnGroupController.java:L22-32).

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| SanctnGroupController (상속) | /sanctn/group/list.do, search.do | GET/POST | String (Tiles) | SanctnGroupList.jsp | COM_910103, COM_920103 | `GET /api/approvals/line-groups?mine=true&q=&qType=&othbcTy=` | 변경 | {G}/GenericController.java:L143, SanctnGroupList.jsp:L33 |
| SanctnGroupController (오버라이드) | /sanctn/group/view.do | POST | String | SanctnGroupView.jsp + groupUserList | SanctnGroupList.jsp:L95 | `GET /api/approvals/line-groups/{id}` (소유자 또는 공개 범위 검증) | 변경 | {S}/SanctnGroupController.java:L34-41 |
| SanctnGroupController (상속) | /sanctn/group/regist.do | POST | String | SanctnGroupRegist.jsp (등록) | SanctnGroupList.jsp:L39, SanctnGroupView.jsp:L61 | (프론트 화면) | 제거 | {G}/GenericController.java:L228 |
| SanctnGroupController (오버라이드) | /sanctn/group/modify.do | POST | String | SanctnGroupRegist.jsp + groupUserList | SanctnGroupView.jsp:L62 | GET 상세 재사용 | 변경 | {S}/SanctnGroupController.java:L43-50 |
| SanctnGroupController (상속, 서비스 오버라이드) | /sanctn/group/insert.do | POST | RedirectView | view.do 리다이렉트 + FlashAttribute | SanctnGroupRegist.jsp:L136 | `POST /api/approvals/line-groups` body {name, desc, othbcTy, useAt, users:[{userId, seCdId}]} | 변경 | {G}/GenericController.java:L308, {S}/SanctnGroupServiceImpl.java:L24-29 |
| SanctnGroupController (상속, 서비스 오버라이드) | /sanctn/group/update.do | POST | RedirectView | view.do | SanctnGroupRegist.jsp:L137 | `PUT /api/approvals/line-groups/{id}` (소유자만) | 변경 | L343, {S}/SanctnGroupServiceImpl.java:L31-36 |
| SanctnGroupController (상속, 서비스 오버라이드) | /sanctn/group/delete.do | POST | RedirectView | list.do | SanctnGroupView.jsp:L63, SanctnGroupRegist.jsp:L14 | `DELETE /api/approvals/line-groups/{id}` (소유자만) | 변경 | L407, {S}/SanctnGroupServiceImpl.java:L53-57 |
| SanctnGroupController | /sanctn/group/findSanctnGroup.do | GET/POST (팝업) | String (tilespopup) | FindSanctnGroup.jsp, 페이징(DEFAULT_PAGEUNIT) | IncSanctnLine.jsp:L453, IncSanctnLineBase.jsp:L387 (업무 화면 53곳) | `GET /api/approvals/line-groups?selectable=true&page=` | 변경 | {S}/SanctnGroupController.java:L60-70 |
| SanctnGroupController | /sanctn/group/ajaxGroupUserList.do | POST (ajax) | JsonView | resultCd, groupUserList | FindSanctnGroup.jsp:L54 → opener.fn_setFindSanctnGroup | `GET /api/approvals/line-groups/{id}/users` (공개 범위 검증) | 변경 | {S}/SanctnGroupController.java:L81-89 |

상속 URL (화면 미사용):

| URL | 동작 | 결과 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do | service.list (본인 그룹 전체) | 목록 | 미생성 |
| save.do, ajaxSave.do | mapper.save 없음 | BindingException | 미생성 |
| ajaxInsert.do / ajaxUpdate.do / ajaxDelete.do | 서비스 오버라이드 그대로 동작 (소유자 검증 없음) | 동작 | 미생성 |
| updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | SQL id 없음 | 실패 | 미생성 |
| ajaxList.do, ajaxListAll.do, ajaxView.do | 요청 VO 그대로 | 타인 그룹 조회 가능 | 미생성 |
| exceldown*.do | 목록 엑셀 | 화면 미사용 | 미생성 |

처리 상세:
- insert: super.insert(첨부·결재 자동 호출 + mapper.insert, selectKey로 ID 채번) → comSave(요청 sanctnUserIdArr·sanctnUserSeCdIdArr 배열을 순서대로 insertGroupUser) ({S}/SanctnGroupServiceImpl.java:L24-51).
- update: deleteGroupUser → comSave → super.update (그룹 UPDATE) (L31-36).
- delete: deleteGroupUser → super.delete (L53-57).
- 결재자 배열 길이가 서로 다르면 ArrayIndexOutOfBounds (seCdIdArr[i]) → 저장 실패 (L39-48).
- 입력 검증: sanctnGroupNm 필수·200byte, othbcTy 필수, sanctnGroupDc 4000byte (validator/cosy/sanctn/SanctnGroup.xml). 결재자 최소 인원·중복 검증 없음(팝업은 2명 이상 그룹만 노출).

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /sanctn/group/*.do | /api/approvals/line-groups REST |
| 요청 | VO + 배열 hidden 필드 | JSON DTO (users 배열) |
| 응답 | JSP / RedirectView+Flash / jsonView | 공통 응답 |
| 검증 | commons-validator | @NotBlank, @Size(max=200 byte 기준 확인), @Pattern(othbcTy A/D/N), users 1명 이상·중복 금지 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS | Binder | 빈 배열 → suserId·sdeptId·useAt·validateFormNm 등 전 필드 바인딩 | /sanctn/group/* | DTO 허용 필드 | {S}/SanctnGroupController.java:L91-96 |
| @SessionAttributes | 세션 | SanctnGroupVO 세션 보관 | /sanctn/group/* | 제거 (무상태 API) | L24 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| GenericController가 예외를 잡아 Flash 메시지 | {G}/GenericController.java:L308-341 | @RestControllerAdvice |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 첨부 없음 (상속 경로에서 fileService.comFile 호출되나 첨부 필드 없음) | - | 호출 제거 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 인증 전달 방식 | 공통 (세션). 소유자는 세션 사용자 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 | COM_000003_01~10 SECU_AT='N' → 로그인만 필요 | 인증 필수 + 데이터 소유자 검증 | INSERT_COMSOL_MENU.sql:L421-432 |
| 데이터 권한 | 목록만 본인 조건(USER_ID=#{suserId}), 상세·수정·삭제는 조건 없음 | 소유자(USER_ID=세션)만 수정·삭제, 조회는 소유자 또는 공개 범위 | {X}/SanctnGroupMapper.xml:L24, L56, L78, L83 |

### 8.2 보안 취약점 점검

- [ ] **타인 결재선 그룹 조회·수정·삭제 (IDOR)**: view.do/modify.do/update.do/delete.do(+ajax*)가 sanctnGroupId만으로 동작, 소유자 검증 없음. update는 USER_ID를 수정자로 바꿔 **소유권 탈취** ({X}/SanctnGroupMapper.xml:L37-84). → REQ-SEC-001
- [ ] **suserId/sdeptId 위조**: search.do에서 suserId로 타인 그룹 목록, findSanctnGroup.do에서 sdeptId로 다른 부서 공개 그룹 조회 (DISALLOWED_FIELDS 빈 배열). → REQ-SEC-002
- [ ] **비공개 그룹 결재자 조회**: ajaxGroupUserList.do가 공개 범위 확인 없이 sanctnGroupId로 결재자 목록 반환 ({S}/SanctnGroupController.java:L81-89). → REQ-SEC-001
- [ ] **검증 폼 우회**: CommonVO.validateFormNm을 요청으로 보내면 다른 폼 이름으로 검증 → 필수값 검증 회피 가능 (ComDefaultBeanValidator.java:L49-57, 확인 필요). → REQ-WEB-003
- [ ] SQL Injection: `${}` 없음

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 검색 결과 없음 |

## 10. 외부 연계 (결재 모듈 사용 방식)

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재선 지정 컴포넌트 | IncSanctnLine.jsp (업무 화면 53곳 include) | 수신(호출됨) | 팝업 + ajax | findSanctnGroup.do 팝업 → ajaxGroupUserList.do → opener.fn_setFindSanctnGroup(groupUserList)로 결재자 행 채움 | 사용자 조작 | React 결재선 컴포넌트에서 그룹 API 호출 | Sanctn_pgm_request.md 7.1 |
| 결재 엔진 | SanctnService | 간접 | GenericServiceImpl | insert/update/delete 시 getSanctnId/comSanctn 호출되나 sanctnVriablNm 없음 → 결재 없음 | - | 호출 제거 | {G}/GenericServiceImpl.java:L110-146 |

- 그룹은 결재선 "초기값"만 제공. 실제 결재선은 업무 저장 시 결재 엔진이 TB_COSY_SANCTN_USER에 저장하므로, 그룹 변경이 진행 중 결재에 영향을 주지 않음.

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | 공통 (StringUtil.exceptionMsg) | 구조화 로그 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 공통 | 공통 기준선 | 공통 결정 | |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 정합성 | 동시 등록 시 그룹 ID 중복 없음 | 중복 0 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | 공개 범위(A/D/N)·소유자 규칙, 결재자 순서 저장 | 규칙 표 통과 |
| SQL 결과 비교 | list/groupOthbcList/groupUserList | AS-IS 일치 |
| 통합 | 관리부서·현업 메뉴 CRUD, 업무 화면 결재선에서 그룹 선택 | 시나리오 통과 |
| 보안 | 타인 그룹 수정·삭제·조회 차단 | 403 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | javax.servlet 의존 제거 | 2.1 | TC-ENV-001 | |
| REQ-LIB-001 | SanctnGroupService/Mapper의 POI `T` import를 제거하고 그룹 결재자 DTO 타입으로 바꾼다 | 3.1 | TC-LIB-001 | |
| REQ-EGV-001 | GenericController/GenericServiceImpl 상속과 결재·첨부 자동 호출을 제거한다 | 5.1, 6.3 | TC-EGV-001 | |
| REQ-DAT-001 | SanctnGroupMapper.xml 9개 SQL을 이관하고 결과를 비교한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | SANCTN_GROUP_ID MAX+1 채번을 시퀀스/채번 테이블로 바꾼다 (SGI_+10자리 형식 유지) | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 그룹 결재자 중복 지정은 검증 오류로 반환한다 (PK 위반 방지) | 6.2 | TC-DAT-003 | |
| REQ-WEB-001 | 관리부서(COM_910103)·현업(COM_920103) 메뉴와 업무 화면 결재선 팝업이 같은 `/api/approvals/line-groups` API를 쓰도록 메뉴 공통으로 설계한다 (mine/selectable 조건으로 구분) | 7.1, 공유 현황 | TC-WEB-001 | |
| REQ-WEB-002 | 상속 URL(save/ajax*/updateSttus/duplchk/listAll/exceldown*)을 만들지 않는다 | 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 입력 검증을 Bean Validation으로 옮기고 결재자 1명 이상·배열 길이 일치·중복 금지를 추가한다. 요청으로 검증 폼을 바꿀 수 없게 한다 | 7.1, 8.2 | TC-WEB-003 | |
| REQ-SEC-001 | 그룹 수정·삭제는 소유자만, 상세·결재자 조회는 소유자 또는 공개 범위(A/D) 해당자만 허용한다. 수정 시 소유자(USER_ID)를 바꾸지 않는다 | 8.2 | TC-SEC-001 | |
| REQ-SEC-002 | 사용자 ID·부서 ID는 서버 세션에서만 결정한다 (suserId/sdeptId 바인딩 차단) | 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | 메뉴별 권한 분리 필요 여부를 결정한다 (AS-IS SECU_AT='N') | 8.1 | TC-SEC-003 | |
| REQ-INT-001 | React 결재선 공통 컴포넌트에서 그룹 선택 시 결재자 목록(인사 현재 이력 기준)을 결재선 행 형식으로 반환한다 | 10 | TC-INT-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향**: findSanctnGroup/ajaxGroupUserList 응답 형식(groupUserList 필드: sanctnUserId, sanctnUserBgnde, sanctnUserSeCdId, userNm, deptNm 등)을 IncSanctnLine(.Base).jsp의 fn_setFindSanctnGroup이 그대로 결재선 행으로 씀 → 관리 화면용으로 필드를 바꾸면 업무 화면 53곳의 결재선 지정이 깨짐 | 중 | 중 | 그룹 결재자 DTO를 결재선 행 DTO와 공유, 계약 테스트 | |
| RSK-002 | **공유로 인한 변경 영향**: groupOthbcList의 노출 조건(결재자 2명 이상, USE_AT='Y')을 바꾸면 모든 업무 화면의 그룹 선택 목록이 바뀜 | 하 | 중 | 조건을 API 파라미터로 명시 | |
| RSK-003 | IDOR로 타인 그룹 변경·소유권 탈취 (AS-IS 운영 중) | 중 | 중 | REQ-SEC-001 | |
| RSK-004 | groupUserList가 현재 인사 이력과 INNER JOIN → 퇴직자가 조용히 빠진 결재선이 채워짐 | 하 | 중 | 응답에 제외 인원 표시 여부 결정 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 뷰 경로 `/cosy/sanctn/` 끝 슬래시로 생기는 `tilessub/cosy/sanctn//SanctnGroupList` 뷰 이름의 Tiles 매칭 방식 | 7.1 | 개발팀 | | 미결 | AS-IS 동작 중이므로 와일드카드 매칭으로 추정 |
| 2 | 퇴직자 포함 그룹 처리 정책 | 15.1 | 업무 담당 | | 미결 | |
| 3 | 메뉴별 권한 분리 여부 | 8.1 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| /sanctn/group/list.do, search.do | GET /api/approvals/line-groups?mine=true |
| view.do, modify.do | GET /api/approvals/line-groups/{id} |
| insert.do / update.do / delete.do | POST / PUT / DELETE /api/approvals/line-groups[/{id}] |
| findSanctnGroup.do | GET /api/approvals/line-groups?selectable=true |
| ajaxGroupUserList.do | GET /api/approvals/line-groups/{id}/users |
| selectKey MAX+1 | 시퀀스/채번 테이블 |
| SanctnGroup.xml (commons-validator) | Bean Validation |
| @SessionAttributes | 제거 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] egovframework.rte: BaseException, EgovMap, EgovWebUtil
- [x] javax.servlet: HttpServletRequest
- [x] `${}`: 0건
- [x] Oracle 종속: MAX+1 채번(TO_NUMBER/SUBSTR/LPAD/NVL), `||`
- [x] @SessionAttributes, DISALLOWED_FIELDS 빈 배열
- [x] 잘못된 import: org.apache.poi.ss.formula.functions.T

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 그룹 DTO·Bean Validation·소유자/공개 범위 규칙 구현
2. Mapper 이관, 채번 변경, SQL 결과 비교
3. 그룹 API 제공 → React 관리 화면·결재선 공통 컴포넌트 연결
4. /sanctn/group/* 폐기
