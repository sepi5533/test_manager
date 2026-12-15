# CpcaChkiem 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 매핑서 3장 No.10)

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_010205 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 점검항목 | 관리부서(CPW) | 진입 (메인 RSC `CPW_010205_01` MAIN_AT=Y) + 팝업(구분관리·정렬) | list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do, exceldown.do, mngRegist.do, ajaxSaveList.do, sortRegist.do, ajaxSortSaveList.do, ajaxSelectLevelList.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/chkiem/CpcaChkiemList.jsp:L41, L51-52, L113, L119, L126 / CpcaChkiemView.jsp:L103-106 / CpcaChkiemRegist.jsp:L164, L166, L214, L358 / CpcaChkiemMngRegist.jsp:L130, L168, L276, L278 / CpcaChkiemSortRegist.jsp:L102, L138, L189, L191 |
| CPW_010202 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 계획관리 | 관리부서(CPW) | 호출 (Ajax, 계획 등록 시 대상 점검항목 미리보기) | ajaxListAll.do | blueit/cpms/WebContent/WEB-INF/jsp/cpca/plan/CpcaPlanRegist.jsp:L325-341 |
| CPW_010203 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 검토관리 | 관리부서(CPW) | 간접 (데이터 의존만, URL 직접 호출 없음) | 없음 | blueit/cpms/WebContent/WEB-INF/jsp/cpca/exc/CpcaExcMngView.jsp (JSP·JS 전수 검색 결과 /cpca/chkiem/ 호출 0건) |
| CPW_010204 | 내부통제 점검 > 내부통제 자율점검 > 자율점검 결과보고 | 관리부서(CPW) | 간접 (데이터 의존만, URL 직접 호출 없음) | 없음 | blueit/cpms/WebContent/WEB-INF/jsp/cpca/report/CpcaReportRegist.jsp, CpcaReportView.jsp (호출 0건) |

- 메뉴명 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L22, L32-37.
- CPW_010203·CPW_010204의 "간접" 판단 근거: 계획 등록·수정 시 CpcaPlanMapper.copyAllItem이 TB_CPCA_CHKIEM(+_TYPE, _TARGET, _DEPT)을 계획 테이블(TB_CPCA_PLAN_CHKIEM*)로 복사하고(USE_AT='Y', CONNECT BY로 상위 항목 포함), 검토관리·결과보고·자율점검 수행 화면은 그 스냅샷만 조회함. 출처: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/plan/CpcaPlanMapper.xml:L207-300, L447-490, blueit/cpms/src/main/java/com/tyli/cpms/cpca/plan/CpcaPlanServiceImpl.java:L96. 매핑서 기재 근거는 확인 필요.
- **JSP에서 Mapper SQL을 직접 실행하는 사용처**: CpcaChkiemRegist.jsp의 공통코드 태그가 `queryKey="com.tyli.cpms.cpca.chkiem.CpcaChkiemMapper.selectLevelList"`로 이 Mapper의 SQL을 CommonMapper를 통해 직접 실행(대분류·중분류 셀렉트). Controller를 거치지 않는 숨은 의존. 출처: CpcaChkiemRegist.jsp:L38, L42, blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/customtag/CommTag.java:L95
- 다른 Java 패키지에서 CpcaChkiemService/Mapper 직접 참조: 없음 (검색 결과 0건). cpca/exc의 CpcaExcChkiem*는 이름만 비슷한 별개 프로그램(계획 스냅샷 TB_CPCA_EXC_CHKIEM 대상).

### 메뉴별 프로그램 조합 (CpcaTargetDept · CpcaChkiem · CpcaRptiem 교차 참조)

| 메뉴ID | CpcaTargetDeptController | CpcaChkiemController | CpcaRptiemController | 그 외 함께 쓰는 프로그램 | 근거 |
|---|---|---|---|---|---|
| CPW_010202 계획관리 | popup/list.do(M) + popup/ajaxList.do | ajaxListAll.do (srchUseAt=Y, srchJobTypeCdId, srchTargetTyCdIdArr, srchDeptIdArr) | ajaxListAll.do (같은 파라미터) | CpcaPlanController(진입) | CpcaPlanRegist.jsp:L325-332, L341, L371, L410 |
| CPW_010203 검토관리 | 간접(데이터) | 간접(데이터) | 간접(데이터) | CpcaExcMngController(진입), CpcaPlanController | CpcaExcMngView.jsp:L214, L230, L242 |
| CPW_010204 결과보고 | 간접(데이터) | 간접(데이터) | 간접(데이터) | CpcaReportController(진입), CpcaPlanController, CpcaRetiemController | CpcaReportRegist.jsp:L131, L156, CpcaReportView.jsp:L90 |
| CPW_010205 점검항목 | popup/list.do(M) + popup/ajaxList.do (대상부서 선택) | 진입 (14개 URL) | - | 공통코드 태그(selectLevelList 직접 실행) | CpcaChkiemRegist.jsp:L38, L42, L276 |
| CPW_010206 보고항목 | popup/list.do(M) | - | 진입 (Chkiem과 같은 구조) | - | CpcaRptiemRegist.jsp:L279 |
| CPW_010208 대상부서 관리 | 진입 | - (단, 이 프로그램 SQL이 TB_CPCA_TARGET_DEPT를 조인) | - | - | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/chkiem/CpcaChkiemMapper.xml:L121-123, L502 |
| CPS_010202 준법담당자 등록 | popup/list.do(S) | - | - | CpcaTargetUserController | CpcaTargetUserRegist.jsp:L159 |

### 같은 URL의 메뉴별 동작 분기

| URL | 분기 파라미터 | 호출 메뉴 | 동작 차이 | 출처 |
|---|---|---|---|---|
| /cpca/chkiem/list.do, search.do | srchJobTypeCdId, srchTargetTyCdId(단일), srchUseAt, srchTy(cn/bup/up/dept), srchWrd | CPW_010205 | 단일 대상유형 조건, 페이징 | CpcaChkiemList.jsp:L9-37, Mapper XML:L101-109, L192-199 |
| /cpca/chkiem/ajaxListAll.do | **srchTargetTyCdIdArr / srchDeptIdArr 배열**, srchUseAt=Y, srchTy=""·srchWrd="" | CPW_010202 | list SQL의 배열 분기(L110-191)는 계획 화면만 사용: 대상유형 직접 지정 OR 대상부서의 대상유형 OR 부서 직접 지정 OR 부서의 대상유형으로 지정된 항목. 페이징 없음(listAll). 화면이 "이전 정보 남겨지는 것 방지"로 배열이 비면 null, srchTy·srchWrd를 빈 값으로 보냄 → 세션 VO 잔존 조건 의식 | CpcaPlanRegist.jsp:L316-332, Mapper XML:L110-191, blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericController.java:L494-505 |
| /cpca/chkiem/ajaxSelectLevelList.do | srchUseAt | CPW_010205 (등록 화면 Y / 구분관리 팝업 "") | 등록 화면은 사용 항목만, 구분관리는 미사용 포함 전체 | CpcaChkiemRegist.jsp:L213, CpcaChkiemMngRegist.jsp:L167 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] |
| 출처 | `blueit/cpms/...상대경로:L라인`. 같은 파일이 반복되면 파일명만 표기 |
| 경로 약어 | Controller = blueit/cpms/src/main/java/com/tyli/cpms/cpca/chkiem/CpcaChkiemController.java, ServiceImpl = .../cpca/chkiem/CpcaChkiemServiceImpl.java, Mapper XML = blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpca/chkiem/CpcaChkiemMapper.xml, JSP = blueit/cpms/WebContent/WEB-INF/jsp/cpca/chkiem/*.jsp, MENU SQL = blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 | 상 · 중 · 하 (템플릿 정의) |
| 난이도 | 상 · 중 · 하 (템플릿 정의) |
| 추측 표기 | 소스로 확인되지 않는 내용은 "확인 필요" |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CpcaChkiemController (사용 메뉴 4개) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 5개(List, View, Regist, MngRegist 팝업, SortRegist 팝업)는 React로 전환. 계획 등록 화면(CPW_010202)이 목록 API를 Ajax로 사용 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpcaChkiemController(184줄), CpcaChkiemService(29줄), CpcaChkiemServiceImpl(131줄), CpcaChkiemMapper(37줄), CpcaChkiemVO(426줄), CpcaChkiemMapper.xml(530줄, SQL 17개 + selectKey 1), validator/cpca/chkiem/CpcaChkiem.xml(34줄) |
| 제외 범위 | 공통 베이스, 대상부서 선택 팝업(CpcaTargetDept 문서), 공통코드 태그, 페이지네이션, 계획 스냅샷 SQL(CpcaPlanMapper — CpcaPlan 문서) |
| 전환 원칙 | 3단계 계층(대분류-중분류-점검항목) 구조, 유형(준수여부)·대상유형·대상부서 하위 데이터 처리 로직 유지 |
| 전제 조건 | DB 스키마(TB_CPCA_CHKIEM, _TYPE, _TARGET, _DEPT) 변경 없음. 초기 데이터 스크립트: blueit/cpms/DATABASE/CHKLIST/자율점검 점검항목_보고항목.sql |
| 제약 사항 | 계획관리(CPW_010202)의 대상 항목 미리보기와 계획 복사(copyAllItem)가 같은 선정 규칙을 써야 함 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 점검항목(CHKIEM) | 자율점검 질문. CHKIEM_LEVEL 1(대분류)·2(중분류)·3(점검항목) 3단계, UPPER_CHKIEM_ID로 계층 |
| 업무구분(JOB_TYPE_CD_ID) | 코드그룹 CPW_201 |
| 유형(TYPE) | 점검항목 응답 보기(예/아니오/해당없음)와 준수여부 코드(OBSRT_CD_ID, 그룹 CPW_046) |
| 대상유형 / 대상부서 | 점검항목을 적용할 대상유형(CPW_030) 또는 개별 부서(TB_CPCA_TARGET_DEPT에 등록된 부서) |
| editTy | 구분관리 일괄 저장 행 상태 I/U/D |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x | 변경 | |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | Controller.java:L7-8, ServiceImpl.java:L6 |
| 퍼시스턴스 | MyBatis + paginator | MyBatis 3.5+ | 변경 | XMLAGG/XMLELEMENT 문자열 집계 사용 |
| 뷰 | JSP + Tiles3 | 제거 | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 / 세션 | WAR 1개, 세션 60분 (공통 기준선) |
| 이 프로그램의 세션 사용 | `@SessionAttributes(types=CpcaChkiemVO.class)` (Controller.java:L29). 점검항목 화면(CPW_010205)의 검색 조건이 계획 화면(CPW_010202)의 ajaxListAll 호출에 남을 수 있음 — 계획 화면 JS가 srchTy/srchWrd를 비우는 코드로 이를 회피(CpcaPlanRegist.jsp:L316-332). srchTargetTyCdId(단일)는 비우지 않음 → 잔존 시 결과 축소 가능 (확인 필요) |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpca.chkiem | 자율점검 점검항목 기준정보 | 5 | |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스, @CommandArray 리졸버 | - | blueit/cpms/WebContent/WEB-INF/config/dispatcher-servlet.xml:L32 |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 807줄 | Controller 184, Service 29, ServiceImpl 131, Mapper 37, VO 426 |
| Controller 수 / URL 수 | 1 / 직접 선언 5개(mngRegist, ajaxSaveList, ajaxSelectLevelList, sortRegist, ajaxSortSaveList) + 오버라이드 1(exceldown) + 상속 28개 | 화면 실사용 15개 (7.1) |
| SQL Mapper XML / SQL 문 수 | 1 / 17 (select 7, insert 4, update 2, delete 4) + selectKey 1 | |
| JSP 수 | 5 | List, View, Regist, MngRegist, SortRegist |
| 배치 Job 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | Controller.java:L24-25 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap(하위 데이터 파라미터·결과) | MyBatis @Mapper, DTO | Boot 관리 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cpca/chkiem/CpcaChkiemMapper.java:L8-11, ServiceImpl.java:L13 |
| 3 | mybatis-paginator | 미확인 | 목록 페이징 | PageHelper/직접 | 최신 | 대체 | GenericController.java:L154 |
| 4 | Apache POI (XSSF) | 미확인 | 엑셀 | POI 최신 | 최신 | 변경 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/ExcelUtil.java:L164 |
| 5 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpca/chkiem/CpcaChkiem.xml |
| 6 | 사내 AnnotationCommandArrayArgumentResolver (@CommandArray) | - | 병렬 배열 파라미터 → ArrayList<VO> 바인딩 | JSON @RequestBody List<DTO> | - | 대체 | Controller.java:L19, L98, L159, dispatcher-servlet.xml:L32 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator | 미확인 | 유지보수 중단 | PageHelper | blueit/cpms/src/main/resources/sqlmap/config/sql-mapper-config.xml:L16-17 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 직접 import하는 비공개 jar 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석 (이 프로그램 관련 항목만)

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter | CharacterEncodingFilter | UTF-8 | server.servlet.encoding | blueit/cpms/WebContent/WEB-INF/web.xml:L31 |
| Filter | HTMLTagFilter | HTMLTagFilter | XSS 치환 — 점검항목 내용(chkiemCn) 입력. 화면은 `cf:crlfToBr` + escapeXml=false로 출력 | 출력 이스케이프 정책 결정 | web.xml:L51 |
| Servlet / Security | DispatcherServlet, springSecurityFilterChain | | *.do, /* | /api/**, SecurityFilterChain | web.xml:L81, L101 |

### 4.2 Spring 설정 XML 분석 (이 프로그램 관련 항목만)

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-mapper.xml | MapperConfigurer | Mapper 스캔 | @MapperScan | 변경 | blueit/cpms/src/main/resources/spring/context-mapper.xml |
| context-transaction.xml | tx:advice *Impl.* | 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml |
| dispatcher-servlet.xml | AnnotationCommandArrayArgumentResolver, jsonView, Tiles | 배열 바인딩·JSON·뷰 | @RequestBody, @RestController | 대체 | dispatcher-servlet.xml:L32, L96, L118 |
| context-security.xml | sqlRolesAndUrl | URL 권한 | AuthorizationManager | 변경 | blueit/cpms/src/main/resources/spring/context-security.xml:L104-133 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| message-common.properties | cpw.ca.chkiem.info | "점검항목" | 엑셀 파일명 | messages.properties | blueit/cpms/src/main/resources/message/message-common.properties:L1466 |
| message-common.properties | cpw.ca.chkiem.upperMng | "구분관리" | 팝업 제목 | messages.properties | message-common.properties:L1482 |
| message-common.properties | cpw.ca.chkiem.msg.before.lower | "하위 정보를 먼저 삭제해 주세요." | 화면 검증만 (서버 검증 없음) | messages.properties | message-common.properties:L1480 |
| message-common.properties | cpw.ca.chkiem.msg.noTarget, cpw.ca.chkiem.* 라벨 | - | **계획관리 화면(CpcaPlanRegist/View)도 같은 키 사용** | 키 유지 | message-common.properties:L1492, CpcaPlanRegist.jsp:L140-144, L472 |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | profile | Spring Profile |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<CpcaChkiemVO, CpcaChkiemService> | 상속 | Controller.java:L30 | 상속 URL + addViewReference(dlist, ilist)·exceldown 오버라이드 | 상속 제거, REST 명시 구현 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | ServiceImpl.java:L16 | insert/update/delete 오버라이드 후 super 호출(첨부파일·결재 공통 처리 포함) | 상속 제거, 공통 파일·결재 호출 제거 | 중 |
| GenericMapper + egov @Mapper | 상속 | CpcaChkiemMapper.java:L11-12 | | MyBatis @Mapper | 하 |
| EgovMap | 파라미터·결과 | ServiceImpl.java:L97-120, Mapper XML resultType | 하위 데이터 insert 파라미터, 목록 결과 | DTO | 하 |
| EgovMessageSource | 주입(부모) | Controller.java:L48-61, L84, L100-105, L145 | 메시지·엑셀 라벨 | MessageSource | 하 |
| BaseException / EgovBizException | catch | Controller.java:L79-82, L106-109, L128-131, L167-170 | 예외 삼킴. ajaxSaveList·ajaxSortSaveList는 EgovBizException일 때 메시지를 갱신하지 않음(L106-107, L167-168) | 업무 예외 + @RestControllerAdvice | 하 |
| PageBounds | 사용 | 상속 list | 페이징 | DTO | 하 |
| EgovUserDetailsHelper(간접) | CommonVO.suserId | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126 | RGS/UPD_USER_ID | SecurityContextHolder | 중 |
| ComDefaultBeanValidator | 부모 | GenericController.java:L313, L348 | insert/update 검증 | Bean Validation | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 공통코드 태그 | CommTag (queryKey) | Y | 업무구분(CPW_201), 대상유형(CPW_030), 준수여부(CPW_046), **대분류·중분류는 이 Mapper SQL 직접 실행** | 공통코드 API + 분류 조회 API | CpcaChkiemRegist.jsp:L32-56, CommTag.java:L95 |
| 결재·첨부파일 | SanctnService, FileService | Y | GenericServiceImpl.insert/update/delete가 형식상 호출 (sanctnVriablNm·fileVriablNm 파라미터 있을 때만 동작, 화면은 보내지 않음) | 호출 제거 | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L110-146 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 미결 (시스템 공통) | |
| 항목 선정 규칙 위치 | Chkiem 목록 SQL(미리보기) / Plan copyAllItem(실제 복사) 이원화 유지 / 공통 쿼리로 통합 | 미결 — 통합 권장 (RSK-002) | 6.2 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI / DBCP | 공통 | Hikari | |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpca/chkiem/CpcaChkiemMapper.xml | MyBatis | CpcaChkiemMapper | 17 (+selectKey 1) | XMLAGG(XMLELEMENT()).EXTRACT('//text()'), ROWNUM, NVL, SYSDATE, TO_CHAR, TO_NUMBER/SUBSTR, `\|\|` | XMLAGG는 LISTAGG(또는 유지)로 정리 검토, list/excelList 중복 조건 통합 | 중 | Mapper XML 전체 |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | `${}` 사용 | 비고 | 출처 |
|---|---|---|---|---|---|---|---|
| selectLevelList | select | TB_CPCA_CHKIEM | ajaxSelectLevelList.do, mngRegist.do, **Regist.jsp 공통코드 태그 직접 실행** | 상관 서브쿼리 COUNT(LOWER_CNT) | 없음 | 레벨·업무구분 필수, 사용여부·상위 선택 | Mapper XML:L6-25 |
| selectJobTypeCodeView | select String | TB_COSY_CODE | mngRegist.do, sortRegist.do (인자 "CPW_201") | ROWNUM=1 + ORDER BY, NVL | 없음 | **ROWNUM=1이 ORDER BY보다 먼저 적용 → SORT_SN 첫 코드가 아닌 임의 1건 반환 가능 (결함 의심)** | Mapper XML:L28-36 |
| list | select (EgovMap) | TB_CPCA_CHKIEM A/AP/AQ(3단 INNER JOIN), TB_COSY_CODE, 서브쿼리 _TARGET, _DEPT, TB_COSY_PSN_DEPT, **TB_CPCA_TARGET_DEPT, TB_COSY_PSN_DEPT_HIST** | list.do/search.do(페이징), ajaxListAll.do(CPW_010202) | XMLAGG, ROWNUM 서브쿼리, `'%'\|\|UPPER()\|\|'%'` | 없음 | LEVEL=3만. 배열 분기(L110-191)는 대상부서 DEL_AT='N' 조건 포함. 행마다 서브쿼리 6개 | Mapper XML:L39-201 |
| excelList | select (EgovMap) | list + TB_CPCA_CHKIEM_TYPE(LEFT JOIN, 유형별 행 확장) | exceldown.do | 동일 | 없음 | list와 WHERE 조건 전체 복붙(약 90줄) — 한쪽만 수정 시 불일치 | Mapper XML:L204-379 |
| view | select (VO) | TB_CPCA_CHKIEM, 상위 2단, 코드, _TARGET 집계 | view.do, modify.do | XMLAGG, TO_CHAR | 없음 | | Mapper XML:L381-417 |
| insert (selectKey) | selectKey BEFORE | TB_CPCA_CHKIEM | insert.do, ajaxSaveList.do(I) | `'CGI_'\|\|(NVL(MAX(TO_NUMBER(SUBSTR(CHKIEM_ID,5))),0)+1)` | 없음 | MAX+1 채번 (6.4) | Mapper XML:L419-428 |
| update | update | TB_CPCA_CHKIEM | update.do, ajaxSaveList.do(U) | SYSDATE | 없음 | | Mapper XML:L430-441 |
| delete | delete | TB_CPCA_CHKIEM | delete.do, ajaxSaveList.do(D) | - | 없음 | 물리 삭제. ajaxSaveList(D) 경로는 하위 _TYPE/_TARGET/_DEPT·하위 항목을 지우지 않음 | Mapper XML:L443-446 |
| listType / insertType / deleteType | select / insert / delete | TB_CPCA_CHKIEM_TYPE | view·modify(addViewReference), insert/update/delete 서비스 | - | 없음 | | Mapper XML:L449-473 |
| insertTarget / deleteTarget | insert / delete | TB_CPCA_CHKIEM_TARGET | 서비스 | - | 없음 | | Mapper XML:L476-487 |
| listDept / insertDept / deleteDept | select / insert / delete | TB_CPCA_CHKIEM_DEPT, TB_COSY_PSN_DEPT, **TB_CPCA_TARGET_DEPT(INNER)** | view·modify, 서비스 | - | 없음 | 대상부서 관리에서 빠진 부서는 상세에서 사라짐(INNER JOIN), DEL_AT 조건 없음 | Mapper XML:L490-521 |
| sortUpdate | update | TB_CPCA_CHKIEM | ajaxSortSaveList.do | - | 없음 | UPD_DT/UPD_USER_ID 갱신 안 함 | Mapper XML:L524-528 |

- GenericMapper에 선언됐지만 XML에 없는 id: `save`, `duplchk`, `updateSttus`. 상속 URL save.do / ajaxSave.do / ajaxDuplChk.do / updateSttus.do / ajaxUpdateSttus.do는 호출 시 실패.
- **SQL Injection 위험 (`${}`)**: Mapper XML `${}` 0건 (전수 검색). validator의 `${var:maxByte}`는 SQL 무관.
- **잠재 위험 (확인 필요)**: 정렬 파라미터 → paginator ORDER BY 경로 (GenericController.java:L792-806). 목록 화면 헤더 정렬 사용 여부는 rowspan 화면이라 미사용으로 보임 — 확인 필요.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception | insert(본문+유형+대상유형+대상부서), update(하위 전체 삭제→재등록→본문 수정), delete(하위 삭제→본문 삭제), saveList(I/U/D 혼합 N건), saveSortList(N건) 각각 1 트랜잭션 | @Transactional | ServiceImpl.java:L42-129 |
| 어노테이션 | GenericServiceImpl @Transactional (중복) | | 통일 | GenericServiceImpl.java:L26 |
| 순서 의존 | update는 하위 데이터를 먼저 지우고 다시 넣은 뒤 super.update(본문 + 공통 파일·결재) 호출 | | 순서 유지 | ServiceImpl.java:L81-85 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 점검항목 ID (CHKIEM_ID) | selectKey `'CGI_'\|\|MAX(숫자부)+1` (구분관리 일괄 등록도 행마다 같은 방식) | TB_CPCA_CHKIEM | 시퀀스 또는 채번 테이블+락, 'CGI_n' 형식 유지. 일괄 등록 시 동시성 확인 (Mapper XML:L420-422) |
| 유형 순번 (TYPE_SN) | 화면 순서 i+1 | TB_CPCA_CHKIEM_TYPE | 유지 (ServiceImpl.java:L99) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

클래스 매핑 `@RequestMapping("/cpca/chkiem/*")` (Controller.java:L28). 뷰: `tilessub/cpca/chkiem/CpcaChkiem{List|View|Regist}`, 팝업 `tilespopup/cpca/chkiem/CpcaChkiem{MngRegist|SortRegist}`.

**(A) 화면에서 실제 호출하는 URL**

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| 상속 list | /cpca/chkiem/list.do | GET/POST | String(뷰) | CpcaChkiemList | 메뉴 진입, Regist 목록 버튼, 팝업 저장 후 opener 갱신 (CPW_010205) | GET /api/cpca/check-items?jobTypeCdId&targetTyCdId&useAt&srchTy&srchWrd&page&size | 변경 | GenericController.java:L143-164 |
| 상속 search | /cpca/chkiem/search.do | GET/POST | String(뷰) | 동일 | List.jsp:L41, View.jsp:L103 | 위와 동일 | 변경 | GenericController.java:L143 |
| 상속 ajaxListAll | /cpca/chkiem/ajaxListAll.do | POST | jsonView | {list} 페이징 없음 | **CPW_010202** CpcaPlanRegist.jsp:L341 | **메뉴 공통** GET /api/cpca/check-items/applicable?jobTypeCdId&targetTyCdIds[]&deptIds[] (useAt=Y 고정) | 변경 | GenericController.java:L494-505 |
| **오버라이드** view (addViewReference) | /cpca/chkiem/view.do | GET/POST | String(뷰) | CpcaChkiemView (+dlist, ilist) | List.jsp:L126, insert/update 후 리다이렉트 | GET /api/cpca/check-items/{id} (types[], depts[] 포함) | 변경 | GenericController.java:L203-218, Controller.java:L36-41 |
| 상속 regist | /cpca/chkiem/regist.do | GET/POST | String(뷰) | CpcaChkiemRegist | List.jsp:L51, View.jsp:L104 | 제거 | 제거 | GenericController.java:L228 |
| 상속 modify | /cpca/chkiem/modify.do | GET/POST | String(뷰) | CpcaChkiemRegist (+dlist, ilist) | View.jsp:L105 | 상세 API 재사용 | 제거 | GenericController.java:L246-261 |
| 상속 insert | /cpca/chkiem/insert.do | POST | ModelAndView(Redirect) | 검증 → service.insert(오버라이드) → redirect view.do | Regist.jsp:L358 | POST /api/cpca/check-items | 변경 | GenericController.java:L308-332, ServiceImpl.java:L74-78 |
| 상속 update | /cpca/chkiem/update.do | POST | ModelAndView(Redirect) | 검증 → service.update(오버라이드) → redirect view.do | Regist.jsp:L358 | PUT /api/cpca/check-items/{id} | 변경 | GenericController.java:L343-367, ServiceImpl.java:L81-85 |
| 상속 delete | /cpca/chkiem/delete.do | POST | ModelAndView(Redirect) | service.delete(오버라이드: 하위 삭제) → redirect list.do | View.jsp:L106, Regist.jsp:L166 | DELETE /api/cpca/check-items/{id} | 변경 | GenericController.java:L407-424, ServiceImpl.java:L88-91 |
| **오버라이드** exceldown | /cpca/chkiem/exceldown.do | GET/POST | void(엑셀) | excelList 10컬럼 | List.jsp:L52 | GET /api/cpca/check-items/excel | 변경 | Controller.java:L43-66 |
| **추가** mngRegist | /cpca/chkiem/mngRegist.do | GET/POST | String(팝업 뷰) | 업무구분 첫 코드 + 레벨1 목록 | List.jsp:L113 | 제거 (React 모달) + 분류 조회 API | 제거 | Controller.java:L68-86 |
| **추가** ajaxSaveList | /cpca/chkiem/ajaxSaveList.do | POST | jsonView | @CommandArray 목록 I/U/D 일괄 | MngRegist.jsp:L276 | PUT /api/cpca/check-items/categories (JSON 배열, 행별 op) | 변경 | Controller.java:L97-114, ServiceImpl.java:L42-58 |
| **추가** ajaxSelectLevelList | /cpca/chkiem/ajaxSelectLevelList.do | POST | jsonView | 레벨별 분류 목록 | Regist.jsp:L214, MngRegist.jsp:L130, L168, SortRegist.jsp:L102, L138 | GET /api/cpca/check-items/categories?level&jobTypeCdId&upperId&useAt | 변경 | Controller.java:L119-135 |
| **추가** sortRegist | /cpca/chkiem/sortRegist.do | GET/POST | String(팝업 뷰) | 정렬 관리 | List.jsp:L119 | 제거 (React 모달) | 제거 | Controller.java:L137-147 |
| **추가** ajaxSortSaveList | /cpca/chkiem/ajaxSortSaveList.do | POST | jsonView | 정렬번호 일괄 수정 | SortRegist.jsp:L189 | PATCH /api/cpca/check-items/sort-orders | 변경 | Controller.java:L158-175, ServiceImpl.java:L61-71 |

- 화면 공통: `/goPagination.do` (List.jsp:L95), 대상부서 선택 팝업 `/cpca/targetdept/popup/list.do` (Regist.jsp:L276 — CpcaTargetDept 문서).

**(B) 상속으로 존재하지만 화면에서 호출하지 않는 URL**

| URL | 원래 기능 | 비고 | TO-BE |
|---|---|---|---|
| listAll.do, searchAll.do, ajaxList.do, ajaxView.do | 목록/상세 | 동작 | 제거 |
| save.do, ajaxSave.do, updateSttus.do, ajaxUpdateSttus.do, ajaxDuplChk.do | | XML id 없음 → 실패 | 제거 |
| ajaxInsert.do, ajaxUpdate.do, ajaxDelete.do | JSON 저장/삭제 | 동작 (서비스 오버라이드 경유), URL 권한 미등록 | 제거, 즉시 차단 권장 |
| exceldownJxls.do, exceldownJsp.do | 엑셀 | 미사용 | 제거 |
| (RSC만 등록) popup/list.do, popup/search.do | - | **TB_COSY_RSC에 CPW_010205_12/13으로 등록됐지만 Controller에 매핑 없음** (MENU SQL:L451-452) | 권한 데이터 정리 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpca/chkiem/{동작}.do | /api/cpca/check-items, 분류는 /categories, 계획 적용 대상은 /applicable |
| 요청 파라미터 | @ModelAttribute VO, @CommandArray 병렬 배열 | JSON DTO / List<DTO> |
| 응답 형식 | Tiles, Redirect+Flash, jsonView | { code, message, data } |
| 오류 응답 | 예외 삼킴 | ProblemDetail |
| 페이징 | PageBounds | page, size |
| API 문서화 / 기존 URL 호환 | 없음 / - | springdoc / 미결 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | name 배열(editTy[], chkiemId[], …)을 ArrayList<CpcaChkiemVO>로 조립 | ajaxSaveList, ajaxSortSaveList | JSON 배열 바인딩 | dispatcher-servlet.xml:L32, Controller.java:L98, L159 |
| @InitBinder (DISALLOWED_FIELDS 빈 배열) | Binder | 금지 필드 없음 | 이 Controller | DTO 제한 | Controller.java:L177-182 |
| CustomInterceptor | Interceptor | SysLog | *.do | 이관 | dispatcher-servlet.xml:L40 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| SimpleMappingExceptionResolver | 오류 JSP | @RestControllerAdvice |
| Controller 삼킴 | 목록·분류 조회 실패 시 빈 결과 정상 응답 | 예외 전파 |
| sortRegist는 try/catch 없음 | selectJobTypeCodeView 예외가 그대로 전파 (Controller.java:L140) | 공통 처리 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | excelList(유형 행 확장) → ExcelUtil.excelDownload. 컬럼: 업무구분, 대분류, 중분류, 점검항목, 대상유형, 대상부서, 정렬, 사용여부, 유형명, 준수여부 | 전체 건 | POI SXSSF (Controller.java:L43-66) |
| 첨부파일 | 해당 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 / CSRF | 시스템 공통 |
| 세션 상태 | @SessionAttributes 제거 — 계획 화면의 적용 대상 조회는 무상태 API로 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | TB_COSY_RSC CPW_010205_01~14: list, search, view, regist, modify, insert, update, delete, exceldown, mngRegist, ajaxSaveList, popup/list(매핑 없음), popup/search(매핑 없음), ajaxListAll. MENU_RSC는 CPW_010205에만 연결 | 재매핑 | MENU SQL:L440-453, L1815-1828 |
| **미등록 URL (화면 사용 중)** | ajaxSelectLevelList.do, sortRegist.do, **ajaxSortSaveList.do(데이터 변경)** — 권한 검사 대상에서 빠짐 (확인 필요: 미매칭 URL 기본 정책) | 명시 권한, 기본 거부 | blueit/cpms/src/main/resources/spring/context-security.xml:L104-133 |
| 메뉴별 권한 의존 | CPW_010202(계획관리) 메뉴 MENU_RSC에는 chkiem/ajaxListAll이 없음 — 사용자가 CPW_010205 권한을 함께 가진 덕분에 동작(ROLE_ADMIN/MANAGE/CNFIT는 COM_005_002 전체) | 적용 대상 조회 API를 CPW_010202 권한에도 명시 연결 | MENU SQL:L1776-1785, L3112-3119 |
| 세션 사용자 | suserId (CommonVO 기본값) | 인증 정보 주입 | CommonVO.java:L126 |
| **사용자 ID 위조 가능성** | DISALLOWED_FIELDS 빈 배열 → suserId 바인딩 가능. @CommandArray 목록 VO도 같은 위험 (확인 필요) | DTO 제외 | Controller.java:L177-182, CommonVO.java:L581-583 |
| **화면 제어만 있는 검증** | 구분관리에서 하위 항목이 있는 분류 삭제 금지(lowerCnt>0)·사용여부 변경 금지는 JSP에서만 처리 → ajaxSaveList(D)를 직접 호출하면 하위 항목이 고아가 됨 | 서버에서 하위 존재 검사 | CpcaChkiemMngRegist.jsp:L60, L66-67, L228-234, ServiceImpl.java:L52 |
| 사용 중 삭제 | 점검항목이 계획에 복사된 뒤 삭제해도 차단 없음 (계획은 스냅샷이라 조회는 유지, FK 없음) | 요건 확인 | blueit/cpms/DATABASE/CPSOL/10.CREATE_ORACLE/CREATE_TB_CPSOL.sql (FOREIGN KEY 0건) |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] XSS: 점검항목 내용을 `escapeXml="false"`로 출력(계획 화면 포함, CpcaPlanRegist.jsp:L153) — 입력 필터 의존
- [ ] CSRF / HTTP 메서드 제한 없음
- [ ] 미등록 데이터 변경 URL(ajaxSortSaveList.do, ajaxDelete.do 등)
- [ ] suserId 바인딩
- [ ] 하위 항목 삭제 서버 검증 누락

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 (직접) | - | - | 패키지 내 @Scheduled/Quartz 0건 | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpca/chkiem/ |
| (참고) 정기 월별 계획 생성 배치 | cpcaPlanBatchController → 계획 생성 시 copyAllItem이 TB_CPCA_CHKIEM을 읽음 | 확인 필요 | 점검항목 복사 | TB_CPCA_CHKIEM* | - | 기준정보 스키마 유지 | blueit/cpms/src/main/java/com/tyli/cpms/cpca/plan/CpcaPlanBatchController.java:L38 (copyAllItem 호출 경로 확인 필요) |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | 외부 호출·메일 없음 (검색 0건). 결재 모듈(com.tyli.cpms.cosy.sanctn) 업무 연동 없음 — GenericServiceImpl이 형식상 호출 | - | 호출 제거 | GenericServiceImpl.java:L110-146 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 로깅 | StringUtil.exceptionMsg | SLF4J |
| 접속·감사 로그 | CustomInterceptor SysLog | 이관 |
| 변경 이력 | 없음 (정렬 변경은 UPD_DT도 갱신 안 함) | 요건 확인 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/배포 | 공통 기준선 | 시스템 공통 | 전용 항목 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 점검항목 목록·적용 대상 조회(행당 서브쿼리 6개, XMLAGG) | AS-IS 이하 | 부하 테스트 |
| NF-002 | 정합성 | 계획 화면 미리보기 항목과 계획 저장 후 복사된 항목이 같음 | 100% 일치 | 시나리오 비교 |
| NF-003 | 정합성 | 동시 등록 시 CHKIEM_ID 중복 없음 | 0건 | 동시성 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 점검항목 등록·수정·삭제(하위 3종), 구분관리 I/U/D, 정렬 | 분기 100% |
| SQL 결과 비교 | 17개 SQL, 특히 list 배열 분기 4가지 조합 | 100% 일치 |
| 통합 테스트 (공유) | CPW_010205 관리 → CPW_010202 계획 등록 미리보기 → 계획 저장(copyAllItem) → CPW_010203/04 스냅샷 표시 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | GenericController 상속을 제거하고 화면 실사용 15개 기능만 REST로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | GenericServiceImpl/EgovAbstractServiceImpl 상속과 형식상 첨부파일·결재 호출을 제거한다 | 5.1, 5.2 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap 파라미터·결과, egov @Mapper, BaseException, EgovMessageSource를 표준으로 대체하고 메시지 키(cpw.ca.chkiem.*)를 유지한다 | 5.1, 4.3 | TC-EGV-003 | |
| REQ-EGV-004 | @CommandArray 병렬 배열 바인딩을 JSON 배열 DTO로 대체한다 | 7.3 | TC-EGV-004 | |
| REQ-DAT-001 | Mapper XML SQL 17개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | CHKIEM_ID 채번을 동시성이 보장되는 방식으로 바꾸고 'CGI_n' 형식을 유지한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 등록·수정·삭제는 본문과 하위 3종(유형·대상유형·대상부서)을 한 트랜잭션으로 처리하고, 수정은 하위 전체 삭제 후 재등록 규칙을 유지한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | selectJobTypeCodeView의 ROWNUM/ORDER BY 순서 결함을 정정해 업무구분 첫 코드(SORT_SN 순)를 반환한다 | 6.2 | TC-DAT-004 | |
| REQ-DAT-005 | list와 excelList의 중복 WHERE 조건을 하나의 조건 조각으로 통합한다 | 6.2 | TC-DAT-005 | |
| REQ-DAT-006 | 페이징을 TO-BE 방식으로 바꾸고 결과가 같아야 한다 | 5.1 | TC-DAT-006 | |
| REQ-WEB-001 | 점검항목 목록 API(업무구분·대상유형·사용여부·검색유형 cn/bup/up/dept·페이징)를 제공한다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | **계획 적용 대상 점검항목 조회 API를 메뉴 공통으로 설계**한다: 업무구분, 대상유형 배열, 대상부서 배열(4가지 OR 규칙), 사용 항목만, 페이징 없음 — CPW_010202가 사용 | 공유 현황, 메뉴별 분기 | TC-WEB-002 | |
| REQ-WEB-003 | 적용 대상 조회 규칙과 계획 복사(CpcaPlanMapper.copyAllItem) 규칙을 같은 공통 쿼리로 관리하거나, 둘의 결과가 같음을 회귀 테스트로 보장한다 | RSK-002 | TC-WEB-003 | |
| REQ-WEB-004 | 점검항목 상세 API는 유형 목록·대상부서 목록을 포함한다 | 7.1 view | TC-WEB-004 | |
| REQ-WEB-005 | 점검항목 등록·수정·삭제 API를 제공한다 | 7.1 | TC-WEB-005 | |
| REQ-WEB-006 | 분류(대·중분류) 조회 API와 일괄 저장(I/U/D) API를 제공한다 (등록 화면 셀렉트, 구분관리) | 7.1 | TC-WEB-006 | |
| REQ-WEB-007 | 정렬번호 일괄 수정 API를 제공한다 | 7.1 | TC-WEB-007 | |
| REQ-WEB-008 | 엑셀 다운로드(유형 행 확장 10컬럼)를 제공한다 | 7.5 | TC-WEB-008 | |
| REQ-WEB-009 | JSP 공통코드 태그가 Mapper SQL(selectLevelList)을 직접 실행하던 방식을 분류 조회 API 호출로 바꾼다 | 공유 현황, 5.2 | TC-WEB-009 | |
| REQ-WEB-010 | commons-validator 규칙(jobTypeCdId·상위분류·chkiemCn(4000byte)·sortSn(정수)·useAt 필수)을 Bean Validation으로 옮긴다 | CpcaChkiem.xml:L9-31 | TC-WEB-010 | |
| REQ-WEB-011 | 미사용 상속 URL은 만들지 않는다 | 7.1 (B) | TC-WEB-011 | |
| REQ-SEC-001 | 등록·수정자 ID는 인증 정보에서만 설정한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | **메뉴별 권한 분리**: 관리 API는 CPW_010205, 적용 대상 조회 API는 CPW_010202(및 CPW_010205)에 명시 매핑하고 미등록·미존재 URL 권한 데이터(popup/list 등)를 정리한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 하위 항목이 있는 분류의 삭제·미사용 전환을 서버에서 차단한다 | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 상태 변경 API는 POST/PUT/PATCH/DELETE로만 허용하고 세션 상태를 쓰지 않는다 | 7.6, 8.2 | TC-SEC-004 | |
| REQ-LOG-001 | 시스템 접속 로그를 TO-BE API에도 남긴다 | 11 | TC-LOG-001 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — list SQL**: list는 관리 목록(CPW_010205)과 계획 적용 대상 미리보기(CPW_010202)가 공용. 관리 화면 요구로 조건·정렬·LEVEL 필터를 바꾸면 계획 화면 미리보기가 달라짐. 반대로 배열 분기를 고치면 관리 목록은 영향 없지만 excelList와 불일치 | 상 | 중 | 용도별 쿼리 분리(관리 목록 / 적용 대상), 조건 조각 공유 | |
| RSK-002 | **공유로 인한 변경 영향 — 선정 규칙 이원화**: 미리보기(Chkiem list 배열 분기)와 실제 복사(CpcaPlanMapper.copyAllItem)가 같은 규칙을 별도 SQL로 구현(4개 UNION). 한쪽만 고치면 계획 화면에 보인 항목과 실제 점검 항목이 달라짐 (CPW_010202→CPS_010201/CPW_010203/04 전파) | 상 | 중 | REQ-WEB-003 | |
| RSK-003 | **공유로 인한 변경 영향 — 세션 VO**: 같은 세션에서 CPW_010205 검색 조건(srchTargetTyCdId 등)이 CPW_010202 ajaxListAll에 남을 수 있음 (확인 필요) | 중 | 중 | 무상태 API | |
| RSK-004 | **공유로 인한 변경 영향 — 숨은 호출자**: Regist.jsp 공통코드 태그가 `com.tyli.cpms.cpca.chkiem.CpcaChkiemMapper.selectLevelList`를 이름으로 직접 실행 → namespace·id 변경 시 컴파일 오류 없이 화면 셀렉트가 빔 | 중 | 중 | REQ-WEB-009 | |
| RSK-005 | **공유로 인한 변경 영향 — 메시지 키·대상부서 테이블**: cpw.ca.chkiem.* 키를 계획 화면도 사용. listDept·list가 TB_CPCA_TARGET_DEPT를 조인하므로 대상부서 프로그램 변경도 이 화면에 영향 | 중 | 하 | 키·스키마 유지 | |
| RSK-006 | **미리보기·복사 규칙 불일치(결함 의심)**: 이 프로그램 list의 "대상유형 → 그 유형의 대상부서에 지정된 항목" 분기는 TB_CPCA_TARGET_DEPT.DEL_AT='N'을 두지만(Mapper XML:L121-123, L158-160), 실제 복사 copyAllItem의 같은 분기(CpcaPlanMapper.xml:L229-237)와 CpcaRptiem의 같은 분기(CpcaRptiemMapper.xml:L133-136, L169-172)에는 없음 → 삭제된 대상부서 경유 항목이 계획 화면 미리보기에는 안 보이지만 저장 시 복사될 수 있음. 통합 리팩터링 시 어느 쪽을 기준으로 할지 결정 필요 | 중 | 중 | 업무 확인 후 규칙 통일(REQ-WEB-003) | |
| RSK-007 | MAX+1 채번 PK 충돌 | 중 | 하 | REQ-DAT-002 | |
| RSK-008 | 구분관리 D 처리 시 하위 고아 데이터(FK 없음) | 중 | 하 | REQ-SEC-003 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 매핑서가 CPW_010203/04를 사용 메뉴로 기재한 근거 | 공유 현황 | 매핑서 작성자 | | 미결 | |
| 3 | 계획에 사용된 점검항목의 삭제 허용 여부 | 8.1 | 업무 담당 | | 미결 | |
| 4 | 미등록 URL 기본 접근 정책, popup/list RSC 데이터 정리 | 8.1 | 개발팀·운영팀 | | 미결 | |
| 5 | @SessionAttributes 하에서 ajaxListAll의 세션 VO 재사용 여부 (제네릭 T 파라미터의 모델 속성명) | 2.2 | 개발팀 | | 미결 | |
| 6 | 라이브러리 버전 | 3.1 | 개발팀 | | 미결 | |
| 7 | 대상부서 경유 항목 선정 시 삭제된 대상부서(DEL_AT='Y') 제외 여부 — 미리보기와 복사 중 기준 결정 | 15.1 RSK-006 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpcaChkiemController extends GenericController | CpcaCheckItemRestController (/api/cpca/check-items, /categories, /applicable, /sort-orders) |
| CpcaChkiemServiceImpl extends GenericServiceImpl | CpcaCheckItemService (@Service, @Transactional) |
| CpcaChkiemMapper (egov @Mapper) | MyBatis @Mapper |
| CpcaChkiemVO | 검색 DTO / 적용대상 조회 DTO / 저장 DTO(types[], targetTyCdIds[], deptIds[]) / 분류 일괄저장 DTO |
| @CommandArray ArrayList<VO> | @RequestBody List<DTO> |
| EgovMap | DTO |
| Tiles 뷰·팝업 | React 화면·모달 |
| validator/cpca/chkiem/CpcaChkiem.xml | Bean Validation |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMessageSource, EgovMap, EgovUserDetailsHelper(간접)
- [x] import javax.servlet (Controller L7-8, ServiceImpl L6)
- [x] `${` 검색: 0건
- [x] Oracle 종속: XMLAGG/XMLELEMENT/EXTRACT, ROWNUM, NVL, SYSDATE, TO_CHAR, TO_NUMBER, SUBSTR, `||`
- [x] 뷰 반환: list/view/regist/modify/mngRegist/sortRegist
- [x] JSP의 Mapper 직접 실행(CommTag queryKey) 1건
- [x] 배치·연계 키워드: 0건

## 부록 C. 전환 작업 단계 (이 프로그램)

1. DTO·Mapper 이관(채번 변경, 조건 조각 통합, selectJobTypeCodeView 정정)
2. Service 작성(등록·수정·삭제, 분류 일괄저장·하위 검사, 정렬)
3. REST Controller 작성(관리 API + 메뉴 공통 적용 대상 API)
4. 계획 화면(CPW_010202) 미리보기와 copyAllItem 결과 비교 테스트
5. AS-IS 결과 비교, 권한 데이터 재등록
