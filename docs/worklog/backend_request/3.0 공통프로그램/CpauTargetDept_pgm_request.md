# CpauTargetDept 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 4개)

화면-프로그램 매핑서 3장 No.9. `CpauTargetDeptController`(`/cpau/targetdept/*`)는 자점감사의 **대상부서(기준정보)** 를 관리한다. CPA_010404가 진입 메뉴다. CPA_010401·CPS_010406은 대상부서 선택 팝업(`popup/*`)을 호출하고, CPA_010403은 URL 호출 없이 대상부서 메시지 키와 데이터를 간접적으로 쓴다. 메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L156(CPS_010000 내부통제 점검), L180(CPS_010400 자점감사), L181, L183, L184, L186.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPA_010401 | 내부통제 점검 > 자점감사 > 자점감사 계획관리 (L181) | 기타 (감사 담당 CPA_ 메뉴, ROLE_ADMIN/MANAGE/CNFIT/AUDIT) | **팝업** — 다건 선택(viewType=M), 이미 고른 부서 ID 배열(targetDeptIdArr) 전달 | /cpau/targetdept/popup/list.do, popup/ajaxList.do | blueit/cpms/WebContent/WEB-INF/jsp/cpau/plan/CpauPlanRegist.jsp:L149-159, L163(fn_setTargetDept) / blueit/cpms/WebContent/WEB-INF/jsp/cpau/targetdept/CpauTargetDeptPopupList.jsp:L174 |
| CPA_010403 | 내부통제 점검 > 자점감사 > 자점감사 검토관리 (L183) | 기타 (감사 담당) | **URL 호출 없음** — 검토 화면(/cpau/excmng/*)이 계획 상세 include에서 대상부서 메시지 키(cpw.au.targetDept.*)와 TB_CPAU_TARGET_DEPT 조인 데이터를 표시 (매핑서 재확인 필요) | 없음 | blueit/cpms/WebContent/WEB-INF/jsp/cpau/exc/CpauExcMngView.jsp:L12 → blueit/cpms/WebContent/WEB-INF/jsp/cpau/plan/IncCpauPlanView.jsp:L32-33 / blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpau/plan/CpauPlanMapper.xml:L169 |
| CPA_010404 | 내부통제 점검 > 자점감사 > 대상부서 관리 (L184) | 기타 (감사 담당) | **진입** (메인 프로그램) | /cpau/targetdept/list.do, search.do, view.do, regist.do, modify.do, save.do, update.do, delete.do, exceldown.do, temp/exceldown.do (+ 공통 /find/dept/list.do, /excel/upload.do) | CpauTargetDeptList.jsp:L32, L40, L41, L94 / CpauTargetDeptRegist.jsp:L24-26, L42, L76 / CpauTargetDeptModify.jsp:L32, L34, L51 / CpauTargetDeptView.jsp:L36-40 |
| CPS_010406 | 내부통제 점검 > 자점감사 > 감사담당자 등록 (L186) | 현업 CPS (ROLE_STOPRT 포함 CPS_ 권한 전체) | 팝업 — **단건 선택(viewType=S)**, 선택 시 opener.fn_setTargetDept(vo) | /cpau/targetdept/popup/list.do, popup/search.do | blueit/cpms/WebContent/WEB-INF/jsp/cpau/targetuser/CpauTargetUserRegist.jsp:L158-161, L164-168 / CpauTargetDeptPopupList.jsp:L32, L96, L219-225 |

**데이터 수준 공유** (이 프로그램의 테이블을 다른 프로그램이 직접 조인):

| 테이블 | 사용 프로그램 | DEL_AT='N' 조건 | 출처 |
|---|---|---|---|
| TB_CPAU_TARGET_DEPT | CpauPlan (계획 대상부서 목록 표시) | **없음** — 삭제된 대상부서도 계획 부서 목록에 대상유형과 함께 나옴 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpau/plan/CpauPlanMapper.xml:L169-170 |
| TB_CPAU_TARGET_DEPT | CpauPlan (수행부서 생성 insertAllExcDept, 대상유형·지정부서 UNION) | 있음 (A.DEL_AT='N', 부서상태 COM_001_001) | CpauPlanMapper.xml:L196-199, L209-212 |

cpau는 cpia(점검항목·보고항목도 조인)와 달리 TB_CPAU_TARGET_DEPT를 조인하는 프로그램이 CpauPlan 하나다(sqlmap 전체 grep 결과, cpau/targetdept 제외 3건).

### 메뉴·파라미터별 동작 분기

| URL | 분기 조건 | 메뉴별 동작 | 출처 |
|---|---|---|---|
| popup/list.do | `viewType` = M | CPA_010401: 체크박스 다건 선택 + 하단 선택 목록, 검색·페이징은 popup/ajaxList.do(JSON, pageSize 5, page_unit 10), 선택 결과 `[{deptId, deptNm, targetTyCdNm}]`를 opener.fn_setTargetDept(arr)로 전달 | CpauTargetDeptPopupList.jsp:L26-44, L163-185, L228-243, L305-319 |
| popup/list.do | `viewType` = S (또는 빈 값) | CPS_010406: 행 클릭 단건 선택 `{deptId, deptNm, deptBgnde}`, 검색은 popup/search.do(서버 렌더링). 호출 화면은 `targetDeptId`도 보내지만 서버에서 쓰지 않음(확인: Controller는 viewType만 복원) | CpauTargetDeptPopupList.jsp:L31-35, L96, L219-225, CpauTargetUserRegist.jsp:L160, CpauTargetDeptController.java:L146-152 |
| popup/list.do | `targetDeptIdArr` (M 호출 시 기존 선택 부서) | 호출 화면이 보내지만 **서버·팝업 모두 사용하지 않음**(팝업 선택 맵이 빈 상태로 시작) — 이미 선택한 부서가 표시되지 않음. 대신 호출 화면 fn_setTargetDept가 같은 deptId 행 중복 추가를 막음 | CpauPlanRegist.jsp:L151-158, L163-170, CpauTargetDeptController.java:L143-165 |
| popup/list.do, popup/ajaxList.do | 고정 조건 | `srchDelAt=COM_001_001`(부서 상태 '사용')을 서버가 강제. 대상부서 삭제분(A.DEL_AT='N')은 SQL이 항상 제외 | CpauTargetDeptController.java:L153, L170, CpauTargetDeptMapper.xml:L34 |
| popup/list.do vs search.do | URL 접미어 | list → VO 초기화(addReference) 후 viewType만 복원, search → 검색조건 유지 | CpauTargetDeptController.java:L146-152 |
| 팝업 검색 유형 | 화면 | 메인 목록은 dept/upDept/bestDept 3종, 팝업은 dept/upDept 2종 | CpauTargetDeptList.jsp:L21-25, CpauTargetDeptPopupList.jsp:L17-20 |
| 권한 경로 | 메뉴 | 팝업 자원(CPA_010404_10/11 = popup/list, popup/search)은 CPA_010404와 **CPS_010406 메뉴에도 매핑**(cpia와 다른 점). CPA_010401이 쓰는 popup/ajaxList.do는 미등록 | INSERT_CPSOL_MENU.sql:L855-856, L2221-2231, L2249-2250 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV/LIB/CFG/EGV/DAT/WEB/SEC/BAT/INT/LOG/BLD/NF) |
| 출처 | `blueit/cpms/...상대경로:L라인` (같은 파일 반복 시 파일명:L라인) |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상(전환 필수, 미처리 시 기동 불가) · 중(오픈 전 처리) · 하(오픈 후 개선) |
| 난이도 | 상(설계 변경 필요) · 중(코드 수정 다수) · 하(설정·치환 수준) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요"로 표기 |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpauTargetDeptController (사용 메뉴 4개) / 프로그램: CpauTargetDept (CpauTargetDeptController, CpauTargetDeptService, CpauTargetDeptServiceImpl, CpauTargetDeptMapper, CpauTargetDeptVO, CpauTargetDeptMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP(Tiles) 5개 + 팝업을 여는 외부 JSP 2개(CpauPlanRegist, CpauTargetUserRegist)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpauTargetDeptController(189줄), CpauTargetDeptService(7줄), CpauTargetDeptServiceImpl(39줄), CpauTargetDeptMapper(10줄), CpauTargetDeptVO(153줄), CpauTargetDeptMapper.xml(137줄, SQL 4개: select 2, insert 1(PL/SQL 블록 MERGE 2 + UPDATE 1), delete 1(PL/SQL 블록 UPDATE 2)), 검증 규칙 validator/cpau/targetdept/CpauTargetDept.xml |
| 제외 범위 | 공통 베이스, 부서 찾기 팝업(/find/dept/list.do), 엑셀 업로드(/excel/upload.do), 엑셀 유틸(ExcelUtil), 대상부서를 조인하는 CpauPlan 본체, 검토관리(CpauExcMng) |
| 전환 원칙 | 업무 로직(대상부서 일괄 등록, 이력 테이블 관리, 논리 삭제) 유지. **같은 구조의 CpiaTargetDept·CpcaTargetDept와 공통 모듈로 합칠지 결정(5.4)** |
| 전제 조건 | DB 스키마(TB_CPAU_TARGET_DEPT, TB_CPAU_TARGET_DEPT_HIST) 변경 없음 |
| 제약 사항 | 계획관리(CPA_010401)·감사담당자 등록(CPS_010406) 화면이 이 팝업에 의존 → 선택 API를 함께 제공 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE | 현재 eGovFrame 기반 CPMS / 전환 후 Spring Boot 기반 CPMS |
| 대상부서 | 자점감사를 받는 부서. PK TARGET_DEPT_ID(=부서ID) |
| 대상유형(TARGET_TY_CD_ID) | 공통코드 CPW_030 '대상부서유형'(본사, FC사업부, FC지점, 독립창구 …) — cpia/cpau/cpca가 같은 코드 그룹 사용 (blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L34, L306-L312) |
| 대상부서 이력(HIST) | 변경일 기준 이력. HIST_ENDDE='99991231'이 현재 행 |
| 폐쇄여부(delAt 화면 표시) | 화면 라벨 "폐쇄여부"는 **부서 상태 코드명(COM_001: 사용/폐쇄)** 이며 대상부서 삭제여부(A.DEL_AT)와 다름 (CpauTargetDeptMapper.xml:L14, L26-27, message-common.properties:L2844) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpauTargetDeptController.java:L8-9, CpauTargetDeptServiceImpl.java:L3 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| 엑셀 | ExcelUtil.excelDownload (POI, 확인 필요) | POI 최신 + SXSSF | 변경 | CpauTargetDeptController.java:L113, L140 |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpauTargetDeptVO.class)` — 메인 화면과 팝업이 같은 세션 키 cpauTargetDeptVO 공유 (CpauTargetDeptController.java:L33) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpau.targetdept | 자점감사 대상부서 | 5 | blueit/cpms/src/main/java/com/tyli/cpms/cpau/targetdept/ |
| (동일 구조) com.tyli.cpms.cpia.targetdept / com.tyli.cpms.cpca.targetdept | 정보보호 자율점검 / 내부통제 자율점검 대상부서 | 각 5 | 5.4 복제 분석 |
| sqlmap/mappers/oracle/cpau/targetdept | MyBatis XML | 1 | |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 398줄 | |
| Controller 수 / URL 수 | 1 / 직접 선언 5개(temp/exceldown, popup/list, popup/search, popup/ajaxList, popup/ajaxSearch) + 오버라이드 4개(addReference, save, modify, exceldown) + 상속 URL 28개 | 화면 실사용 URL 13개 (7.1 A) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 4 (list, view, save, delete) | save·delete는 BEGIN…END PL/SQL 블록 |
| JSP 수 | 5 | List, View, Regist, Modify, PopupList |
| 배치 / 외부 라이브러리 | 0 / 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpauTargetDeptController.java:L27-28 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap(목록, 템플릿 행) | MyBatis @Mapper, DTO | Boot 관리 | 대체 | CpauTargetDeptController.java:L29, CpauTargetDeptMapper.java:L5 |
| 3 | mybatis-paginator | 미확인 | PageBounds | 페이징 DTO | - | 대체 | |
| 4 | Apache POI (ExcelUtil 경유, 확인 필요) | 미확인 | 엑셀 다운로드 | POI 최신 | 최신 | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164 |
| 5 | commons-validator | 미확인 | targetTyCdId 필수, targetRm 1000byte | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpau/targetdept/CpauTargetDept.xml:L8-19 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper/직접 페이징 | 공통 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | import 검색 결과 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 | server.servlet.encoding | web.xml:L31 |
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | XSS 치환 (비고 입력) | 출력 이스케이프 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | SqlSessionFactoryBean, MapperConfigurer | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice *Impl.* | 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| context-excel*.xml / ExcelUtil | 엑셀 빈 | 다운로드 | 엑셀 서비스 | 변경 | 공통 기준선 |
| context-security.xml | sqlRolesAndUrl | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L102-135 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.au.targetDept.* (info, targetTyCdId, targetDept, targetDeptId, targetDeptNm, upperDeptNm, bestUpperDeptNm, targetRm, delAt, msg.noDept) | "자점감사 대상부서" 등 | 라벨·엑셀 헤더·팝업 제목·검증 메시지 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L2836-2845 (cpia의 cpw.ia.* L2596-2605와 info 외 값 동일) |
| message-common.properties | dept.uploadTempInfo | "부서 업로드 템플릿" | 템플릿 파일명 | messages.properties | L494 |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpauTargetDeptVO, CpauTargetDeptService> | 상속 | CpauTargetDeptController.java:L34 | 28개 URL 생성, save/modify/exceldown/addReference 오버라이드 | 명시적 REST, 공통 대상부서 컨트롤러로 통합 검토(5.4) | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CpauTargetDeptServiceImpl.java:L13 | save(일괄)·update 오버라이드, delete는 부모(첨부·결재 호출 후 mapper.delete) | 일반 @Service | 하 |
| GenericMapper + egov @Mapper | 상속 | CpauTargetDeptMapper.java:L1-9 | list/view/save/delete | MyBatis @Mapper | 하 |
| EgovMap | 반환/생성 | CpauTargetDeptMapper.xml:L31(list resultType), CpauTargetDeptController.java:L127-131(템플릿 행) | 목록·엑셀 | DTO | 하 |
| EgovMessageSource | 주입(부모) | CpauTargetDeptController.java:L60, L99-109, L123-135, L163 | 메시지·엑셀 헤더 | MessageSource | 하 |
| BaseException / EgovBizException | throws/삼킴 | Controller 전역 | | 업무 예외 + 공통 처리 | 하 |
| PageBounds | 사용 | CpauTargetDeptController.java:L154, L171 | 팝업 페이징(10건) | 페이징 DTO | 하 |
| EgovUserDetailsHelper (간접) | CommonVO.suserId 초기값 | CommonVO.java:L126 | 등록·수정자 | SecurityContext 주입 | 중 |
| ComDefaultBeanValidator | 부모 호출 | GenericController.java:L997-1012 | save·update 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 부서 찾기 팝업 | /find/dept/list.do (goFindDeptPopup('M')) | Y | 등록 시 부서 다건 선택 | 공통 부서 검색 API | CpauTargetDeptRegist.jsp:L24, blueit/cpms/WebContent/js/common.js:L1839-1841 |
| 엑셀 업로드 | /excel/upload.do (goDeptExcelUp) | Y | 템플릿으로 부서 일괄 입력 → 화면 목록에 추가 | 공통 업로드 API | CpauTargetDeptRegist.jsp:L26, common.js:L1163-1175 |
| 엑셀 다운로드 | ExcelUtil.excelDownload | Y | 목록·템플릿 | 공통 엑셀 서비스 | CpauTargetDeptController.java:L113, L140 |
| 공통코드 | ct:comm (CPW_030 대상유형, COM_001 부서상태) | Y | 검색·등록 | 공통코드 API | CpauTargetDeptList.jsp:L11, L16 |
| 첨부·결재 | GenericServiceImpl.delete가 fileService.comFile("D"), sanctnService.comSanctn("D") 호출 | Y | 대상부서는 첨부·결재 없음 — 요청 파라미터(fileVriablNm, sanctnVriablNm)가 없어 실동작 없음 (확인 필요) | 호출 제거 | GenericServiceImpl.java:L142-145 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGovFrame 최신 ② 순수 Spring Boot ③ 혼합 | 미결 (공통) | 발주 기관 확인 |
| 대상부서 3종(cpia/cpau/cpca) 공통화 | ① 개별 유지 ② 공통 모듈(업무구분 파라미터) ③ 공통 모듈 + cpca 확장 | **③ 권장 (근거 5.4)** | 코드가 이름만 다른 복제본 |

### 5.4 동일 구조 프로그램 복제 분석 (cpia / cpau / cpca targetdept)

이름 치환(Cpia↔Cpau↔Cpca, cpia↔cpau↔cpca, CPIA↔CPAU↔CPCA, cpw.ia↔cpw.au↔cpw.ca) 후 `diff`로 비교한 결과다. cpca/targetdept 자체 분석은 해당 문서 소관이며 여기서는 비교만 기록한다.

**cpau ↔ cpia(정보보호 자율점검 대상부서): 사실상 완전 복제** (같은 결과가 CpiaTargetDept_pgm_request.md 5.4에도 기록됨)

| 구성요소 | 차이 | 출처 |
|---|---|---|
| Controller (189줄 vs 189줄) | 메시지 키 접두어(cpw.au ↔ cpw.ia)와 L46 공백만 다름. 로직·URL·라인 번호 동일 | blueit/cpms/src/main/java/com/tyli/cpms/cpau/targetdept/CpauTargetDeptController.java, blueit/cpms/src/main/java/com/tyli/cpms/cpia/targetdept/CpiaTargetDeptController.java |
| Service / ServiceImpl / Mapper | 차이 없음 (패키지·클래스명만) | 각 패키지 |
| VO (153줄) | serialVersionUID만 다름 | CpauTargetDeptVO.java:L7 / CpiaTargetDeptVO.java:L7 |
| Mapper XML (137줄) | 테이블명(TB_CPAU_* ↔ TB_CPIA_*)과 L55 공백만 다름 | sqlmap/mappers/oracle/cpau/targetdept/, cpia/targetdept/ |
| JSP 5개 | 메시지 키, List.jsp 검색어 칸 폭(cpau col-xs-4 / cpia col-xs-3)과 빈 줄 2개(그래서 cpau List.jsp는 L63 이후 cpia보다 2줄 밀림: 페이징 L86, view.do L94)만 다름 | WebContent/WEB-INF/jsp/cpau/targetdept/, cpia/targetdept/ |
| validator | 메시지 키만 다름 | validator/cpau/targetdept/, validator/cpia/targetdept/ |
| 테이블 DDL | 컬럼 구조 동일 (TB_CPAU_TARGET_DEPT / TB_CPIA_TARGET_DEPT) | blueit/cpms/DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql:L2550-2570 / L1501-1520 |
| 메시지 값 | cpw.au.targetDept.* 와 cpw.ia.targetDept.* 값 동일(info만 "자점감사"/"정보보호" 차이) | message-common.properties:L2836-2845, L2596-2605 |
| 공통코드 | 둘 다 CPW_030 | CpauTargetDeptList.jsp:L11, CpiaTargetDeptList.jsp:L11 |
| 공유 방식(코드 외) | cpia는 팝업 자원을 진입 메뉴에만 매핑, cpau는 CPS_010406(현업)에도 매핑. 팝업 사용 메뉴 수 cpia 4개 / cpau 2개. 조인 프로그램 cpia 3개(Plan/Chkiem/Rptiem) / cpau 1개(Plan) | INSERT_CPSOL_MENU.sql:L2249-2250 |

**cpau ↔ cpca: cpca가 상위집합 (cpau = cpca − "준법담당자 자동지정")**

| 구성요소 | cpca에만 있는 것 | 출처 (cpca, 읽기만) |
|---|---|---|
| VO | userAtmcAppnAt(자동지정 여부), userAtmcAppnAtNm, rspId/rspNm, rspIdStr/rspNmStr, srchUserAtmcAppnAt, rspIdArr | blueit/cpms/src/main/java/com/tyli/cpms/cpca/targetdept/CpcaTargetDeptVO.java:L15-31 |
| Mapper 인터페이스 | saveRsp, deleteRsp | CpcaTargetDeptMapper.java:L11-13 |
| ServiceImpl | save·update에서 자동지정=Y면 직책 삭제 후 rspIdArr 입력, N이면 직책 삭제 | CpcaTargetDeptServiceImpl.java (save 루프 내부, update) |
| Mapper XML | 컬럼 USER_ATMC_APPN_AT, LISTAGG 직책 문자열 2개, 검색조건 srchUserAtmcAppnAt, MERGE에 USER_ATMC_APPN_AT, saveRsp/deleteRsp(TB_CPCA_TARGET_DEPT_RSP, TB_CPCA_TARGET_DEPT_RSHS) | sqlmap/mappers/oracle/cpca/targetdept/CpcaTargetDeptMapper.xml |
| Controller | 엑셀 컬럼 userAtmcAppnAt 1개 추가 (그 외 동일) | CpcaTargetDeptController.java (exceldown) |
| JSP | List/Regist/Modify/View에 자동지정·직책 입력/표시. PopupList는 이름 치환 후 **완전 동일** | WebContent/WEB-INF/jsp/cpca/targetdept/ |

**TO-BE 공통화 판단 근거**

| 항목 | 내용 |
|---|---|
| 공통화 가능성 | 높음. 세 프로그램은 URL 구조·SQL·화면 흐름이 같고, 차이는 (1) 테이블 접두어 (2) 메시지 키 접두어 (3) cpca의 직책 자동지정 확장뿐 |
| 권장 구조 | `TargetDeptService`(업무구분 enum: IA/AU/CA) + 업무구분별 테이블명 매핑(MyBatis `<choose>` 또는 업무별 Mapper 3개가 공통 인터페이스 구현) + cpca 전용 확장(직책) 분리. API는 `/api/{cpia|cpau|cpca}/target-depts` 또는 `/api/target-depts?biz=AU` |
| 주의 | 테이블명을 `${}`로 동적 치환하면 SQL Injection 위험 → enum 화이트리스트 또는 Mapper 분리로 처리. 권한(정보보호 담당/감사 담당/내부통제 담당, cpau는 현업 CPS_010406 선택 권한 포함)이 업무구분별로 달라 API 권한도 업무구분별로 분리 |
| 공통 결함 | 7.1·8.2의 결함(수정 시 DEL_AT에 부서상태명 저장 의심, targetDeptIdArr 미사용, 미등록 URL 등)은 세 프로그램에 같이 있을 가능성이 높음 → 한 번에 수정 (cpca는 해당 문서에서 확인 필요) |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI / DBCP | 공통 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpau/targetdept/CpauTargetDeptMapper.xml | MyBatis | CpauTargetDeptMapper | 4 | PL/SQL 익명 블록(BEGIN…END), MERGE INTO … USING DUAL, NVL, SYSDATE, TO_CHAR(SYSDATE-1), `\|\|` | 블록 SQL을 Service 단계별 호출로 분리 또는 유지(드라이버 호환 확인) | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpau/targetdept/CpauTargetDeptMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 (공유 메뉴) | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| (sql) targetDeptColumns | 공통 조각 | TB_CPAU_TARGET_DEPT A, TB_COSY_PSN_DEPT_HIST D·E(현재 이력), TB_COSY_CODE B·C | list, view | TO_CHAR | 없음 | DEL_AT 컬럼에 **C.CODE_NM(부서 상태명)** 을 담음 | XML:L5-28 |
| list | select (EgovMap) | 위 | list/search/exceldown (CPA_010404), popup/list·ajaxList (CPA_010401), popup/list·search (CPS_010406) | `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` | 없음 | `A.DEL_AT='N'` 고정, srchTargetTyCdId, srchDelAt(=D.STTUS_CD_ID 부서상태), srchTy(dept/upDept/bestDept). ORDER BY 고정 + 페이징 플러그인 정렬 | XML:L31-51 |
| view | select (VO) | 위 | view.do, modify.do | - | 없음 | DEL_AT 조건 없음 → 삭제된 대상부서도 조회됨 | XML:L54-57 |
| save | insert (PL/SQL 블록) | TB_CPAU_TARGET_DEPT(MERGE), TB_CPAU_TARGET_DEPT_HIST(UPDATE 종료일 + MERGE) | save.do(부서별 반복), update.do | MERGE USING DUAL, SYSDATE, TO_CHAR(SYSDATE-1,'YYYYMMDD'), NVL | 없음 | 있으면 수정·없으면 등록 → 삭제된 부서를 다시 등록하면 DEL_AT='N'으로 부활. 당일 재수정은 같은 이력 행 갱신 | XML:L60-115 |
| delete | delete (PL/SQL 블록) | TB_CPAU_TARGET_DEPT, TB_CPAU_TARGET_DEPT_HIST | delete.do | - | 없음 | 논리 삭제(DEL_AT='Y') 2건 | XML:L118-134 |

- GenericMapper에 선언됐지만 XML에 없는 id: `insert`, `update`, `updateSttus`, `duplchk`. 상속 URL insert.do / ajaxInsert.do / updateSttus.do / ajaxUpdateSttus.do / ajaxDuplChk.do는 호출 시 BindingException(삼킴). update.do는 ServiceImpl이 `mapper.save`로 바꿔서 동작함 (CpauTargetDeptServiceImpl.java:L34-37).
- **SQL Injection 위험 (`${}`)**: 0건 (validator XML의 `${var:maxByte}`는 commons-validator 변수이며 SQL 아님).
- 정렬 파라미터 경로(목록 헤더 orderNm → PageBounds)는 공통 확인 필요 (CpauTargetDeptList.jsp:L63-69).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP + @Transactional | tx:advice *Impl.*, GenericServiceImpl @Transactional | save(부서 N건 반복), update, delete | @Transactional | |
| 일괄 등록 | targetDeptIdArr 길이만큼 mapper.save 반복, 한 건 실패 시 전체 롤백 | save.do | 동일 + 배치 처리 검토 | CpauTargetDeptServiceImpl.java:L19-31 |
| 배열 정합성 | targetDeptIdArr[i]와 targetDeptBgndeArr[i]를 같은 인덱스로 사용 → 길이 불일치 시 ArrayIndexOutOfBounds | save.do | 행 DTO 리스트 | CpauTargetDeptServiceImpl.java:L24-25 |
| PL/SQL 블록 | MyBatis 한 문장 안에 MERGE·UPDATE 3개 | save/delete | 블록 유지 시 JDBC 드라이버 호환 확인, 또는 SQL 분리 | XML:L60-115, L118-134 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 대상부서 PK | 채번 없음 — 부서ID를 그대로 PK로 사용 (MERGE) | TB_CPAU_TARGET_DEPT | 유지 |
| 이력 PK | (TARGET_DEPT_ID, HIST_BGNDE=오늘) | TB_CPAU_TARGET_DEPT_HIST | 유지 (DDL 확인 필요) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpau/targetdept/*")` (CpauTargetDeptController.java:L32). 뷰: `tilessub/cpau/targetdept/CpauTargetDept{List|View|Regist|Modify}`, 팝업 `tilespopup/cpau/targetdept/CpauTargetDeptPopupList` (L91, L164).

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| (상속 list, addReference 오버라이드) | /cpau/targetdept/list.do | GET/POST | String (뷰) | CpauTargetDeptList | 메뉴 진입(CPA_010404), Regist/Modify 목록 버튼 | GET /api/cpau/target-depts?targetTyCdId&deptSttus&srchTy&srchWrd&page&size | 변경 | GenericController.java:L143-164, CpauTargetDeptController.java:L40-45 |
| (상속 search) | /cpau/targetdept/search.do | GET/POST | String (뷰) | 동일 | CpauTargetDeptList.jsp:L32, CpauTargetDeptView.jsp:L36 | 위와 동일 | 변경 | |
| (상속 view) | /cpau/targetdept/view.do | GET/POST | String (뷰) | CpauTargetDeptView | CpauTargetDeptList.jsp:L94 | GET /api/cpau/target-depts/{deptId} | 변경 | GenericController.java:L203-218 |
| (상속 regist) | /cpau/targetdept/regist.do | GET/POST | String (뷰) | CpauTargetDeptRegist | CpauTargetDeptList.jsp:L40, View.jsp:L37 | 제거 (React 라우팅) | 제거 | |
| (오버라이드 modify) | /cpau/targetdept/modify.do | GET/POST | String (뷰) | CpauTargetDeptModify | CpauTargetDeptView.jsp:L39 | GET 상세 재사용 | 제거 | CpauTargetDeptController.java:L78-92 |
| (오버라이드 save) | /cpau/targetdept/save.do | POST | ModelAndView (Redirect) | 검증 실패/부서 미선택 → Regist 뷰, 그 외 → redirect **list.do** | CpauTargetDeptRegist.jsp:L76 | POST /api/cpau/target-depts (본문: targetTyCdId, targetRm, depts[{deptId, deptBgnde}]) → 일괄 upsert | 변경 | CpauTargetDeptController.java:L47-76, ServiceImpl.java:L18-32 |
| (상속 update → ServiceImpl.update=mapper.save) | /cpau/targetdept/update.do | POST | ModelAndView (Redirect) | redirect view.do | CpauTargetDeptModify.jsp:L51 | PUT /api/cpau/target-depts/{deptId} | 변경 | GenericController.java:L343-367, ServiceImpl.java:L34-37 |
| (상속 delete) | /cpau/targetdept/delete.do | POST | ModelAndView (Redirect) | redirect list.do | CpauTargetDeptView.jsp:L40, Modify.jsp:L34 | DELETE /api/cpau/target-depts/{deptId} (논리 삭제) | 변경 | GenericController.java:L407-424 |
| (오버라이드 exceldown) | /cpau/targetdept/exceldown.do | POST | void (엑셀 스트림) | 7개 컬럼(부서ID·부서명·상위·차상위·대상유형·폐쇄여부·등록일), 전체 목록(페이징 없음) | CpauTargetDeptList.jsp:L41 | GET /api/cpau/target-depts/excel | 변경 | CpauTargetDeptController.java:L94-114 |
| 추가 | /cpau/targetdept/temp/exceldown.do | POST | void (엑셀) | 업로드 템플릿(부서코드·부서명 헤더 1행) | CpauTargetDeptRegist.jsp:L25 | GET /api/target-depts/upload-template (3개 업무 공통 가능) | 변경 | L116-141 |
| 추가 | /cpau/targetdept/popup/list.do | GET/POST | String (팝업 뷰) | CpauTargetDeptPopupList (부서상태 '사용' 강제, 10건) | **CPA_010401 (M), CPS_010406 (S)** | GET /api/cpau/target-depts/selectable?targetTyCdId&srchTy&srchWrd&page&size | 변경 | L143-165 |
| 추가 | /cpau/targetdept/popup/search.do | GET/POST | String (팝업 뷰) | 동일 (검색조건 유지) | PopupList.jsp:L32 (viewType S) | 위와 동일 | 변경 | L143 |
| 추가 | /cpau/targetdept/popup/ajaxList.do (/popup/ajaxSearch.do) | POST | JsonView (list, cpauTargetDeptVO.pageTotalCnt) | | PopupList.jsp:L174 (viewType M) | 위와 동일 | 변경 | L167-180 |

- 공통 include/호출: `/goPagination.do`, `/find/dept/list.do`, `/excel/upload.do` — 공통 프로그램 소관.

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do | 전체 목록 | 동작함 | 제거 |
| insert.do, ajaxInsert.do | insert | XML에 `insert` 없음 → 실패 | 제거 |
| ajaxSave.do | save | **부모 ajaxSave가 service.save 호출 → 오버라이드된 일괄 save 동작** (부서 미선택 검증은 Controller.save에만 있음) | 제거 |
| ajaxUpdate.do | update | 동작함 | 제거 |
| ajaxDelete.do | delete | 동작함 | 제거 |
| updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | | XML에 SQL 없음 | 제거 |
| ajaxList.do, ajaxListAll.do, ajaxView.do | JSON 조회 | 동작함 (popup/ajaxList와 달리 부서상태 조건 강제 없음) | 제거 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 템플릿 없음 | 제거 |

**결함 의심 (소스 확인)**

| 항목 | 내용 | 출처 |
|---|---|---|
| 수정 시 DEL_AT 컬럼 오류 의심 | modify.do가 view SQL 결과를 세션 VO에 담음 → delAt = 부서 상태명('사용'/'폐쇄', COM_001). Modify.jsp `<form:hidden path="delAt" value="N"/>`은 Spring form 태그가 바인딩 값(delAt)을 먼저 value로 쓰고 `value="N"`은 동적 속성으로 뒤에 붙음 → 브라우저는 첫 값 전송(확인 필요). update → mapper.save의 `DEL_AT = NVL(#{delAt},'N')`에 '사용'이 들어가면 DEL_AT VARCHAR2(1) 초과(ORA-12899)로 **수정 실패** 가능 | CpauTargetDeptMapper.xml:L14, L26-27, L71, L105 / CpauTargetDeptModify.jsp:L9 / CREATE_TB_CPSOL.sql:L2555 / INSERT_COMSOL_CODE.sql:L79-80 |
| View 화면 수정·삭제 버튼 조건 무의미 | `cpauTargetDeptVO.delAt != 'Y'` 비교 대상이 부서 상태명이라 항상 참 | CpauTargetDeptView.jsp:L38 |
| 팝업 기존 선택 미반영 | 호출 화면이 targetDeptIdArr를 보내지만 사용하지 않음 | 분기 표 |
| 일괄 등록 시 기존 대상부서 덮어쓰기 | 이미 등록된 부서를 다시 고르면 대상유형·비고가 경고 없이 바뀜 | XML:L60-73 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpau/targetdept/{동작}.do | /api/cpau/target-depts (또는 3개 업무 공통 /api/target-depts?biz=AU) |
| 공유 설계 | 팝업 URL 하나를 viewType(M/S)으로 분기 | 선택 API 하나(JSON) + 프론트 공통 선택 컴포넌트(단건/다건 모드), `excludeIds`/`selectedIds` 파라미터 지원 |
| 요청 파라미터 | @ModelAttribute VO, 병렬 배열(targetDeptIdArr, targetDeptBgndeArr) | JSON DTO, 부서 객체 리스트 |
| 응답 형식 | Tiles JSP, Redirect + Flash, 팝업 opener 콜백 | 공통 응답 |
| 페이징 | PageBounds(팝업 10건) | page, size |
| 기존 URL 호환 | | 진입 화면 + 2개 호출 화면(CpauPlanRegist, CpauTargetUserRegist)과 동시 전환 여부 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 로그·로그인 체크(forward 후 true 반환, 확인 필요)·메뉴ID | *.do | Security + 감사 로그 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L169-216 |
| @InitBinder DISALLOWED_FIELDS 빈 배열 | Binder | suserId 등 모든 필드 바인딩 | 이 Controller | DTO 제한 | CpauTargetDeptController.java:L182-187 |
| @SessionAttributes | Session | 메인·팝업 VO 공유 | 전체 | 제거 | L33 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice |
| try/catch 삼킴 | 팝업 조회 실패 시 빈 목록 | 예외 전파 |
| 부서 미선택 | Controller.save에서 VALIDATE + cpw.au.targetDept.msg.noDept (화면 JS도 같은 체크) | 400 + 메시지 키 유지 (CpauTargetDeptController.java:L58-61, Regist.jsp:L65-70) |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 목록 엑셀 다운로드 | ExcelUtil.excelDownload, service.list(entity) 전체(페이징 없음), 컬럼 7개 | 확인 필요 | 스트리밍(SXSSF) (CpauTargetDeptController.java:L94-114) |
| 업로드 템플릿 다운로드 | 헤더만 있는 템플릿 생성 (dept.deptCd, dept.deptNm) | - | 3개 업무 공통 API (L116-141) |
| 엑셀 업로드 | 공통 /excel/upload.do 팝업 → 결과를 화면 부서 목록에 추가(서버 저장은 save.do) | 공통 모듈 | 공통 업로드 API (Regist.jsp:L26) |
| 첨부파일 | 해당 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 결정 따름 |
| 세션 상태 | @SessionAttributes 제거 |
| 팝업 콜백 | opener.fn_setTargetDept(vo 또는 arr) — 단건은 객체, 다건은 배열로 형식이 다름 → 공통 컴포넌트에서 항상 배열 반환 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | 등록됨(CPA_010404_01~11): list, search, view, regist, modify, save, update, delete, exceldown, popup/list, popup/search. **미등록**: temp/exceldown.do, popup/ajaxList.do(viewType=M, CPA_010401이 사용), 상속 ajax* | 화면이 쓰는 모든 API 등록 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L846-856 |
| 메뉴-자원 매핑 | CPA_010404_01~11은 CPA_010404에 매핑, 그중 popup/list·popup/search(_10/_11)는 **CPS_010406에도** 매핑. CPA_010401에는 팝업 자원 매핑 없음 → CPA_010401 사용자(ROLE_ADMIN/MANAGE/CNFIT/AUDIT)가 CPA_010404 권한을 함께 가져 동작. CPS_010406은 ROLE_STOPRT(일반 직원)까지 열려 있어 **전 직원이 popup/list·search로 대상부서 목록 조회 가능** (조회만, 등록·수정 자원은 매핑 없음) | 선택 API는 CPA_010401·CPS_010406 권한에, 관리 API는 CPA_010404 권한에만 허용 | INSERT_CPSOL_MENU.sql:L2221-2231, L2249-2250, AUTH_MENU L3112-3125(CPA_ 메뉴: ROLE_ADMIN/MANAGE/CNFIT/AUDIT, CPS_ 메뉴: 여기에 ROLE_STOPRT/COACH/INFPT/MNGMT 추가) |
| 미등록 URL 처리 | popup/ajaxList.do가 운영에서 동작한다면 미등록 URL은 권한 검사 없이 허용되는 구조 (확인 필요) | 기본 거부 | context-security.xml:L106-134 |
| 세션 사용자 | suserId(CommonVO 초기값)로 RGS/UPD_USER_ID 저장. save는 행마다 새 VO를 만들어 요청값 영향 없음, update/delete는 요청 바인딩 VO 사용 → suserId 위조 가능(확인 필요) | 서버 주입 | CommonVO.java:L126, CpauTargetDeptServiceImpl.java:L23, CpauTargetDeptController.java:L182-187 |
| 데이터 권한 | 없음 (권한 있는 사용자는 전체 대상부서 관리) | 동일 (요건 확인) | |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 공통화 시 테이블명 동적 치환 금지(5.4)
- [ ] 미사용 상속 URL ajaxSave/ajaxUpdate/ajaxDelete 동작 → 차단
- [ ] 미등록 URL(temp/exceldown, popup/ajaxList) 권한
- [ ] CSRF: 메서드 미지정
- [ ] suserId 바인딩 (8.1)
- [ ] XSS: 비고(1000byte) 출력

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | 패키지 내 @Scheduled/Quartz/JobLauncher 0건 | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpau/targetdept/ |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | HttpURLConnection/RestTemplate/메일/알림 0건. 결재: GenericServiceImpl.delete가 sanctnService.comSanctn을 호출하지만 sanctnVriablNm 파라미터가 없어 동작 없음 | - | 결재 호출 제거 | GenericServiceImpl.java:L144 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg | SLF4J |
| 접속·감사 로그 | CustomInterceptor SysLog | 이관 |
| 변경 이력 | TB_CPAU_TARGET_DEPT_HIST (일 단위 이력) | 유지 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 공통 문서 | 팝업을 쓰는 CpauPlan/CpauTargetUser와 같은 릴리스. 공통화 시 CpiaTargetDept·CpcaTargetDept와 함께 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 목록·선택 API 응답 시간 | AS-IS 이하 | 비교 테스트 |
| NF-002 | 성능 | 엑셀 다운로드(전체 목록) 메모리 | OOM 없음 | 대량 데이터 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 일괄 등록(upsert·부활), 수정, 논리 삭제, 이력 행 생성·종료 | 주요 분기 100% |
| API 비교 테스트 | 목록·상세·선택 목록 AS-IS 비교 | 데이터 일치 |
| 공유 회귀 테스트 | CPA_010401(다건)·CPS_010406(단건, 현업 권한) 화면의 대상부서 선택, CPA_010403 검토 화면의 계획 대상부서 표시 | 시나리오 통과 |
| 공통화 회귀 | 공통 모듈 적용 시 cpia/cpau/cpca 3개 업무 각각 동일 시나리오 | 통과 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 7.1(A)의 13개 URL 기능만 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl 상속과 delete 시 첨부·결재 호출을 제거한다 | 5.1, 5.2 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap·egov @Mapper·EgovMessageSource를 DTO·MyBatis @Mapper·MessageSource로 대체하고 메시지 키(cpw.au.targetDept.*)를 유지한다 | 5.1, 4.3 | TC-EGV-003 | |
| REQ-EGV-004 | 대상부서 관리를 cpia·cpau·cpca 공통 모듈(업무구분 enum, cpca 직책 자동지정은 확장)로 설계하고 테이블명은 화이트리스트로 매핑한다 | 5.3, 5.4 | TC-EGV-004 | |
| REQ-DAT-001 | SQL 4개(list, view, save, delete)를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 대상부서 저장은 대상부서·이력 테이블을 한 트랜잭션으로 갱신하고, 당일 재수정은 같은 이력 행을 갱신, 이전 이력은 전일자로 종료한다 | 6.2 save | TC-DAT-002 | |
| REQ-DAT-003 | 삭제는 대상부서·현재 이력의 DEL_AT='Y' 논리 삭제로 처리하고, 재등록 시 DEL_AT='N'으로 복구한다 | 6.2 save/delete | TC-DAT-003 | |
| REQ-DAT-004 | 수정 시 DEL_AT에 부서 상태명이 들어가지 않도록 삭제여부와 부서상태를 분리된 필드로 다룬다 (결함 수정) | 7.1 결함 의심 | TC-DAT-004 | |
| REQ-DAT-005 | 대상부서를 조인하는 CpauPlan 계획 부서 목록 SQL(DEL_AT 조건 없음)의 의도를 확인하고, 삭제된 대상부서 표시 규칙을 정한다 (공유 데이터) | 공유 현황 데이터 표 | TC-DAT-005 | |
| REQ-WEB-001 | 대상부서 목록 API는 대상유형·부서상태·검색유형(dept/upDept/bestDept)·검색어와 페이징을 지원한다 | 7.1 list | TC-WEB-001 | |
| REQ-WEB-002 | 대상부서 일괄 등록 API는 부서 객체 리스트를 받아 upsert하고, 부서 미선택 시 400과 cpw.au.targetDept.msg.noDept를 반환한다 | 7.1 save, 7.4 | TC-WEB-002 | |
| REQ-WEB-003 | 대상부서 상세·수정·삭제 API를 제공한다 | 7.1 | TC-WEB-003 | |
| REQ-WEB-004 | **대상부서 선택 API는 CPA_010401(다건)·CPS_010406(단건)이 공통으로 쓰도록 하나로 설계**하고, 부서상태 '사용'·미삭제만 반환하며 이미 선택한 부서 ID 목록을 받아 표시할 수 있게 한다 | 공유 현황, 분기 표, 7.2 | TC-WEB-004 | |
| REQ-WEB-005 | 목록 엑셀과 업로드 템플릿 다운로드 API를 제공한다 (템플릿은 3개 업무 공통) | 7.5 | TC-WEB-005 | |
| REQ-WEB-006 | 상속 미사용 URL(ajaxSave, ajaxUpdate, ajaxDelete, insert, listAll, ajax*, exceldownJxls/Jsp)은 만들지 않는다 | 7.1 (B) | TC-WEB-006 | |
| REQ-WEB-007 | commons-validator 규칙(targetTyCdId 필수, targetRm 1000byte)을 Bean Validation으로 옮긴다 | 3.1 | TC-WEB-007 | |
| REQ-SEC-001 | **선택 API 권한은 팝업을 쓰는 CPA_010401·CPS_010406 권한에 허용하고(CPS_010406은 현업 ROLE_STOPRT 포함), 등록·수정·삭제·엑셀 API는 CPA_010404 권한으로 제한한다 (메뉴별 권한 분리)** | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 등록·수정자 ID는 인증 정보에서만 설정한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 화면이 쓰는 모든 API를 권한 자원으로 등록하고(temp/exceldown, 선택 API 포함) 미등록은 거부한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 정렬 파라미터는 허용 컬럼 화이트리스트로만 받는다 | 6.2 | TC-SEC-004 | |
| REQ-LOG-001 | 시스템 접속 로그를 TO-BE API에도 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 팝업 계약**: popup/list.do는 viewType M(CPA_010401)·S(CPS_010406)를 한 JSP에서 분기하고 opener.fn_setTargetDept에 단건은 `{deptId, deptNm, deptBgnde}`, 다건은 `[{deptId, deptNm, targetTyCdNm}]`를 넘김. 한 메뉴용으로 필드·형식을 바꾸면 다른 메뉴의 fn_setTargetDept가 깨짐 | 상 | 중 | 공통 선택 컴포넌트·API 계약 고정, 2개 메뉴 회귀 (REQ-WEB-004) | |
| RSK-002 | **공유로 인한 변경 영향 — 데이터**: CpauPlan(계획 부서 목록·수행부서 생성)이 TB_CPAU_TARGET_DEPT를 직접 조인하고 그 결과가 CPA_010403 검토 화면에도 표시됨. 삭제 방식(논리→물리)이나 DEL_AT 의미를 바꾸면 계획 수행부서 생성 결과와 검토 화면 표시가 달라짐(물리 삭제 시 INNER JOIN이라 계획 부서 목록에서 사라짐) | 상 | 중 | 테이블 의미 유지, 조인 SQL 점검 (REQ-DAT-005) | |
| RSK-003 | **공유로 인한 변경 영향 — 권한**: 팝업 자원은 CPA_010404·CPS_010406에 매핑되고 CPA_010401에는 없음. TO-BE에서 메뉴별 권한을 엄격히 적용하면 CPA_010401에서 팝업이 열리지 않고, 반대로 관리 API 권한을 CPS_010406 수준으로 맞추면 현업 전 직원에게 대상부서 관리가 열림 | 중 | 중 | REQ-SEC-001 | |
| RSK-004 | **공통화 리스크**: cpia/cpau/cpca를 합칠 때 한 업무 요구(예: cpca 직책 자동지정)가 다른 업무에 섞이거나, 테이블명 동적 치환으로 SQL Injection 발생 | 중 | 중 | 확장 분리, enum 매핑 (REQ-EGV-004) | |
| RSK-005 | 수정 시 DEL_AT 오류(결함 의심)로 운영에서 수정 기능이 실패하고 있을 가능성 | 중 | 중 | 운영 확인 후 수정 (REQ-DAT-004) | |
| RSK-006 | 상속 ajaxSave/ajaxUpdate/ajaxDelete로 화면 검증 우회 변경 | 중 | 하 | 차단 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | cpia/cpau/cpca 대상부서 공통 모듈화 여부 | 5.4 | 아키텍트·업무 담당 | | 미결 | |
| 3 | CPA_010403(자점감사 검토관리)이 이 프로그램을 쓰는 근거 (URL 호출 없음, 계획 상세 include의 메시지·데이터만 의존) — 매핑서 재확인 | 공유 현황 | 분석 담당 | | 미결 | |
| 4 | 운영에서 update.do(수정) 정상 동작 여부 (DEL_AT 결함 의심) | 7.1 | 운영팀 | | 미결 | |
| 5 | 미등록 URL(popup/ajaxList, temp/exceldown) 접근 허용 방식 | 8.1 | 개발팀 | | 미결 | |
| 6 | 팝업에 기존 선택 부서 표시(targetDeptIdArr) 요건 | 분기 표 | 업무 담당 | | 미결 | |
| 7 | 현업 전 직원(ROLE_STOPRT)에게 대상부서 목록 조회(CPS_010406 팝업)를 허용하는 것이 의도인지 | 8.1 | 업무·보안 담당 | | 미결 | |
| 8 | 계획 부서 목록 SQL(CpauPlanMapper.xml:L169)에 DEL_AT 조건이 없는 것이 의도인지 | 공유 현황 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpauTargetDeptController extends GenericController | TargetDeptController (업무구분 AU) 또는 CpauTargetDeptRestController |
| CpauTargetDeptServiceImpl | TargetDeptService (공통) |
| CpauTargetDeptMapper + XML (PL/SQL 블록) | 업무별 Mapper(공통 인터페이스) |
| CpauTargetDeptVO (병렬 배열) | 등록 요청 DTO(부서 리스트), 응답 DTO(deptSttusNm과 delAt 분리) |
| popup/list.do (viewType M/S) | 선택 API + React 공통 선택 컴포넌트 |
| ExcelUtil | 공통 엑셀 서비스 |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMap, EgovMessageSource, EgovUserDetailsHelper(간접)
- [x] import javax.servlet
- [x] `${` 검색: Mapper XML 0건
- [x] Oracle 종속: PL/SQL 블록, MERGE USING DUAL, NVL, SYSDATE
- [x] 복제 비교: cpia(완전 복제), cpca(상위집합)
- [x] 배치·연계 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 공통화 여부 결정 (cpia/cpau/cpca)
2. DTO·Mapper 이관, DEL_AT/부서상태 분리
3. REST API (목록·상세·일괄 등록·수정·삭제·엑셀·선택)
4. 2개 호출 화면(CpauPlanRegist, CpauTargetUserRegist) 선택 컴포넌트 연동 테스트 + CPA_010403 표시 확인
5. AS-IS 비교 테스트
