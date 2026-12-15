# Mndt 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 3개)

화면-프로그램 매핑서 3장 No.27. 권한·결재 위임(TB_COSY_MNDT 위임 마스터, TB_COSY_MNDT_KND 위임 종류)을 신청·조회·종료하는 Controller(`/cosy/mndt/*`)입니다. 위임 데이터는 이 화면만이 아니라 **로그인 시 권한 계산(context-security.xml jdbcAuthoritiesByUsernameQuery)** 과 **결재 수신자 대리 지정(SanctnServiceImpl)** 에 직접 쓰이므로, 위임 데이터 변경은 사용자 권한과 결재 흐름을 바꿉니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| COM_010401 | 시스템 업무 > 위임 > 위임조회 | 기타(시스템관리 COM_005_001) | 진입(전체 완료 위임 조회·엑셀) | `/cosy/mndt/listAll.do`, searchAll.do, view.do, exceldown.do (화면에 regist.do 버튼도 있음) | MndtAllList.jsp:L30, L36-37, L100-101 / MndtView.jsp:L55 |
| COM_910201 | 나의 업무(관리부서) > 위임 > 위임신청 | 관리부서 CPW (COM_005_002) | 진입(본인 위임 신청·수정·삭제·종료, 결재 상신) | `/cosy/mndt/list.do`, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, updateMndtEnd.do | MndtList.jsp:L34, L42, L112, L124, L136 / MndtRegist.jsp:L83, L86, L166-167 / MndtView.jsp:L57-63, L89, L100 |
| COM_920201 | 나의 업무(현업) > 위임 > 위임신청 | 현업 CPS (COM_005_003) | 진입(COM_910201과 동일 화면·URL) | 동일 | 동일 |

출처(메뉴·자원): blueit/cpms/DATABASE/COMSOL/20.INSERT/INSERT_COMSOL_MENU.sql:L28-29, L98-99, L140-141(메뉴), L185-196(자원 COM_010401_01·02, COM_010402_01~10), L623-626(COM_010401 매핑: _01 listAll, _02 searchAll, COM_010402_03 view, COM_010402_09 exceldown), L853-861(COM_910201: COM_010402_01~08, _10), L992-1000(COM_920201: 동일).

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 항목 | COM_010401 (위임조회) | COM_910201 / COM_920201 (위임신청) | 근거 |
|---|---|---|---|
| 목록 URL | listAll/searchAll.do — **오버라이드**, `mndtSrchTy="A"` 강제 → 전 사용자의 **완료(COM_021_005)** 위임만, 20건 페이징, 뷰 MndtAllList | list/search.do — 상속, mndtSrchTy 빈 값 → `MNDT_USER_ID = suserId OR UPD_USER_ID = suserId`(본인 건, 전 상태) | MndtController.java:L39-62, MndtMapper.xml:L81-89 |
| 상세 화면 버튼 | srchPage='ALL'이면 목록 버튼만 listAll로. 수정·삭제 버튼은 `calBtn`(CommonVO 기본 true) && 로컬서버(COM_013_001)이면 표시 → 조회 메뉴에서도 보임 | 목록·등록·수정·삭제, 완료+시작 전(P)이면 "위임삭제", 완료+진행 중(N)이면 "위임종료" | MndtView.jsp:L53-71, blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L144 |
| 엑셀 | exceldown.do 오버라이드(mndtSrchTy='A', 전체 완료 위임) | 자원 미매핑(화면 버튼 없음) | MndtController.java:L84-111 |
| 등록 | MndtAllList.jsp:L37에 regist.do 버튼 있으나 COM_010401에 regist 자원 미매핑 → 해당 메뉴 권한만 있으면 거부(Rsc_pgm_request.md 8.1 ③) | 결재선 include(`/sanctn/incSanctnLine.do`, psanctnKndId=COM_00001), 임시저장/결재상신(sttusCdId hidden에 COM_021_003 설정) | MndtRegist.jsp:L12-20, L119-170 |
| 부서 구분 | - | 관리부서·현업이 같은 URL·SQL, 부서 분기 없음 | MndtMapper.xml 전체 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

표기 규칙은 템플릿 0장을 따릅니다. 출처 약어:

| 약어(파일명) | 전체 경로 |
|---|---|
| MndtController.java 외 mndt 패키지 Java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/mndt/ |
| MndtMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cosy/mndt/MndtMapper.xml |
| Mndt.xml (validator) | blueit/cpms/src/main/resources/validator/cosy/mndt/Mndt.xml |
| Mndt{List,AllList,View,Regist}.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cosy/mndt/ |
| SanctnServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/sanctn/SanctnServiceImpl.java |
| context-security.xml | blueit/cpms/src/main/resources/spring/context-security.xml |
| INSERT_COMSOL_MENU.sql / INSERT_COMSOL_CODE.sql | blueit/cpms/DATABASE/COMSOL/20.INSERT/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — MndtController (사용 메뉴 3개) / 권한·결재 위임 |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 3.x 계열 / Spring 3.2 / Spring Security 3.2(egov-security) / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Spring Security 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 4개(전체목록, 본인목록, 상세, 등록) → React 화면, 결재선 include는 결재 모듈 컴포넌트 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | MndtController(119줄), MndtService(20), MndtServiceImpl(137), MndtMapper(22), MndtVO(323), MndtMapper.xml(183줄, SQL 10개 + sql 조각 1), Mndt.xml, JSP 4개(518줄) |
| 제외 범위 | 결재 모듈(com.tyli.cpms.cosy.sanctn), 인증 SQL(context-security.xml) — 의존 관계만 |
| 전환 원칙 | 위임 API는 세 메뉴 공통으로 설계하되 "전체 조회(관리)"와 "본인 신청"을 권한으로 분리. 위임 상태 변경은 결재 콜백으로만 |
| 전제 조건 | TB_COSY_MNDT / TB_COSY_MNDT_KND 스키마 유지 |
| 제약 사항 | 위임 반영 시점(로그인 시 권한 계산) 유지 또는 개선 결정 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 위임자 / 대리자 | MNDT_USER_ID(+MNDT_USER_BGNDE) / AGENT_USER_ID(+AGENT_USER_BGNDE) — 인사이력 기준일과 함께 저장 |
| 위임 종류(COM_019) | 001 메뉴권한, 002 결재 (INSERT_COMSOL_CODE.sql) |
| 위임 상태(COM_021) | 001 작성, 002 회수, 003 진행, 004 반려, 005 완료 |
| 위임서버(COM_013) | 001 로컬서버, 002 동기화서버 |
| MNDT_END_AT | 조회 시 계산: N 진행 중, P 시작 전, Y 종료 (MndtMapper.xml:L37-41) |

## 2. AS-IS 시스템 현황

공통 기준선. 고유 사항:

| 항목 | 내용 | 출처 |
|---|---|---|
| 세션 사용 | `@SessionAttributes(types=MndtVO.class)` | MndtController.java:L32 |
| 소스 규모 | Java 5개 621줄 / 오버라이드 2(listAll, exceldown) + 추가 매핑 1(updateMndtEnd.do) / Service 오버라이드 insert, update, delete, sanctnAfterCall / SQL 10개 | |
| 외부 사용 | SanctnServiceImpl이 MndtService.agentUserIdArr 호출(결재 수신자 대리자 추가) | SanctnServiceImpl.java:L19, L50, L596-615 |
| 인증 SQL 사용 | jdbcAuthoritiesByUsernameQuery가 TB_COSY_MNDT·MNDT_KND(COM_019_001, 완료, 기간 내)를 조인해 대리자에게 위임자 권한 부여 | context-security.xml:L60-91 |

## 3. 의존성·라이브러리 분석

공통 기준선. 엑셀 다운로드는 공통 ExcelUtil(POI).

## 4. 설정 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-security.xml | jdbcAuthoritiesByUsernameQuery 안의 위임 서브쿼리(T3) | 대리자 권한 | UserDetailsService에서 위임 권한 합산(Java) | 변경 | L77-90 |
| validator | Mndt.xml: mndtNm(required, maxByte), mndtKndCdIdArr, mndtBgnde/mndtEndde(required, date), mndtUserId, agentUserId(required) | 입력 검증 | Bean Validation + 기간 선후·본인 위임 금지 검증 | 대체 | Mndt.xml:L9-39 |

## 5. eGov 프레임워크 의존 코드 분석

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController | 상속 | MndtController.java:L33 | 상속 URL + 오버라이드 | REST Controller | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | MndtServiceImpl.java:L178 | insert/update 시 fileService·sanctnService 호출 | 일반 @Service | 중 |
| EgovMap | 사용 | MndtServiceImpl.java:L225-228, L240-261 | 종류 저장 파라미터, 대리자 목록 | DTO | 하 |
| egovframework @Mapper | 어노테이션 | MndtMapper.java | MyBatis | @Mapper | 하 |
| BaseException / EgovBizException | throws/catch | 전반 | 예외 | 업무 예외 | 하 |

공통컴포넌트: 첨부파일(FileService.comFile — 상세에서 `/file/fileList.do` import, MndtView.jsp:L45-47), **결재(사내 결재 모듈 com.tyli.cpms.cosy.sanctn)** — 10장.

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 dataSource 1개.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cosy/mndt/MndtMapper.xml | MyBatis | MndtMapper | 10 (+sql 조각 1) | **XMLAGG/XMLELEMENT/EXTRACT**(문자열 집계), TO_CHAR/TO_DATE, SYSDATE, LPAD/NVL/SUBSTR 채번, CASE | LISTAGG 또는 Java 집계로 변경, 채번 개선 | 중 | L1-183 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| mndtColumns | sql 조각 | TB_COSY_MNDT, TB_COSY_CODE×2, TB_COSY_PSN_USER_HIST×2, TB_COSY_MNDT_KND | list, view | - | XMLAGG, TO_CHAR(TO_DATE), SYSDATE 비교로 MNDT_END_AT 계산 | 없음 | | L5-66 |
| list | select (EgovMap) | 위 | listAll/searchAll.do·exceldown.do(COM_010401, mndtSrchTy=A), list/search.do(COM_910201·920201) | srchTy(nm/dc), srchWrd, sttusCdId, mndtKndCdId, mndtSrchTy, **suserId** | `LIKE` on 집계 문자열 | 없음 | 본인 조건이 `suserId` 파라미터 기반 → 바인딩으로 타인 ID 지정 가능(8.1) | L69-92 |
| view | select (VO) | 위 | view.do, modify.do (세 메뉴) | mndtId | | 없음 | 소유자 검사 없음 | L95-98 |
| insert | insert (+selectKey) | TB_COSY_MNDT | insert.do (COM_910201·920201) | 전 필드, sttusCdId(화면 hidden), suserId | `'MGI_'\|\|LPAD(NVL(MAX(TO_NUMBER(SUBSTR(MNDT_ID,5))),0)+1,10,'0') ... WHERE MNDT_SERVER_CD_ID='COM_013_001'`, REPLACE, SYSDATE | 없음 | 6.4 | L100-112 |
| update | update | TB_COSY_MNDT | update.do | 전 필드 + **STTUS_CD_ID = #{sttusCdId}**, SANCTN_ID, MNDT_USER_ID | REPLACE, SYSDATE | 없음 | 상태·위임자를 클라이언트 값으로 갱신(8.1) | L114-133 |
| delete | delete | TB_COSY_MNDT | delete.do | mndtId | - | 없음 | 상태 무관 삭제(완료 위임도) | L135-138 |
| updateSttus | update | TB_COSY_MNDT | MndtServiceImpl.sanctnAfterCall(결재 콜백) / 상속 updateSttus.do·ajaxUpdateSttus.do(미등록) | mndtId, sttusCdId | - | 없음 | | L140-144 |
| updateMndtEnd | update | TB_COSY_MNDT | updateMndtEnd.do | mndtId | `TO_CHAR(SYSDATE,'HH24MI')\|\|'00'` | 없음 | 종료일시를 현재로. 상태·소유자 검사 없음 | L146-151 |
| insertKnd / deleteKnd | insert / delete | TB_COSY_MNDT_KND | mndtKndSave(insert·update), delete | mndtId, mndtKndCdId | - | 없음 | | L153-161 |
| agentUserList | select (EgovMap) | TB_COSY_MNDT, MNDT_KND | SanctnServiceImpl.getSanctnAgentUserIdArr (결재 위임 COM_019_002) | mndtUserId, sttusCdId, mndtKndCdId | `TO_CHAR(SYSDATE,'YYYYMMDDHH24MISS') BETWEEN ...` | 없음 | 결재 수신자에 대리자 추가 | L166-181 |

- XML에 없는 GenericMapper id: duplchk, save → ajaxDuplChk/save/ajaxSave 실패.
- `${}` 0건.

### 6.3 트랜잭션

GenericServiceImpl @Transactional + `*Impl.*` AOP. insert: 시간 조합 → super.insert(comFile, getSanctnId, mapper.insert, comSanctn) → mndtKndSave(종류 delete 후 insert)가 한 트랜잭션(MndtServiceImpl.java:L184-194). update는 종류 저장을 먼저 수행 후 super.update(L196-205). 결재 콜백 sanctnAfterCall은 결재 모듈 트랜잭션 안에서 updateSttus(L265-297).

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| MNDT_ID | selectKey `MGI_` + 10자리, `MAX+1`을 **MNDT_SERVER_CD_ID='COM_013_001' 행만 대상으로** 계산 → 동기화서버(COM_013_002) 행이 같은 접두어를 쓰면 중복 가능(확인 필요), 동시 등록 충돌 | TB_COSY_MNDT | 시퀀스 |
| 위임 시각 | 화면 시·분 선택 → `HH+MM+'00'`로 MNDT_BGNTM/ENDTM 조합(VO 기본값 000001/235959) | - | LocalDateTime |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cosy/mndt/*")` (MndtController.java:L30). 뷰 `tilessub/cosy/mndt/Mndt{List,View,Regist}`, 전체 목록은 `MndtAllList`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| **오버라이드** listAll | /cosy/mndt/listAll.do, searchAll.do | POST | String(뷰) | MndtAllList (완료 위임 전체, 20건) | 메뉴 진입, MndtAllList.jsp:L30, MndtView.jsp:L55 (COM_010401) | GET /api/delegations?scope=all&status=COMPLETED | 변경 | MndtController.java:L39-62 |
| 상속 list | /cosy/mndt/list.do, search.do | POST | String(뷰) | MndtList (본인 건) | 메뉴 진입, MndtList.jsp:L34, MndtRegist.jsp:L83, MndtView.jsp:L57 (COM_910201·920201) | GET /api/delegations?scope=mine | 변경 | GenericController.java:L143-164 |
| 상속 view | /cosy/mndt/view.do | POST | String(뷰) | MndtView (첨부 목록 import) | MndtAllList.jsp:L101, MndtList.jsp:L112 (세 메뉴) | GET /api/delegations/{mndtId} | 변경 | GenericController.java:L203-218 |
| 상속 regist / modify | /cosy/mndt/regist.do, modify.do | POST | String(뷰) | MndtRegist (결재선 include) | MndtList.jsp:L42, MndtView.jsp:L58, L62, MndtAllList.jsp:L37 | (React 폼) | 제거 | GenericController.java:L228-261 |
| 상속 insert / update (+Service 오버라이드) | /cosy/mndt/insert.do, update.do | POST | RedirectView → view.do | 검증 → 시간 조합 → 첨부·결재ID → DML → 종류 저장 → 결재 상신 | MndtRegist.jsp:L164-170 | POST /api/delegations, PUT /api/delegations/{id}, POST /api/delegations/{id}/submit | 변경 | GenericController.java:L308-367, MndtServiceImpl.java:L184-205 |
| 상속 delete (+Service 오버라이드) | /cosy/mndt/delete.do | POST | RedirectView → list.do | 종류 삭제 → comFile("D")·comSanctn("D") → 마스터 삭제 | MndtList.jsp:L136, MndtRegist.jsp:L86, MndtView.jsp:L63, L100 | DELETE /api/delegations/{id} | 변경 | MndtServiceImpl.java:L207-211 |
| 추가 updateMndtEnd | /cosy/mndt/updateMndtEnd.do | POST | RedirectView → list.do | 종료일시=현재 | MndtList.jsp:L124, MndtView.jsp:L89 | POST /api/delegations/{id}/end | 변경 | MndtController.java:L64-82 |
| **오버라이드** exceldown | /cosy/mndt/exceldown.do | POST | void(POI) | 위임명·기간·위임자·대리자·종류 (전체 완료 위임) | MndtAllList.jsp:L36 (COM_010401) | GET /api/delegations/export?scope=all | 변경 | MndtController.java:L84-111 |

**(B) 추가 매핑**: updateMndtEnd.do(위 표).

**(C) 상속만 된 URL**: ajaxList/ajaxListAll/ajaxView(동작 — ajaxListAll은 suserId 조건, mndtSrchTy 파라미터로 전체 조회 가능), ajaxInsert/ajaxUpdate/ajaxDelete(동작), **updateSttus.do/ajaxUpdateSttus.do(updateSttus SQL 존재 → 위임 상태를 직접 '완료'로 변경 가능)**, save/ajaxSave/ajaxDuplChk(SQL 없음), exceldownJxls/exceldownJsp. 모두 TB_COSY_RSC 미등록 → 로그인 사용자 누구나 호출 가능(Rsc_pgm_request.md 8.1 ③).

### 7.2 API 설계 원칙

공통 원칙. 고유: scope(all/mine)는 서버가 권한으로 결정, 상태 전이(작성→진행→완료/반려/회수, 완료→종료)는 전용 액션 API로만.

### 7.3 Interceptor·Filter·ArgumentResolver

@InitBinder DISALLOWED_FIELDS 빈 배열(MndtController.java:L113-118) → **suserId, sttusCdId, mndtUserId, mndtSrchTy, sanctnId** 모두 바인딩 가능. CustomInterceptor 공통.

### 7.4 예외 처리

공통(예외 삼킴). sanctnAfterCall은 예외를 BaseException으로 다시 던져 결재 트랜잭션 롤백(MndtServiceImpl.java:L290-296).

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 첨부 | GenericServiceImpl.comFile (unityId) + 상세 `/file/fileList.do` | 공통 모듈 | 공통 파일 API |
| 엑셀 다운로드 | ExcelUtil.excelDownload, 전체 완료 위임(페이징 없음) | - | POI SXSSF |

### 7.6 CORS·세션 (React 연계)

세션 VO 제거. 결재선 include(`/sanctn/incSanctnLine.do`)는 결재 모듈 React 컴포넌트로.

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 자원 | COM_010401_01·02, COM_010402_01~10 | 사용 API만 | INSERT_COMSOL_MENU.sql:L185-196 |
| 메뉴별 | COM_010401: listAll, searchAll, view, exceldown / COM_910201·920201: list~delete, updateMndtEnd | REQ-SEC-001 | L623-626, L853-861, L992-1000 |
| **위임을 통한 권한 상승 경로** | 대리자 권한 = 위임자 권한(로그인 시 jdbcAuthoritiesByUsernameQuery가 `STTUS_CD_ID='COM_021_005'` + 종류 COM_019_001 + 기간 내 위임을 조인). 그런데 ① insert/update가 **sttusCdId를 화면 hidden 값 그대로 저장**(MndtMapper.xml:L109, L120), ② **mndtUserId도 hidden 값**(MndtRegist.jsp:L13, 서버 검증 없음), ③ 미등록 updateSttus.do/ajaxUpdateSttus.do로 상태 직접 변경 가능 → 사용자가 위임자=관리자, 대리자=본인, 상태=완료로 저장하면 결재 없이 다음 로그인부터 관리자 권한 획득 가능(소스상 판단, 검증 필요) | 위임자=세션 사용자 강제, 상태는 결재 콜백만 변경, 위임 권한은 승인 이력 검증 후 부여 | context-security.xml:L77-90, 좌동 |
| 소유자 검사 | view/update/delete/updateMndtEnd에 위임자 본인 검사 없음(mndtId만 알면 타인 위임 수정·삭제·종료) | 위임자·대리자·관리자만 | MndtMapper.xml:L95-151 |
| 본인 목록 조건 | `suserId` 파라미터로 타인 ID 지정 시 타인 위임 목록 조회 | 세션 사용자 | MndtMapper.xml:L87 |
| 화면 제어만 | 수정·삭제 버튼 calBtn(항상 true), 종료·위임삭제 버튼은 상태 조건만 — 서버 검증 없음 | 서버 상태 전이 검증 | MndtView.jsp:L60-71 |
| 반영 시점 | 위임 권한은 로그인 시 계산 → 위임 시작·종료가 대리자의 현재 세션에 즉시 반영되지 않음. 시간 비교는 `TO_CHAR(SYSDATE,'YYYYMMDDHH24')`(10자리)와 14자리 일시 문자열 비교라 시작·종료 경계 시각이 어긋날 수 있음(확인 필요) | 요청 시점 권한 평가 또는 세션 갱신 | context-security.xml:L85 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] **권한 상승(위임 상태·위임자 위조)** — 8.1
- [ ] 소유자 검사 부재(IDOR)
- [ ] 미등록 상속 URL(updateSttus, ajax 쓰기)
- [ ] 감사 위조: suserId 바인딩(RGS/UPD_USER_ID)
- [ ] XSS: 목록·상세는 `<c:out>` 사용 — 양호(확인 범위: MndtView.jsp)

## 9. 배치·스케줄러

해당 없음(mndt 패키지 org.quartz/@Scheduled 0건). 위임 종료는 조회 시 MNDT_END_AT 계산과 인증 SQL 기간 조건으로 처리(배치 없음).

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 결재(사내 결재 모듈) | com.tyli.cpms.cosy.sanctn | 송수신 | 내부 호출 | ① 등록 화면 결재선 include(psanctnKndId=COM_00001) ② GenericServiceImpl.insert/update에서 sanctnService.getSanctnId → mapper → comSanctn("S") (요청 파라미터 sanctnVriablNm 기반) ③ 결재 상태 변경 시 결재 모듈이 sanctnAfterCall(sanctnMap) 호출 → 결재상태 COM_011_001~005를 위임상태 COM_021_001~005로 1:1 매핑해 updateSttus | 이벤트 | 결재 완료 이벤트 → 위임 상태 전이 서비스 | MndtRegist.jsp:L17-20, blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L110-133, MndtServiceImpl.java:L265-297 |
| 결재 대리 수신 | SanctnServiceImpl | 수신(조회) | 내부 호출 | getSanctnAgentUserIdArr: 결재 위임(COM_019_002) 완료·기간 내 대리자 ID를 수신자 배열에 추가 | 결재 시 | 동일 서비스 이관 | SanctnServiceImpl.java:L596-615, MndtMapper.xml:L166-181 |
| 동기화서버 위임 | (COM_013_002) | 확인 필요 | 확인 필요 | 동기화 위임은 수정·삭제 버튼 숨김(MndtView.jsp:L60). 동기화 적재 경로는 이 패키지에 없음 | - | 확인 필요 | 15.2 |

## 11. 로깅·예외·모니터링

CustomInterceptor 시스템 로그(list/listAll/view/insert/update/delete/exceldown). updateMndtEnd.do는 getUrls 목록에 없어 기록되지 않음(blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L45-63). 위임은 권한 부여 행위이므로 생성·승인·종료를 보안 감사 로그로 기록(REQ-LOG-001).

## 12. 빌드·배포·운영 환경

공통 기준선. 전용 사항 없음.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 보안 | 결재 완료 없이 위임 권한이 부여되는 경로 | 0건 | 침투 테스트 |
| NF-002 | 정확성 | 위임 시작·종료 시각 경계에서 권한 부여/회수 | 분 단위 일치 | 경계 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | list(scope별), view, insert(채번·종류), update, delete, updateMndtEnd, updateSttus, agentUserList | AS-IS 일치 |
| 메뉴별 | COM_010401 전체 완료 조회·엑셀 / COM_910201·COM_920201 본인 신청·상신·종료 | 권한 매트릭스 |
| 연계 | 결재 완료 → 위임 완료 → 대리자 로그인 권한 반영 / 결재 위임 대리자 수신 | 시나리오 통과 |
| 보안 | 상태·위임자 위조, 타인 위임 수정, 미등록 URL | 모두 거부 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 위임 목록·상세·엑셀을 `/api/delegations` 하나로 제공하고 scope(all/mine)를 권한으로 결정해 세 메뉴가 같은 API를 쓴다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 위임 상태 전이(상신·종료·삭제)를 전용 액션 API로 제공하고 상태 조건을 서버에서 검사한다 | 7.1, 8.1 | TC-WEB-002 | |
| REQ-WEB-003 | 상속으로만 생긴 updateSttus/ajax 쓰기/ajaxListAll URL을 만들지 않는다 | 7.1 (C) | TC-WEB-003 | |
| REQ-SEC-001 | 전체 조회·엑셀은 COM_010401 권한, 신청·수정·종료는 COM_910201 또는 COM_920201 권한으로 분리한다 (MndtAllList의 등록 버튼 정리) | 공유 현황, 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 위임자는 세션 사용자로 강제하고, 위임 상태(STTUS_CD_ID)는 결재 콜백 외에는 변경하지 못하게 한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 상세·수정·삭제·종료는 위임자(또는 관리자)만 가능하게 소유자 검사를 한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 위임 권한 부여는 승인 완료·기간 내 위임만 반영하고, 반영 시점(로그인 시/요청 시)을 결정해 구현한다 | 8.1, 4 | TC-SEC-004 | |
| REQ-SEC-005 | 위임자=대리자, 종료일<시작일, 기간 중복 위임을 서버에서 거부한다 | 4 | TC-SEC-005 | |
| REQ-DAT-001 | MndtMapper.xml SQL 10개를 이관하고, XMLAGG 집계는 LISTAGG 또는 Java 집계로 바꿔 결과가 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | MNDT_ID 채번을 서버 구분 없이 유일하게 한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | RGS/UPD_USER_ID는 세션 사용자로 기록한다 | 8.2 | TC-DAT-003 | |
| REQ-INT-001 | 결재 완료 이벤트로 위임 상태를 전이하고(COM_011→COM_021 매핑 유지), 결재 위임 대리 수신(agentUserList)을 동일하게 제공한다 | 10 | TC-INT-001 | |
| REQ-LOG-001 | 위임 생성·승인·종료·삭제를 보안 감사 로그로 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — list SQL 분기**: 같은 list SQL이 mndtSrchTy='A'(전체 완료)와 본인 조건을 분기. 신청 화면용으로 조건을 바꾸면 위임조회 화면·엑셀 결과가 바뀌고, 반대로 조회 화면용 변경이 본인 목록에 섞임 | 중 | 중 | scope별 쿼리 분리, 세 메뉴 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 — 메뉴 외 소비자**: TB_COSY_MNDT 구조·상태 코드·기간 컬럼 형식을 바꾸면 인증 권한 계산 SQL과 결재 대리 수신이 함께 깨짐(로그인 권한 누락 또는 과다 부여) | 상 | 중 | 인증·결재 모듈과 동시 전환, 위임 시나리오 통합 테스트 | |
| RSK-003 | **공유로 인한 변경 영향 — 관리부서/현업 동일 URL**: 두 신청 메뉴가 같은 자원 ID(COM_010402_*)를 공유. 한 부서만 기능을 바꾸려면 자원 분리 필요 | 하 | 하 | API는 공통, 권한만 메뉴별 | |
| RSK-004 | 권한 상승 경로가 TO-BE 전까지 운영에 존재 | 상 | 중 | 즉시 조치 검토(상태 서버 고정) | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 동기화서버(COM_013_002) 위임 데이터의 적재 경로와 MNDT_ID 체계 | 6.4, 10 | 개발팀 | | 미결 | |
| 2 | 위임 권한 반영 시점(로그인 시 유지 / 요청 시 평가) | 8.1 | 보안·업무 | | 미결 | |
| 3 | 위임조회(COM_010401)에서 수정·삭제·등록 허용 여부 | 공유 현황 | 업무 담당 | | 미결 | |
| 4 | 운영 DB에 결재 없이 완료 상태인 위임 존재 여부 점검 | 8.1 | 운영팀 | | 미결 | |

## 부록 A. 전환 매핑

| AS-IS | TO-BE |
|---|---|
| listAll/searchAll.do, list/search.do | GET /api/delegations?scope=all\|mine |
| view/modify.do | GET /api/delegations/{id} |
| insert/update/delete.do | POST/PUT/DELETE /api/delegations[/{id}] |
| updateMndtEnd.do | POST /api/delegations/{id}/end |
| exceldown.do | GET /api/delegations/export |
| sanctnAfterCall | 결재 완료 이벤트 리스너 |
| jdbcAuthoritiesByUsernameQuery 위임 서브쿼리 | UserDetailsService 위임 권한 합산 |

## 부록 B. 소스 분석 체크리스트

- [x] eGov 상속: GenericController/GenericServiceImpl, @Mapper, EgovMap
- [x] javax: javax.servlet.http.HttpServletRequest/Response (MndtController.java:L7-8)
- [x] `${}` 0건 / Oracle: XMLAGG, TO_CHAR/TO_DATE, LPAD, SYSDATE
- [x] SQL 없는 상속 Mapper id: duplchk, save
- [x] 화면 제어만: 수정·삭제·종료 버튼(calBtn, 상태 조건)
- [x] DISALLOWED_FIELDS 빈 배열
- [x] 결재 연동: 있음(10장) / 배치: 없음

## 부록 C. 전환 작업 단계

1. 결재 모듈·인증 권한 계산과 함께 위임 도메인 서비스 설계(상태 전이 고정)
2. 위임 API(scope·소유자·상태 검증) 구현
3. 결재 완료 이벤트 연동, 대리 수신 이관
4. 권한 상승 시나리오 포함 보안 테스트 후 전환
