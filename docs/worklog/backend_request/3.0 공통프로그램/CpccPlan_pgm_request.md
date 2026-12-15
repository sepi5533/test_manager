# CpccPlan 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.36. `CpccPlanController`(`/cpcc/plan/*`)는 내부통제 점검 > 준법업무 점검의 **준법점검 계획**을 관리합니다. CPW_010101은 진입 화면이고, CPW_010102(준법점검 결과)는 결과 등록 시 확정된 계획을 고르는 선택 팝업과 계획 상세 팝업을 엽니다. 매핑서 목록에는 없지만 결과 정보 include JSP(IncCpccResultView.jsp)를 쓰는 CPW_010103(조치요구 관리)·CPW_010104(사후관리) 화면도 계획 상세 팝업(`popup/view.do`)을 호출합니다.

메뉴 정의 출처: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L22(CPW_010000 내부통제 점검), L25(CPW_010100 준법업무 점검), L26-29.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_010101 | 내부통제 점검 > 준법업무 점검 > 준법점검 계획 (L26) | 관리부서 CPW (COM_005_002) | **진입** (메인 프로그램) | /cpcc/plan/list.do, search.do, view.do, regist.do, modify.do, insert.do, update.do, delete.do (+ 공통 /file/fileUpload.do, /file/fileList.do, /goPagination.do) | blueit/cpms/WebContent/WEB-INF/jsp/cpcc/plan/CpccPlanList.jsp:L36, L44, L87, L95 / CpccPlanRegist.jsp:L59-61, L71-73, L138 / CpccPlanView.jsp:L50-55 |
| CPW_010102 | 내부통제 점검 > 준법업무 점검 > 준법점검 결과 (L27) | 관리부서 CPW | **팝업** — 확정(CPW_015_002) 계획 선택 후 ajaxView로 계획 값을 받아 결과 폼에 채움, 계획 상세 보기 | /cpcc/plan/popup/list.do, popup/search.do, ajaxView.do, popup/view.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcc/result/CpccResultRegist.jsp:L257, L262-283 / CpccResultView.jsp:L167 / cpcc/plan/CpccPlanPopupList.jsp:L26, L79-91 / CpccPlanPopupView.jsp |
| (참고) CPW_010103 | 내부통제 점검 > 준법업무 점검 > 조치요구 관리 (L28) | 관리부서 CPW | 팝업(간접) — 결과 include JSP의 "계획조회" | /cpcc/plan/popup/view.do | blueit/cpms/WebContent/WEB-INF/jsp/cpcc/result/IncCpccResultView.jsp:L114 ← cpcc/expln/CpccAdmExplnMngRegist.jsp:L21, CpccAdmExplnMngView.jsp:L21 |
| (참고) CPW_010104 | 내부통제 점검 > 준법업무 점검 > 준법점검 사후관리 (L29) | 관리부서 CPW | 팝업(간접) — 같은 include | /cpcc/plan/popup/view.do | IncCpccResultView.jsp:L114 ← cpcc/flpmn/CpccFlpmnAdmModify.jsp:L17, CpccFlpmnAdmView.jsp:L17, CpccFlpmnHrModify.jsp:L17, CpccFlpmnHrView.jsp:L23 |

(참고) 행은 매핑서 3장 목록에 없으므로 매핑서 재확인이 필요합니다.

**데이터·코드 수준 공유**:

| 공유 대상 | 사용 프로그램 | 내용 | 출처 |
|---|---|---|---|
| CpccPlanVO 상속 | CpccResultVO(준법점검 결과) | 결과 VO가 계획 VO를 상속. 계획 VO에 **결과 전용 필드**(chckUserIdArr·chckUserBgndeArr·chckUserRmArr·chckDeptIdArr·chckDeptBgndeArr)가 선언되어 있고 CpccResultServiceImpl이 사용 | blueit/cpms/src/main/java/com/tyli/cpms/cpcc/result/CpccResultVO.java:L5, L35, L42, L48 / blueit/cpms/src/main/java/com/tyli/cpms/cpcc/plan/CpccPlanVO.java:L27-33 / blueit/cpms/src/main/java/com/tyli/cpms/cpcc/result/CpccResultServiceImpl.java:L111-125 |
| TB_CPCC_PLAN | CpccResultMapper | 결과 조회에서 계획 테이블 조인 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcc/result/CpccResultMapper.xml:L39, L101, L319 |
| TB_CPCC_RESULT | 이 프로그램 list/view | 결과 건수(RESULT_CNT)·보고 여부(REPORT_AT) 계산 → 수정·삭제 버튼 노출 조건 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcc/plan/CpccPlanMapper.xml:L22-26, L83 / CpccPlanView.jsp:L52 |
| TB_COCM_GWDOC | 그룹웨어 문서(공통) | 관련문서 매핑·문서번호 검색 | CpccPlanMapper.xml:L49-59, L156-166 |

### 메뉴·파라미터별 동작 분기

| URL | 분기 조건 | 메뉴별 동작 | 출처 |
|---|---|---|---|
| list.do vs search.do | URL 접미어 | list → VO 초기화 + **srchYy=올해** 기본값, search → 검색조건 유지 | blueit/cpms/src/main/java/com/tyli/cpms/cpcc/plan/CpccPlanController.java:L39-62 (L45-48) |
| popup/list.do, popup/search.do | 서버 고정 조건 | CPW_010102 전용. `srchPlanSttusCdId=CPW_015_002`(완료/확정) 강제, pageUnit 10 고정(GenericCode.DEFAULT_PAGEUNIT), list면 srchYy=올해 | CpccPlanController.java:L64-85 (L72-73) / blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericCode.java:L40 |
| ajaxView.do | - | CPW_010102 팝업에서 행 선택 시 계획 VO(planId, planYm, planKndCdId, planBgnde, planEndde, planNmpr, planSj)를 JSON으로 받아 opener.fn_setPlanInfo로 결과 폼에 복사. 상속 ajaxView는 addViewReference로 docList도 같이 반환 | CpccPlanPopupList.jsp:L79-91 / blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericController.java:L515-526 / CpccResultRegist.jsp:L262-283 |
| popup/view.do | 호출 메뉴 | CPW_010102·010103·010104 공통. 모델 `cpccPlanVO`+docList, 첨부는 삭제 불가(pfileDelAt=N) | CpccPlanController.java:L87-104 / CpccPlanPopupView.jsp:L41-44 |
| insert.do / update.do | 요청 planSttusCdId | 임시저장 CPW_015_001 / 확정 CPW_015_002. 확정해도 알림·결재·하위 데이터 생성 없음 | CpccPlanRegist.jsp:L72-73, L114-138 |
| 수정·삭제 버튼 | 상태·결과 건수·작성자 | `planSttusCdId != CPW_015_002 && resultCnt == 0 && updUserId == 로그인 사용자`일 때만 노출 (화면 제어만) | CpccPlanView.jsp:L52-55 |

### 계획 상태 흐름 (CPW_015)

| 단계 | 상태 | 발생 위치 | 후속 처리 | 출처 |
|---|---|---|---|---|
| 임시저장 | CPW_015_001 작성 | CPW_010101 | - | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_CODE.sql:L242 |
| 확정 | CPW_015_002 완료 | CPW_010101 | CPW_010102 선택 팝업에 노출 → 결과 등록 | INSERT_CPSOL_CODE.sql:L243 / CpccPlanController.java:L72 |

결재·알림·배치 없음: 이 프로그램 소스에 TrsmUtil·sanctnAfterCall·배치 코드가 없고, 화면에 결재선 include가 없습니다. 결재 종류 CPW_00208(INSERT_CPSOL_BASIS.sql:L68)은 CpccResult(결과 보고)용입니다.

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
| 대상 시스템 | 다수 화면 공유 프로그램 — CpccPlanController (사용 메뉴 2개) / 프로그램: CpccPlan (CpccPlanController, CpccPlanService, CpccPlanServiceImpl, CpccPlanMapper, CpccPlanVO, CpccPlanMapper.xml) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열(egovframework.rte.*) / Spring 3.2 XML 스키마 / MyBatis + mybatis-paginator |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | 이 프로그램 JSP 5개 + 호출하는 외부 JSP 3개(CpccResultRegist, CpccResultView, IncCpccResultView 및 이를 include하는 6개 화면)는 React로 별도 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CpccPlanController(112줄), CpccPlanService(14줄), CpccPlanServiceImpl(71줄), CpccPlanMapper(19줄), CpccPlanVO(296줄), CpccPlanMapper.xml(185줄, SQL 8개 + selectKey 1개), 검증 규칙 validator/cpcc/plan/CpccPlan.xml, JSP 5개(CpccPlanList/Regist/View/PopupList/PopupView) |
| 제외 범위 | 공통 베이스, 첨부(cocm/file), CpccResult·CpccAdmExpln·CpccFlpmn(별개 프로그램, 의존 관계만 기록), 그룹웨어 문서(TB_COCM_GWDOC) |
| 전환 원칙 | 업무 로직(계획 CRUD, 관련문서 매핑, 확정 계획만 결과에서 선택)은 유지 / eGov 의존 제거 / 결과·조치·사후관리 화면이 쓰는 상세 API를 메뉴 공통으로 설계 |
| 전제 조건 | DB 스키마(TB_CPCC_PLAN, TB_CPCC_PLAN_DOC_MAPNG) 변경 없음 |
| 제약 사항 | CpccResultVO가 CpccPlanVO를 상속하므로 계획 DTO 변경이 결과 프로그램 바인딩에 영향 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| AS-IS / TO-BE / RTE | 공통 정의와 같음 |
| 준법점검 계획(PLAN) | 점검 종류(CPW_014)·기간·일수·인원을 정하는 단위. PLAN_ID 'CPI_n' |
| 관련문서(DOC_MAPNG) | 그룹웨어 문서(TB_COCM_GWDOC)와 계획의 매핑 |
| 준법점검 결과(RESULT) | 확정된 계획을 골라 등록하는 결과(별개 프로그램 CpccResult) |

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 (LTS) | 변경 | 공통 기준선 |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x / Spring 7.x | 변경 | |
| 서블릿 API | javax.servlet 3.1 | jakarta.servlet 6.x | 변경 | CpccPlanController.java:L5, blueit/cpms/src/main/java/com/tyli/cpms/cpcc/plan/CpccPlanServiceImpl.java:L5 |
| WAS·빌드 | Tomcat 8.5/9.0, Eclipse WAR | 공통 결정 | 변경 | |
| 퍼시스턴스 | MyBatis + mybatis-paginator | MyBatis 3.5+ | 변경 | |
| 뷰 | JSP + Tiles3 | 제거 (REST + React) | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 배포 단위 | WAR 1개 (공통 기준선) |
| 세션 방식 | WAS 세션 + egov-security, session-timeout 60분 (blueit/cpms/WebContent/WEB-INF/web.xml:L149) |
| 이 프로그램의 세션 사용 | @SessionAttributes(types=CpccPlanVO.class) (CpccPlanController.java:L25). **등록 폼에 planId hidden이 없어** update.do가 세션에 남은 VO의 planId로 동작 (CpccPlanRegist.jsp:L11 — planSttusCdId만 hidden) → 세션 의존 제거 시 반드시 planId 전달 필요 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cpcc.plan | 준법점검 계획 | 5 | blueit/cpms/src/main/java/com/tyli/cpms/cpcc/plan/ |
| com.tyli.cpms.cosy.generic | 공통 CRUD 베이스 | 상속 | |
| sqlmap/mappers/oracle/cpcc/plan | MyBatis XML | 1 | CpccPlanMapper.xml |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5개 / 512줄 | |
| Controller 수 / URL 수 | 1 / 직접 선언 5개(list·search 오버라이드, popup/list·popup/search, popup/view) + 상속 URL 24개 | 화면 실사용 URL 12개 (7.1) |
| SQL Mapper XML 파일 / SQL 문 수 | 1 / 8 (select 3, insert 2, update 1, delete 2) + selectKey 1 | |
| Spring 설정 XML 수 | 0 | |
| JSP 수 | 5 | |
| 배치 Job 수 | 0 | |
| 외부 라이브러리 수 | 0 | |

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (이 프로그램이 직접 쓰는 것)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn) | 미확인 | BaseException, EgovBizException | 업무 예외 | - | 대체 | CpccPlanController.java:L20-21 |
| 2 | egovframework.rte (psl.dataaccess) | 미확인 | @Mapper, EgovMap | MyBatis @Mapper, DTO | Boot 관리 | 대체 | blueit/cpms/src/main/java/com/tyli/cpms/cpcc/plan/CpccPlanMapper.java:L8-9, L11 |
| 3 | mybatis-paginator | 미확인 | 목록·팝업 페이징 | PageHelper 등 | 최신 | 대체 | CpccPlanController.java:L51, L73 |
| 4 | Apache Tiles 3 | 미확인 | 뷰 | - | - | 제거 | |
| 5 | commons-validator | 미확인 | 입력 검증 | Bean Validation | Boot 관리 | 대체 | blueit/cpms/src/main/resources/validator/cpcc/plan/CpccPlan.xml |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| mybatis-paginator, commons-validator | 미확인 | 유지보수 중단 / Jakarta 미지원 | PageHelper, Bean Validation | 공통 기준선 |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| 해당 없음 | - | 전용 비공개 jar 없음 | - | - | - |

## 4. 설정 분석

### 4.1 web.xml 분석

공통 기준선과 같습니다. HTMLTagFilter(*.do)가 planSj·planCn을 치환합니다(blueit/cpms/WebContent/WEB-INF/web.xml:L51).

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | com.tyli.com.cmm.filter.HTMLTagFilter | *.do 파라미터 치환 | 출력 이스케이프 정책 결정 | web.xml:L51 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | tx:advice `*` rollback-for=Exception | CpccPlanServiceImpl 트랜잭션 | @Transactional | 변경 | blueit/cpms/src/main/resources/spring/context-transaction.xml:L26, L37-38 |
| dispatcher-servlet.xml | jsonView, Tiles | ajaxView·화면 | @RestController | 변경 | 공통 기준선 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| 해당 없음 | - | - | 이 프로그램 전용 키 없음 | - | - |

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 클래스 수 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| EgovAbstractServiceImpl (GenericServiceImpl 경유) | 상속 | 1 | 서비스 공통 | 상속 제거 | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | 1 | Mapper 스캔 | MyBatis @Mapper | 하 |
| EgovMap | 파라미터·반환 | 3 (Service L12, Mapper L14·L18, ServiceImpl L62) | 관련문서 목록·INSERT 파라미터 | DTO | 하 |
| BaseException / EgovBizException | throws·catch | 4 | 예외 | 업무 예외 | 하 |
| EgovMessageSource (상속 필드) | 사용 | 1 | 팝업 제목(cpw.cc.plan.popup.info, cpw.cc.plan.stitle) | MessageSource | 하 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일 | com.tyli.cpms.cocm.file.FileService | Y | insert/update/delete 상속 경유 comFile | 공통 업로드 API | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/GenericServiceImpl.java:L112, L125, L143 |
| 결재 | cosy/sanctn | - | 미사용 (상속 메서드가 comSanctn을 호출하지만 sanctnVriablNm 없음 → 동작 없음) | 결재 호출 제거 | GenericServiceImpl.java:L113, L117, L126, L130, L144 |
| 공통코드 태그 | ct:comm | Y | 점검종류 CPW_014, 상태 CPW_015 | 코드 API | CpccPlanList.jsp:L16, L21 / CpccPlanRegist.jsp:L32 |
| DateUtil.getNowYear | com.tyli.cpms.cosy.util | Y | 연도 기본값 | java.time | CpccPlanController.java:L47, L70 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① eGov 최신 ② 순수 Spring Boot ③ 혼합 | 미결 | 공통 기준선 |
| 계획 프로그램 공통화 | 공통 베이스 / 개별 | **개별 유지 권장 (API 규약만 통일)** — 15.3 | 구조 비교 |

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI/DBCP | 공통 | Hikari | 전용 없음 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cpcc/plan/CpccPlanMapper.xml | MyBatis | CpccPlanMapper | 8 + selectKey 1 | SUBSTR(…,0,4)(Oracle은 0을 1로 처리), NVL, SYSDATE, TO_CHAR/TO_DATE, `||` 연결 | MyBatis 유지 | 하 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cpcc/plan/CpccPlanMapper.xml |

SQL id별 상세:

| SQL id | 종류 | 대상 테이블 | 호출 경로 | Oracle 종속·주의 | 출처 |
|---|---|---|---|---|---|
| list | select | TB_CPCC_PLAN, TB_COSY_CODE(2회), TB_COSY_PSN_USER, TB_CPCC_RESULT, (문서 검색 시) TB_CPCC_PLAN_DOC_MAPNG, TB_COCM_GWDOC | list/search, popup/list·search | `SUBSTR(A.PLAN_YM, 0, 4)`, 결과 건수·보고 여부 서브쿼리, srchTy='doc'(문서번호) 조건은 SQL에만 있고 화면 선택지에 없음 | CpccPlanMapper.xml:L5-64 (L22-26, L37, L49-59) |
| view | select | TB_CPCC_PLAN, TB_COSY_CODE, TB_COSY_PSN_USER, TB_CPCC_RESULT | view, modify, ajaxView, popup/view | PLAN_STTUS_CD_NM 별칭에 맞는 VO 필드가 없음(VO는 planSttuCdNm 오타) → 상세에서 상태명 미매핑 | L66-92 / CpccPlanVO.java:L20, L129-133 |
| insert | insert | TB_CPCC_PLAN | insert.do | selectKey `'CPI_'||MAX+1` (6.4) | L94-131 |
| update | update | TB_CPCC_PLAN | update.do | NVL(#{planDaycnt},0) — int 필드라 실효 없음 | L133-148 |
| delete | delete | TB_CPCC_PLAN | delete.do | | L150-153 |
| docList | select | TB_CPCC_PLAN_DOC_MAPNG, TB_COCM_GWDOC | addViewReference(view, modify 제외, ajaxView, popup/view) | 화면 JSP 어디에도 docList 표시 없음 | L156-166 |
| subDelete | delete | TB_CPCC_PLAN_DOC_MAPNG | comSaveDoc(insert/update), delete | **update마다 관련문서 전체 삭제**, 화면이 docIdArr를 보내지 않아 재등록 없음 → 관련문서 매핑이 수정 시 항상 사라짐 (결함 의심) | L169-172 / CpccPlanServiceImpl.java:L53-69 |
| docInsert | insert | TB_CPCC_PLAN_DOC_MAPNG | comSaveDoc 루프 | 실제 호출 경로 없음(docIdArr 전송 JSP 없음, cpcc JSP 전수 검색) | L175-183 |

상속 URL 대비 누락 SQL id: `save`, `duplchk`, **`updateSttus`** → save.do·ajaxSave.do·ajaxDuplChk.do·updateSttus.do·ajaxUpdateSttus.do 호출 시 실패(화면 미사용). 출처: GenericMapper.java:L17-25.

`${}` 사용: **0건**.

하위 항목 복사: **없음**. 확정 시 다른 테이블로 복사·생성하는 처리가 없고, 결과 등록은 CpccResult가 팝업으로 받은 값을 폼에 채워 별도로 저장합니다(CpccResultRegist.jsp:L262-283).

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception | CpccPlanServiceImpl 전체 | @Transactional | context-transaction.xml:L26, L37 |
| insert | super.insert(첨부→INSERT) → comSaveDoc(문서 삭제·재등록) | 한 트랜잭션 | 동일 | CpccPlanServiceImpl.java:L27-35 |
| update | comSaveDoc → super.update | 한 트랜잭션 | 관련문서는 전달된 경우에만 갱신 | CpccPlanServiceImpl.java:L37-43 |
| delete | subDelete → super.delete(첨부 삭제·DELETE) | 한 트랜잭션 | 동일 | CpccPlanServiceImpl.java:L45-51 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 계획 ID | selectKey `'CPI_'||(MAX(숫자부)+1)` | TB_CPCC_PLAN | DB 시퀀스 + 'CPI_' 접두 |
| 점검일수 PLAN_DAYCNT | 화면 JS가 (종료-시작+1) 계산, disabled 필드를 저장 직전에 해제해 전송 | - | 서버에서 계산 (CpccPlanRegist.jsp:L101-111, L136) |

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| CpccPlanController | /cpcc/plan/list.do, search.do (오버라이드) | GET/POST | String(뷰) | tilessub/cpcc/plan/CpccPlanList | CPW_010101 | GET /api/cpcc/plans?year=&kind=&status=&srchTy=&q=&page= (year 기본 올해) | 변경 | CpccPlanController.java:L39-62 / CpccPlanList.jsp:L36, L95 |
| CpccPlanController | /cpcc/plan/view.do (상속) | POST | String(뷰) | CpccPlanView (+docList 미표시) | CPW_010101 | GET /api/cpcc/plans/{id} | 변경 | GenericController.java:L203-218 / CpccPlanController.java:L32-37 |
| CpccPlanController | /cpcc/plan/regist.do, modify.do (상속) | POST | String(뷰) | CpccPlanRegist | CPW_010101 | 화면 전용 / GET 상세 재사용 | 변경 | GenericController.java:L228-261 |
| CpccPlanController | /cpcc/plan/insert.do (상속, 오버라이드) | POST multipart | ModelAndView(Redirect) | → view.do | CPW_010101 | POST /api/cpcc/plans | 변경 | GenericController.java:L308-332 / CpccPlanServiceImpl.java:L27-35 |
| CpccPlanController | /cpcc/plan/update.do (상속, 오버라이드) | POST multipart | ModelAndView(Redirect) | → view.do | CPW_010101 | PUT /api/cpcc/plans/{id} | 변경 | GenericController.java:L343-367 / CpccPlanServiceImpl.java:L37-43 |
| CpccPlanController | /cpcc/plan/delete.do (상속, 오버라이드) | POST | ModelAndView(Redirect) | → list.do | CPW_010101 | DELETE /api/cpcc/plans/{id} | 변경 | GenericController.java:L407-424 / CpccPlanView.jsp:L54 |
| CpccPlanController | /cpcc/plan/popup/list.do, popup/search.do (추가) | POST | String(뷰) | tilespopup/cpcc/plan/CpccPlanPopupList, 상태 CPW_015_002 고정 | **CPW_010102** | GET /api/cpcc/plans?status=CPW_015_002&size=10 (같은 목록 API) | 변경 | CpccPlanController.java:L64-85 / CpccResultRegist.jsp:L257 |
| CpccPlanController | /cpcc/plan/ajaxView.do (상속) | POST(AJAX) | jsonView | {vo, docList} | **CPW_010102** (팝업 선택) | GET /api/cpcc/plans/{id} (같은 상세 API) | 변경 | GenericController.java:L515-526 / CpccPlanPopupList.jsp:L82 |
| CpccPlanController | /cpcc/plan/popup/view.do (추가) | POST | String(뷰) | tilespopup/cpcc/plan/CpccPlanPopupView | **CPW_010102**, CPW_010103, CPW_010104 | GET /api/cpcc/plans/{id} | 변경 | CpccPlanController.java:L87-104 / CpccResultView.jsp:L167, IncCpccResultView.jsp:L114 |

상속되지만 화면이 쓰지 않는 URL: listAll/searchAll, save(실패), updateSttus.do(실패), ajaxDuplChk(실패), ajaxList, ajaxListAll, ajaxSave(실패), ajaxInsert, ajaxUpdate, ajaxUpdateSttus(실패), ajaxDelete, exceldown*. ajaxInsert·ajaxUpdate·ajaxDelete는 동작하는 쓰기 URL이며 권한 미등록 → 제거 대상.

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cpcc/plan/{동작}.do, 팝업 /popup/* | /api/cpcc/plans 하나(메뉴 공통) |
| 요청 파라미터 | @ModelAttribute + 세션 VO(planId 미전송) | JSON DTO, planId 경로 변수 |
| 응답 형식 | Tiles / jsonView | 공통 응답 |
| 페이징 | PageBounds, 팝업 10건 고정 | page/size |
| 날짜·숫자 형식 | 'YYYY-MM(-DD)' ↔ 'YYYYMM(DD)', 일수·인원 int | YearMonth/LocalDate, 정수 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| @InitBinder DISALLOWED_FIELDS | WebDataBinder | 빈 배열 → suserId·planSttusCdId 등 전 필드 바인딩 | /cpcc/plan/* | DTO 허용 필드, 사용자 서버 주입 | CpccPlanController.java:L106-111 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| 목록·팝업에서 예외를 로그 후 빈 목록 반환 | CpccPlanController.java:L54-58, L76-80, L96-100 | @RestControllerAdvice |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 첨부 업로드 | multipart 폼 + /file/fileUpload.do, comFile("S") | 공통 기준(확인 필요) | 공통 업로드 API (CpccPlanRegist.jsp:L7, L59-61) |
| 첨부 조회 | /file/fileList.do (팝업은 pfileDelAt=N) | - | 공통 첨부 목록 API |
| 엑셀 | 없음 | - | 해당 없음 |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| CORS / 인증 | 공통 정책 |
| CSRF | 쓰기 API 적용 |

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 등록 | CPW_010101_01~08(list, search, view, regist, modify, insert, update, delete) SECU_AT='Y'. _09 popup/list, _10 popup/search, _11 ajaxView는 **SECU_AT='N'**(보호 대상 아님 → 권한 쿼리에서 제외). **미등록**: popup/view.do | 팝업·상세 API도 메뉴 권한으로 보호 | blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L317-327 |
| 메뉴-자원 매핑 | CPW_010101 ← _01~_08, CPW_010102 ← _09~_11. SECU_AT='N'이라 매핑은 권한 판정에 쓰이지 않음 | CPW_010102·010103·010104에 상세 조회 권한 부여 | INSERT_CPSOL_MENU.sql:L1689-1696, L1706-1708 / blueit/cpms/src/main/resources/spring/context-security.xml:L109-111, L128 |
| 역할 | CPW_(COM_005_002) 메뉴: ROLE_ADMIN·ROLE_MANAGE·ROLE_CNFIT | 동일 | INSERT_CPSOL_MENU.sql:L3112-3119 |
| 세션 사용자 | RGS/UPD_USER_ID = suserId(CommonVO 초기값), DISALLOWED_FIELDS 빈 배열로 덮어쓰기 가능(확인 필요) | 서버 주입 | blueit/cpms/src/main/java/com/tyli/cpms/cocm/com/CommonVO.java:L126 / CpccPlanMapper.xml:L126-128, L145 |
| 수정·삭제 제한 | 화면 제어만: 확정 아님 && 결과 0건 && **작성자 본인**일 때 버튼 노출. 서버는 상태·결과 존재·작성자 검증 없음 → 확정·결과 연결된 계획도 update.do/delete.do로 수정·삭제 가능 (결과가 참조하는 계획 삭제 시 결과 고아 데이터) | 서버에서 3가지 조건 검증 (REQ-SEC-002) | CpccPlanView.jsp:L52 |
| 데이터 권한 | 조회는 전체 | 동일 | |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] DISALLOWED_FIELDS 빈 배열 (suserId, planSttusCdId)
- [ ] 서버 수정·삭제 조건 검증 없음 (상태, 결과 존재, 작성자)
- [ ] SECU_AT='N' 팝업·ajaxView와 미등록 popup/view.do: 로그인만 하면(또는 비로그인도 — 확인 필요) 계획 정보 조회 가능
- [ ] 미사용 상속 쓰기 URL 차단
- [ ] CSRF: 메서드 미지정
- [ ] XSS: 목록·상세 c:out, 결과 폼 반영 시 clearXSS(CpccResultRegist.jsp:L264-265)

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | cpcc/plan 패키지에 배치·스케줄 없음 | - | - | - | blueit/cpms/src/main/java/com/tyli/cpms/cpcc/plan/ 전수 확인 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 그룹웨어 문서 참조 | TB_COCM_GWDOC (공통 테이블) | 조회 | DB 조인 | 관련문서 목록·문서번호 검색 | 실시간 | 유지 (실사용 여부 확인) | CpccPlanMapper.xml:L49-59, L156-166 |
| 결재·알림 | - | - | - | 해당 없음 (TrsmUtil·sanctnAfterCall·결재 include 없음. 상속 comSanctn 호출은 무동작) | - | 결재 호출 제거 | GenericServiceImpl.java:L113-118 |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 예외 로그 | StringUtil.exceptionMsg 후 삼킴 | 공통 예외 처리 |

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드·패키징·배포 | 공통 기준선 | 공통 결정 따름 | 전용 설정 없음 |

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 목록 조회(행마다 결과 건수 서브쿼리 2개) | AS-IS 이하 | 실행계획 비교 |
| NF-002 | 정합성 | 계획 ID 동시 채번 충돌 없음 | 0건 | 동시 등록 테스트 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 계획 서비스(수정·삭제 조건, 관련문서 갱신), 일수 계산 | 주요 분기 |
| API 비교 테스트 | 목록(연도 기본값), 팝업 목록(CPW_015_002 고정, 10건), 상세(ajaxView 필드) | 데이터 일치 |
| 통합 테스트 | CPW_010101 확정 → CPW_010102 계획 선택·결과 등록 → CPW_010103/010104 계획조회 팝업 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 완료 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 계획 목록·상세 API를 메뉴 공통으로 설계한다. CPW_010102 선택 팝업은 같은 목록 API에 status=CPW_015_002 조건으로, ajaxView·popup/view(CPW_010102·010103·010104)는 같은 상세 API로 처리한다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 상세 API 응답에 결과 폼이 쓰는 필드(planId, planYm, planKndCdId, planBgnde, planEndde, planNmpr, planSj)를 유지한다 | 공유 현황 | TC-WEB-002 | |
| REQ-WEB-003 | 화면 미사용 상속 URL(SQL 없는 save·updateSttus·duplchk 포함)을 제공하지 않는다 | 6.2, 7.1 | TC-WEB-003 | |
| REQ-WEB-004 | @SessionAttributes 의존을 없애고 수정 요청에 planId를 명시적으로 받는다 | 2.2 | TC-WEB-004 | |
| REQ-SEC-001 | 선택 팝업·상세 API를 SECU_AT 보호 대상으로 바꾸고 CPW_010101·010102·010103·010104 메뉴 권한에 허용한다 (popup/view.do 미등록 보완) | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 수정·삭제는 서버에서 "작성 상태 && 결과 0건 && 작성자 본인"일 때만 허용한다 | 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 등록·수정자 ID를 인증 사용자로 저장한다 | 7.3, 8.1 | TC-SEC-003 | |
| REQ-DAT-001 | CpccPlanMapper.xml SQL 8개를 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 계획 ID를 DB 시퀀스로 채번하고 'CPI_' 형식을 유지한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 관련문서 매핑은 요청에 문서 목록이 있을 때만 갱신한다 (현재 수정 시 전체 삭제 결함 해소) 또는 기능 사용 여부를 확정해 제거한다 | 6.2 | TC-DAT-003 | |
| REQ-DAT-004 | 상세 조회의 상태명(PLAN_STTUS_CD_NM)이 DTO에 매핑되게 한다 (VO 필드 오타 planSttuCdNm 정리) | 6.2 | TC-DAT-004 | |
| REQ-DAT-005 | 점검일수를 서버에서 기간으로 계산한다 | 6.4 | TC-DAT-005 | |
| REQ-EGV-001 | Generic 상속, EgovMap, egov @Mapper, BaseException 의존을 제거한다 | 5.1 | TC-EGV-001 | |
| REQ-EGV-002 | CpccPlanVO에 있는 결과 전용 필드(chckUser*, chckDept*)를 결과 DTO로 옮기고 상속을 끊는다 | 공유 현황, 15.1 | TC-EGV-002 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 ①** 상태값 CPW_015_002가 결과 메뉴와의 연결고리: 선택 팝업이 확정 계획만 조회(Controller 하드코딩). 계획 메뉴에서 상태 코드·확정 규칙을 바꾸면 CPW_010102에서 계획을 고를 수 없음 | 상 | 중 | 상태 조건을 API 파라미터로 명시, 회귀 테스트 | |
| RSK-002 | **공유로 인한 변경 영향 ②** CpccResultVO가 CpccPlanVO를 상속하고 결과 전용 배열 필드가 계획 VO에 있음. 계획 VO 필드를 정리하면 결과 저장(CpccResultServiceImpl)이 깨짐 | 상 | 중 | REQ-EGV-002 | |
| RSK-003 | **공유로 인한 변경 영향 ③** ajaxView 응답 필드명(vo.planNmpr 등)을 결과 등록 화면이 그대로 씀. 계획 상세 응답 구조를 바꾸면 결과 등록 값 자동 채움이 깨짐 | 중 | 중 | REQ-WEB-002 | |
| RSK-004 | **공유로 인한 변경 영향 ④** popup/view.do를 매핑서에 없는 CPW_010103·CPW_010104(6개 화면)도 호출. 계획 메뉴 기준으로 권한·URL을 바꾸면 조치요구·사후관리의 계획조회가 막힘 | 중 | 중 | REQ-SEC-001, 매핑서 보완 | |
| RSK-005 | **공유로 인한 변경 영향 ⑤** 결과가 연결된 계획도 서버에서 삭제 가능 → CPW_010102~010104 결과·조치 데이터가 없는 계획을 참조 | 상 | 하 | REQ-SEC-002 | |
| RSK-006 | 등록 폼에 planId가 없어 세션 VO에 의존. 다른 탭에서 다른 계획을 열면 세션 VO가 바뀌어 엉뚱한 계획이 수정될 수 있음 | 중 | 중 | REQ-WEB-004 | |
| RSK-007 | 수정 시 관련문서 매핑 전체 삭제 | 하 | 상 | REQ-DAT-003 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전자정부 표준프레임워크 유지 의무 여부 | 5.3 | 발주 기관 | | 미결 | |
| 2 | 관련문서(그룹웨어 문서) 매핑 기능의 실사용 여부 | 6.2, 10 | 업무 담당 | | 미결 | |
| 3 | 매핑서 3장에 CPW_010103·CPW_010104 사용(popup/view.do) 추가 여부 | 공유 현황 | 매핑서 작성자 | | 미결 | |
| 4 | SECU_AT='N' 자원·미등록 URL의 egov-security 실제 동작(비로그인 접근 가능 여부) | 8.1 | 운영팀 | | 미결 | |
| 5 | 확정 계획 수정 불가·작성자 본인만 수정 규칙을 서버 규칙으로 확정할지 | 8.1 | 업무 담당 | | 미결 | |
| 6 | 계획 프로그램 4종 공통화 범위 (15.3) | 5.3 | 아키텍트 | | 미결 | |

### 15.3 계획 프로그램 공통화 판단 근거

CpcaPlan_pgm_request.md(다른 에이전트 작성)·CprsPlan·CpauPlan과 비교했습니다.

| 비교 항목 | Cpca/Cprs/Cpau 계획 | CpccPlan | 공통화 영향 |
|---|---|---|---|
| 테이블 컬럼 | PLAN_YM·BGNDE·ENDDE·SJ·CN·UNITY_ID·**SANCTN_ID·STTUS_CD_ID** | SANCTN_ID 없음, **PLAN_STTUS_CD_ID**, PLAN_KND_CD_ID·DAYCNT·NMPR 추가 | 공통 DTO에 맞지 않음 |
| 상태 코드 | CPW_202 / COM_024 (3~6단계) | CPW_015 (2단계) | 상태 전략 별도 |
| 확정 후처리 | 알림(CPW_213/226/230), Cprs는 결재 | 없음 | 후처리 없음 |
| 하위 데이터 생성 | 항목·부서·수행부서 스냅샷 | 없음(관련문서 매핑만) | 템플릿 메서드 대상 아님 |
| 검토 메뉴 AJAX(기간 연장·보고완료) | 있음 | 없음 | - |
| 선택 팝업 | 있음 | 있음 (ajaxView로 값 전달 방식 차이) | 목록 API 규약만 통일 가능 |
| 수정 제한 | 상태(getCalBtn) | 상태 + 결과 건수 + 작성자 | 규칙 다름 |

판단: CpccPlan은 다른 계획 3종과 테이블 구조·상태·후처리가 달라 **공통 베이스 클래스 대상에서 제외**하고, URL·응답 규약(/api/cpcc/plans, status 조회 조건, 상세 응답 형식)만 다른 계획 API와 맞추는 것을 권장합니다. 억지로 공통화하면 결과(CpccResult) 쪽 상속 구조까지 다시 짜야 해서 회귀 범위만 커집니다.

## 부록 A. 전환 매핑 (이 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| CpccPlanController extends GenericController | CpccPlanController (@RestController, /api/cpcc/plans) |
| popup/list.do + ajaxView.do (CPW_010102용) | GET /api/cpcc/plans?status=CPW_015_002, GET /api/cpcc/plans/{id} |
| popup/view.do (CPW_010102~010104) | GET /api/cpcc/plans/{id} |
| CpccPlanServiceImpl extends GenericServiceImpl | CpccPlanService (@Service, @Transactional) |
| CpccPlanVO 상속(CpccResultVO) | 계획 DTO / 결과 DTO 분리 |
| @SessionAttributes 세션 VO | 경로 변수 planId |

## 부록 B. 소스 분석 체크리스트 (이 프로그램 결과)

- [x] extends GenericController / GenericServiceImpl / GenericMapper
- [x] EgovMap, BaseException, EgovBizException, egov @Mapper
- [x] import javax.servlet
- [x] `${` 0건
- [x] Oracle 종속: SUBSTR(…,0,…), NVL, SYSDATE, TO_CHAR/TO_DATE
- [x] 배치 0건 / 알림 0건 / 결재 0건
- [x] 타 메뉴 팝업 호출·VO 상속 확인

## 부록 C. 전환 작업 단계 (이 프로그램)

1. 계획 DTO 분리(결과 필드 이동), Mapper 이관, 채번 변경
2. 계획 서비스(서버 수정·삭제 조건, 관련문서 갱신 규칙, 일수 계산) 작성
3. 공통 목록·상세 API + 메뉴별 권한(CPW_010101~010104)
4. CpccResult 등 호출 화면 의존 수정, 회귀·비교 테스트
