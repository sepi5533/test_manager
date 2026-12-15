# [OathSttus] 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 87 | CPW_070503 | 준법활동 관리(관리부서) > 서약서 관리 > 서약서 제출 현황 | /cobz/oathsttus/list.do | 첨부파일 | 진입: OathSttusController / OathSttusService └ OathSttusServiceImpl / OathSttusMapper + OathPlanFormService └ OathPlanFormServiceImpl / OathPlanFormMapper + OathPlanUserService └ OathPlanUserServiceImpl / OathPlanUserMapper |
| (외부 호출처) | CPW_070603 | 준법활동 관리 > 설문 관리 > 설문 현황 (QustnrSttusView) | /cobz/oathsttus/ajaxTrsmSend.do | 알림 | QustnrSttusView.jsp가 본 Controller의 알림 URL을 호출 (8.1, 15 참조) |

출처: 메뉴 blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L145, 외부 호출 blueit/cpms/WebContent/WEB-INF/jsp/cobz/qustnr/QustnrSttusView.jsp:L406, 설문현황 메뉴 INSERT_CPSOL_MENU.sql:L150

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] (ENV, LIB, CFG, EGV, DAT, WEB, SEC, BAT, INT, LOG, BLD, NF) |
| 출처 | `blueit/cpms/상대경로:L라인`. 추측은 "확인 필요" |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상 · 중 · 하 |

---

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 서약서 관리 > 서약서 제출 현황 (CPW_070503) / 프로그램: OathSttusController, OathSttusService(Impl), OathSttusMapper, (공유) OathPlanFormService/Mapper, OathPlanUserService/Mapper |
| AS-IS 프레임워크 | eGovFrame 2.x~3.x 계열, Spring 3.2 XML, Java 1.8 |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring 7.x / Java 21 (버전 작성 시점 확인 필요) |
| 프론트엔드 연계 | OathSttusList/View/PopupView.jsp, OathStatsList.jsp → React |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | 제출현황 목록(제출중/완료 계획), 계획별 대상자 제출 현황(대상구분 5종), 엑셀 다운로드, 제출 서약서 보기 팝업, 통계 팝업, 제출기간 연장/제출 종료, 독촉 알림, 제외 사유 입력/삭제 |
| 제외 범위 | 계획 등록·결재(OathPlan 문서), 사용자 서약서 제출(OathPrstn*), 공통 파일/알림 |
| 전환 원칙 | 조회 SQL(대상구분별 5+5종) 결과 유지, GenericController 상속 제거 |
| 전제 조건 | DB 스키마 변경 없음 (TB_COBZ_OATH_PLAN_PRSENTR, TB_COBZ_OATH_PLAN_ITEM_RESULT 등) |
| 제약 사항 | 설문현황(QustnrSttus) 화면의 본 Controller 호출 정리 필요 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 제출자(PRSENTR) | TB_COBZ_OATH_PLAN_PRSENTR. SUBMIT_AT: Y 제출 / E 제외(사유 입력) / NULL·N 미제출 |
| 제외 사유(PRVONSH) | 관리자가 미제출자에 대해 입력하는 사유 → SUBMIT_AT='E' |
| 제출중/완료 | 계획 업무상태 COM_024_005 / COM_024_006 (INSERT_COMSOL_CODE.sql:L213-214) |
| 대상구분 | COM_908_001 전사 / 002 대상부서 / 003 대상자 / 004 직급 / 005 업무담당자 (INSERT_COMSOL_CODE.sql:L324-328) |

---

## 2. AS-IS 시스템 현황 (공통 기준선 요약)

### 2.1 기술 스택 비교

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 | 변경 | 공통 |
| 서블릿 API | javax.servlet | jakarta.servlet | 변경 | OathSttusController.java:L7-9 |
| 퍼시스턴스 | MyBatis + mybatis-paginator | mybatis-spring-boot-starter | 변경 | |
| 엑셀 | Apache POI XSSFWorkbook(ExcelUtil) | POI 최신 + SXSSF | 변경 | ExcelUtil.java:L164-200 |
| 알림 | TrsmUtil(Thread) | 비동기 이벤트/메일 | 대체 | OathSttusController.java:L142-144 |
| 뷰 | JSP + Tiles + jsonView | REST + React | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성

| 항목 | 내용 |
|---|---|
| 세션 방식 | WAS 세션, @SessionAttributes(types=OathSttusVO.class) (OathSttusController.java:L31) |
| 기타 | 공통 기준선 참조 |

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cobz.oath (OathSttus*) | 서약서 제출 현황 | 5 (Controller, Service, ServiceImpl, Mapper, VO) | 본 문서 |
| com.tyli.cpms.cobz.oath (OathPlanForm*, OathPlanUser*) | 계획 양식/대상자 (공유) | 6 | OathPlan 문서에서 상세 |

### 2.4 소스 규모 (본 프로그램)

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 5 (+공유 6) | OathSttusController(241줄), OathSttusService(34), OathSttusServiceImpl(98), OathSttusMapper(37), OathSttusVO(78, extends OathPlanVO) |
| Controller 수 / URL 수 | 1 / 실사용 12 (상속 노출 포함 28) | 7.1 |
| SQL Mapper XML / SQL 문 수 | 1 / 17 (+공유 OathPlanFormMapper.list 1) | 838줄 |
| JSP 수 | 4 | OathSttusList, OathSttusView, OathSttusPopupView, OathStatsList |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록 (본 프로그램 직접 사용분)

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte | 확인 필요 | BaseException, EgovBizException, @Mapper, EgovMap | 자체 예외/DTO | - | 대체 | OathSttusController.java:L26-27, OathSttusMapper.java:L8,L10 |
| 2 | com.github.miemiedev:mybatis-paginator | 확인 필요 | PageBounds 페이징 (Service/Mapper 시그니처에 직접 노출) | Pageable/offset-limit | - | 대체 | OathSttusService.java:L5, L12-30, OathSttusMapper.java:L5, L13-31 |
| 3 | org.apache.poi (XSSF) | 확인 필요 | 엑셀 다운로드 | POI 최신 SXSSF | - | 변경 | ExcelUtil.java:L50-54, L200 |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| Apache POI | 확인 필요 (WEB-INF/lib 미보유) | 구버전 CVE 가능 | 최신 POI | ExcelUtil.java |

### 3.3 사내·외부 비공개 라이브러리

| 라이브러리 (jar) | 제공처 | 용도 | 소스 보유 | Jakarta 지원 버전 | 조치 |
|---|---|---|---|---|---|
| OffsetLimitInterceptor/OracleDialect | 사내 추정 | 페이징 | N | 확인 필요 | sql-mapper-config.xml:L16-17 |

---

## 4. 설정 분석 (공통 기준선, 본 프로그램 관련분)

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | encodingFilter / HTMLTagFilter | - | *.do | Boot 기본 / XSS 정책 | web.xml:L31, L51 |
| Filter | springSecurityFilterChain | DelegatingFilterProxy | /* | SecurityFilterChain | web.xml:L101 |
| Servlet | DispatcherServlet | - | *.do | REST URL | web.xml:L81 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-transaction.xml | *Impl 포인트컷 | OathSttusServiceImpl (insertPrvonsh/update/delete) | @Transactional | 변경 | context-transaction.xml:L24-27, L37-38 |
| context-mapper.xml / sql-mapper-config.xml | MapperConfigurer, EgovMap alias, OffsetLimitInterceptor | Mapper·페이징 | @MapperScan, 페이징 교체 | 변경 | context-mapper.xml:L14-16, sql-mapper-config.xml:L11, L16-17 |
| dispatcher-servlet.xml | jsonView, Tiles(tilespopup) | ajax/팝업 응답 | REST | 변경 | dispatcher-servlet.xml:L96, L118 |

### 4.3 Properties·환경별 설정

| 파일 | 키 | 값 | 용도 | TO-BE 위치 | 비고 |
|---|---|---|---|---|---|
| (해당 없음) | - | - | 본 프로그램 직접 사용 속성 없음 | - | |

| 환경 | AS-IS 구분 방식 | TO-BE 방식 |
|---|---|---|
| 개발/검증/운영 | 공통 | application-{profile}.yml |

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<OathSttusVO, OathSttusService> | 상속 | OathSttusController.java:L32, L40-42 | list/view/update/ajaxDelete 등 URL 제공, ajaxList·exceldown·addViewReference 오버라이드 | @RestController 명시 구현 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | OathSttusServiceImpl.java:L13 | 상속 메서드 update/delete가 fileService.comFile·sanctnService.comSanctn을 자동 호출 (GenericServiceImpl.java:L123-146) | 상속 제거, 필요한 처리만 명시 | 중 |
| GenericMapper + egov @Mapper | 상속/어노테이션 | OathSttusMapper.java:L8-10 | | MyBatis @Mapper | 하 |
| PageBounds (paginator) | Service·Mapper 시그니처 | OathSttusService.java:L12-30, OathSttusMapper.java:L13-31, Controller L58-66, L208-216 | 대상자/통계 목록 페이징 | Pageable 또는 offset/limit 파라미터 | 중 |
| EgovMap | XML resultType | OathSttusMapper.xml:L4, L183, L250, L315, L380, L445, L619 등 | 목록 결과 | DTO | 중 |
| BaseException / EgovBizException | catch 후 로그/메시지 | OathSttusController.java:L70-74, L122-126, L148-152, L181-185, L225-229 | 예외 삼킴 | 업무 예외 + Advice | 중 |
| EgovMessageSource | 사용 | OathSttusController.java:L84-90, L107-108(oath.sttus.info), L128(oath.sttus.form), L138/L146(common.msg.trsm.*), L164/L179, L230(oath.sttus.stats) | 엑셀 헤더·팝업 제목·결과 메시지 | MessageSource | 하 |
| ExcelUtil(사내, POI) | 상속 필드 | OathSttusController.java:L112 | 엑셀 다운로드 | 엑셀 다운로드 컴포넌트 | 중 |
| EgovUserDetailsHelper (간접) | VO 초기화 suserId | CommonVO.java:L126 → OathSttusMapper.xml:L596, L605 (RGS_USER_ID) | 사유 입력자 | SecurityContext | 중 |
| EgovIdGnrService / PaginationInfo | 미사용 | - | - | - | - |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부파일(조회) | /file/fileList.do (FileController) | Y | 상세: 계획 첨부(unityId) 목록. 팝업: 계획 첨부(unityId2, pfileVriablNm=unityId2) + 제출자 첨부(PRSENTR.UNITY_ID) | 파일 목록/다운로드 공통 API | OathSttusView.jsp:L68-69, OathSttusPopupView.jsp:L79-81, L95-96, OathSttusMapper.xml:L530-531 |
| 첨부파일(부수 호출) | FileService.comFile | Y | update.do 시 상세 화면의 FileList.jsp hidden(fileVriablNm=unityId)이 함께 전송되어 GenericServiceImpl.update가 comFile("S") 실행 → 업로드 파일 없으면 실질 무동작이나 unityId 공란이면 신규 ID 채번 후 미저장 — 확인 필요 | 호출 제거 | FileList.jsp:L7-8, GenericServiceImpl.java:L125, FileServiceImpl.java:L80-96 |
| 결재 | SanctnService | Y | update/delete 상속 경로에서 comSanctn 호출되나 sanctnVriablNm 파라미터 없음 → 무동작 | 호출 제거 | GenericServiceImpl.java:L126, L130, L144 |
| 알림 | TrsmUtil | Y | 독촉 알림 CPW_312("서약서 제출 독촉알림", 메일 템플릿 CPW_312_001) | 알림 서비스 | OathSttusController.java:L143, INSERT_CPSOL_BASIS.sql:L242, L407 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| eGov 의존 방향 | ① ② ③ | 공통 결정 따름 | |
| 대상구분별 5종 분기 | Controller if-else 유지 / 전략 패턴 | 서비스 내부 전략(대상구분 → 쿼리) 권장 | ajaxList·exceldown·statsList 3곳 중복 (OathSttusController.java:L57-67, L94-104, L207-217) |

---

## 6. 데이터 접근 계층

### 6.1 DataSource

| 이름 | DB 종류/버전 | 연결 방식 | 풀 설정 (AS-IS) | TO-BE 설정 | 비고 |
|---|---|---|---|---|---|
| dataSource | Oracle | JNDI/dbcp | WAS | Hikari | 공통 |

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cobz/oath/OathSttusMapper.xml | MyBatis | OathSttusMapper | 17 | TO_CHAR/TO_DATE, NVL, SYSDATE, MERGE … USING DUAL, RTRIM(TO_CHAR(…,'FM9990D99')), `\|\|`, `DELETE 테이블`, WITH(CTE) | 유지(Oracle) + 대상구분 중복 SQL 정리 검토 | 상 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/oath/OathSttusMapper.xml |
| sqlmap/mappers/oracle/cobz/oath/OathPlanFormMapper.xml (공유) | MyBatis | OathPlanFormMapper | 1 (list) | NVL | OathPlan 문서 기준 | 하 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/oath/OathPlanFormMapper.xml:L4-23 |

SQL id별 상세 (경로 접두: blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cobz/oath/OathSttusMapper.xml)

| SQL id | 종류 | 대상 테이블 | 호출 위치 | Oracle 종속 문법 | 비고 | 출처 |
|---|---|---|---|---|---|---|
| list | select(EgovMap) | TB_COBZ_OATH_PLAN, _PLAN_FORM, _PLAN_DEPT, _PLAN_USER, _PLAN_CLSF, _PLAN_JOB_CHRG, TB_COBZ_JOBCHRG(_USER), TB_COSY_PSN_USER_HIST, _PLAN_PRSENTR, TB_COSY_CODE, TB_COSY_PSN_USER | GenericController.list/search | TO_CHAR(TO_DATE()) L11-12, L67, L93, L96, `\|\|` LIKE L100-101 | 상태 COM_024_005/006 고정(L82). 대상구분별 CASE 상관 서브쿼리로 대상자수×양식수 계산(L15-64) — 성능 주의. 기간검색은 UPD_DT 기준 | L4-106 |
| view | select(OathSttusVO) | 동일 | GenericController.view, statsList | TO_CHAR(TO_DATE()) L115-116, NVL L172-173 | USER_CNT/SUBMIT_CNT/EXCL_CNT/FORM_CNT | L108-180 |
| allUserList | select(EgovMap, PageBounds 가능) | TB_COBZ_OATH_PLAN, TB_COSY_PSN_USER_HIST, _PLAN_FORM, TB_COBZ_OATH_FORM_HIST, _PLAN_PRSENTR | ajaxList/exceldown (COM_908_001) | TO_CHAR L195, `\|\|` LIKE | 제출기간과 이력 기간 겹침으로 대상 산정. submitAt=N이면 `E.SUBMIT_AT IS NULL` | L183-247 |
| deptUserList | select | + _PLAN_DEPT | COM_908_002 | TO_CHAR L263 | | L250-312 |
| userList | select | + _PLAN_USER | COM_908_003 | TO_CHAR L333 | | L315-377 |
| clsfUserList | select | + _PLAN_CLSF | COM_908_004 | TO_CHAR L390 | | L380-442 |
| jobChrgUserList | select | + _PLAN_JOB_CHRG, TB_COBZ_JOBCHRG, _JOBCHRG_USER | COM_908_005 | TO_CHAR L457 | | L445-510 |
| selectFormResult | select(OathSttusVO) | _PLAN, _PLAN_FORM, TB_COBZ_OATH_FORM_HIST, _PLAN_PRSENTR, TB_COSY_PSN_USER_HIST | popupView | TO_CHAR+`\|\|` '년/월/일' L528, NVL L532 | 날짜를 한글 문자열로 SQL에서 조립 → TO-BE는 프론트 포맷 | L513-549 |
| formItemResultList | select(OathSttusVO) | TB_COBZ_OATH_FORM_ITEM_HIST, TB_COBZ_OATH_PLAN_ITEM_RESULT | popupView | - | LEFT JOIN이지만 WHERE B.* 조건으로 사실상 INNER | L552-569 |
| update | update | TB_COBZ_OATH_PLAN | GenericController.update(/update.do) → GenericServiceImpl.update | - | srchPage='end'→STTUS_CD_ID='COM_024_006', 'delay'→SUBMIT_ENDDE 변경. **둘 다 아니면 `SET` 절이 비어 SQL 오류** | L572-581 |
| insertPrvonsh | merge | TB_COBZ_OATH_PLAN_PRSENTR | ajaxInsertPrvonsh | **MERGE INTO … USING DUAL** L585-586, SYSDATE L595, L605 | SUBMIT_AT='E' 강제(Controller L175). 기존 제출(Y) 행도 덮어씀 — 서버 검증 없음 | L583-607 |
| delete | delete | TB_COBZ_OATH_PLAN_PRSENTR | GenericController.ajaxDelete → GenericServiceImpl.delete | `DELETE 테이블` | 사유 공란 저장 후 행 삭제(OathSttusView.jsp:L296-307) | L609-615 |
| allUserStatsList | select | WITH PRSENTR … | statsList (COM_908_001) | NVL L646-648, RTRIM(TO_CHAR(…,'FM9990D99')) L650 | 부서·양식별 제출률 | L619-661 |
| deptUserStatsList | select | 〃 | COM_908_002 | NVL, TO_CHAR FM L690-694 | | L664-705 |
| userStatsList | select | 〃 | COM_908_003 | 〃 L729-733 | | L708-744 |
| clsfUserStatsList | select | 〃 | COM_908_004 | 〃 L773-777 | | L747-788 |
| jobChrgUserStatsList | select | 〃 | COM_908_005 | 〃 L822-826 | | L791-837 |
| (공유) OathPlanFormMapper.list | select | TB_COBZ_OATH_PLAN_FORM, TB_COBZ_OATH_FORM_HIST 등 | addViewReference(flist) | NVL | 양식 선택 콤보 | OathPlanFormMapper.xml:L4-23 |

${} 사용 위치 (SQL Injection 위험)

| 위치 | 내용 | 위험도 |
|---|---|---|
| OathSttusMapper.xml | `${` 사용 없음 (전수 검색 0건) | - |
| 동적 ORDER BY (간접) | 목록/대상자/통계 PageBounds에 sortString(요청 orderSegment/orderExpr 결합, CommonVO.java:L175-177, L225-240) 포함 → OffsetLimitInterceptor ORDER BY 생성. 소스 미보유로 이스케이프 여부 확인 필요. 특히 대상자 목록은 GROUP BY 쿼리로 정렬 컬럼 주입 시 오류/주입 가능성 | 중(확인 필요) |

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | *Impl 포인트컷 `*` REQUIRED | OathSttusServiceImpl 전 메서드 (조회 포함) | 변경 메서드만 @Transactional, 조회 readOnly | context-transaction.xml:L24-27, L37-38 |
| update(연장/종료) | GenericServiceImpl.update: comFile → getSanctnId → mapper.update → comSanctn | 단일 트랜잭션 (단일 Mapper + 공통) | 공통 호출 제거, 단일 update | GenericServiceImpl.java:L123-133 |
| 사유 공란 처리 | 화면이 ajaxInsertPrvonsh(MERGE) 성공 후 ajaxDelete를 **별도 요청**으로 호출 → 두 트랜잭션으로 분리, 두 번째 실패 시 'E' 행 잔존 | 2개 트랜잭션 | 사유 삭제를 하나의 API·트랜잭션으로 통합 | OathSttusView.jsp:L296-307 |
| 독촉 알림 | Controller에서 TrsmUtil 스레드 시작 (트랜잭션 외부) | - | 비동기 알림 서비스 | OathSttusController.java:L141-147 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 해당 없음 | 제출자 행은 (PLAN_ID, USER_ID, FORM_ID) 복합키 MERGE | TB_COBZ_OATH_PLAN_PRSENTR (PK: CREATE_TB_COSOL.sql:L2099-2103) | 유지. 단 MERGE ON 조건에 USER_BGNDE 포함(PK 외 컬럼) → 키 불일치 시 PK 중복 오류 가능 — 확인 필요 (OathSttusMapper.xml:L587-590) |

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

공통: `@RequestMapping("/cobz/oathsttus/*")`, `@SessionAttributes(types=OathSttusVO.class)` (OathSttusController.java:L29-31). 뷰: `tilessub/cobz/oath//OathSttus{List|View}`, 팝업 `tilespopup/cobz/oath/...`.

(가) 화면에서 실제 호출되는 URL

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| OathSttusController(상속) | /cobz/oathsttus/list.do | GET/POST | String(뷰) | OathSttusList.jsp, list(제출중/완료 계획) | 메뉴 진입 | GET /api/oath/submissions/plans?page&size&sttusCdId&srchTargetSe&srchBgnde&srchEndde&srchTy&srchWrd | 변경 | GenericController.java:L143-164 |
| OathSttusController(상속) | /cobz/oathsttus/search.do | GET/POST | String(뷰) | 동일 | OathSttusList.jsp:L51, OathSttusView.jsp:L78 | (통합) | 변경 | GenericController.java:L143 |
| OathSttusController(상속+addViewReference) | /cobz/oathsttus/view.do | GET/POST | String(뷰) | OathSttusView.jsp, oathSttusVO(대상자수/제출수/제외수), flist(양식) | OathSttusList.jsp:L106 | GET /api/oath/submissions/plans/{planId} | 변경 | GenericController.java:L203-218, OathSttusController.java:L44-49 |
| OathSttusController(오버라이드) | /cobz/oathsttus/ajaxList.do | POST | ModelAndView(jsonView) | {list, oathSttusVO.pageTotalCnt}. targetSe별 5종 쿼리 | OathSttusView.jsp:L325 | GET /api/oath/submissions/plans/{planId}/targets?formId&submitAt&srchTy&srchWrd&page&size | 변경 | OathSttusController.java:L52-76 |
| OathSttusController(오버라이드) | /cobz/oathsttus/exceldown.do | POST(form submit) | void(Response 직접 출력) | xlsx (시트명/파일명 oath.sttus.info, 컬럼 7개) | OathSttusView.jsp:L79 | GET /api/oath/submissions/plans/{planId}/targets/excel | 변경 | OathSttusController.java:L79-113 |
| OathSttusController(추가) | /cobz/oathsttus/popupView.do | POST | String(뷰) | tilespopup/cobz/oath/OathSttusPopupView: 제출 서약서(양식이력본+항목별 확인여부+첨부) | OathSttusView.jsp:L405 | GET /api/oath/submissions/plans/{planId}/forms/{formId}/users/{userId}?histBgndt= | 변경 | OathSttusController.java:L116-130 |
| OathSttusController(추가) | /cobz/oathsttus/stats/list.do | POST | String(뷰) | tilespopup/cobz/oath/OathStatsList, list(부서·양식별 제출률), tvo(계획 요약) | OathSttusView.jsp:L419 | GET /api/oath/submissions/plans/{planId}/stats?page&size | 변경 | OathSttusController.java:L191-232 |
| OathSttusController(추가) | /cobz/oathsttus/stats/search.do | POST | String(뷰) | 동일(검색조건 유지) | OathStatsList.jsp 내부 페이징 — 확인 필요 | (통합) | 변경 | OathSttusController.java:L191 |
| OathSttusController(상속) | /cobz/oathsttus/update.do | POST | ModelAndView(RedirectView) | srchPage=delay(제출기간 연장)/end(제출 종료) → /cobz/oathsttus/view.do 리다이렉트 + Flash | OathSttusView.jsp:L216-219, L222-227 | PATCH /api/oath/submissions/plans/{planId}/period (submitEndde) / POST /api/oath/submissions/plans/{planId}/close | 변경 | GenericController.java:L343-367, OathSttusMapper.xml:L572-581 |
| OathSttusController(추가) | /cobz/oathsttus/ajaxTrsmSend.do | POST | ModelAndView(jsonView) | {resultCd, message}. userIdArr 대상 CPW_312 독촉 알림 | OathSttusView.jsp:L246, (외부) QustnrSttusView.jsp:L406 | POST /api/oath/submissions/plans/{planId}/reminders (body: userIds[]) | 변경 | OathSttusController.java:L133-156 |
| OathSttusController(추가) | /cobz/oathsttus/ajaxInsertPrvonsh.do | POST | ModelAndView(jsonView) | 제외 사유 MERGE(SUBMIT_AT='E') | OathSttusView.jsp:L303, L312 | PUT /api/oath/submissions/plans/{planId}/forms/{formId}/users/{userId}/exclusion | 변경 | OathSttusController.java:L159-189 |
| OathSttusController(상속) | /cobz/oathsttus/ajaxDelete.do | POST | ModelAndView(jsonView) | 제출자 행 삭제(사유 공란 시) | OathSttusView.jsp:L306 | DELETE …/exclusion (위 API와 통합) | 변경 | GenericController.java:L669-687, OathSttusMapper.xml:L609-615 |

(나) 상속으로 노출되지만 미사용 URL (TO-BE 제거)

| URL | 문제 | 출처 |
|---|---|---|
| regist.do, modify.do, insert.do, ajaxInsert.do | 화면 없음 (RSC에는 regist/modify/insert 등록됨, INSERT_CPSOL_MENU.sql:L1623-1625). insert는 XML에 없음 → 오류 | GenericController.java:L228-332 |
| delete.do | PRSENTR 행 삭제 가능 (RSC 등록 CPW_070503_08) — 화면 미사용 | INSERT_CPSOL_MENU.sql:L1627 |
| save/ajaxSave, updateSttus/ajaxUpdateSttus, ajaxDuplChk | XML에 없음 → 오류 | GenericServiceImpl.java:L91, L101, L137 |
| ajaxUpdate.do | 계획 상태/종료일 변경 가능(update SQL) | GenericController.java:L607 |
| listAll/searchAll/ajaxListAll/ajaxView, exceldownJxls/exceldownJsp | 미사용 | GenericController.java:L174, L494, L515, L710, L739 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cobz/oathsttus/{동작}.do | /api/oath/submissions/plans/{planId}/... |
| 요청 파라미터 | OathSttusVO(OathPlanVO 상속, 필드 다수) + srchPage 플래그로 동작 분기 | 동작별 DTO (연장/종료 분리) |
| 응답 형식 | Tiles/jsonView/엑셀 직접 출력 | JSON / 파일 스트림 |
| 페이징 | PageBounds | page/size |
| 날짜 형식 | SQL에서 'YYYY년 MM월 DD일' 조립 (L528) | ISO-8601, 프론트 포맷 |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| AnnotationCommandArrayArgumentResolver | ArgumentResolver | userIdArr 배열 바인딩 | *.do | JSON 배열 | dispatcher-servlet.xml:L32 |
| @InitBinder(DISALLOWED_FIELDS 빈 배열) | Binder | 전 필드 바인딩 | /cobz/oathsttus/* | DTO 분리 | OathSttusController.java:L234-239 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| 조회 예외 삼킴(빈 목록 반환) | OathSttusController.java:L70-74, L122-126, L225-229 | 오류 응답 |
| ajaxTrsmSend: userIdArr null이면 NPE → catch(Exception)로 실패 메시지 | OathSttusController.java:L141, L150-151 | 입력 검증(@NotEmpty) |
| exceldown: 대상구분 불일치 시 list=null로 엑셀 생성 | OathSttusController.java:L93-109 | 400 응답 |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 엑셀 다운로드 | ExcelUtil.excelDownload(XSSFWorkbook, 메모리 전체 적재). CELL_MAP_KEY 7개(userDeptNm, userNm, userCd, formSj, submitAt, submitDt, prvonsh). **헤더 2·3열이 모두 `oath.plan.user` (사번 컬럼 라벨 중복 결함 의심)**. 페이징 없이 전체 조회 | 행 수 제한 없음 | SXSSF 스트리밍, 헤더 라벨 정정, submitAt 코드값(Y/E/null) 표시명 변환 | OathSttusController.java:L79-113 (L85-86), ExcelUtil.java:L164-200 |
| 첨부 조회 | /file/fileList.do include (계획 첨부, 제출자 첨부) | - | 파일 공통 API | OathSttusView.jsp:L68-69, OathSttusPopupView.jsp:L79-96 |
| 업로드 | 없음 (update.do 시 부수적 comFile 호출만 — 5.2) | - | 제거 | |

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 세션 속성 | @SessionAttributes(OathSttusVO) 제거 |
| CSRF | 연장/종료/알림/사유 API 적용 |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 리소스 | CPW_070503_01~11: list, search, view, regist, modify, insert, update, delete, ajaxList, ajaxTrsmSend, exceldown | API 권한 매핑 이관 | INSERT_CPSOL_MENU.sql:L1620-1630, MENU_RSC L3048-3058 |
| 미등록 리소스 | popupView.do, stats/list.do, stats/search.do, ajaxInsertPrvonsh.do, ajaxDelete.do → egov-security 미매칭 URL 정책 **확인 필요**. 데이터 변경 URL(ajaxInsertPrvonsh, ajaxDelete)이 권한 미등록 | 모든 API를 제출현황 권한으로 보호 | 동 SQL 검색 결과 |
| 외부 화면 호출 | 설문현황(QustnrSttusView.jsp:L406)이 `/cobz/oathsttus/ajaxTrsmSend.do` 호출 → 서약서 독촉 알림(CPW_312) 발송. QustnrSttusController에는 자체 `/cobz/qustnrsttus/ajaxTrsmSend.do`(CPW_314)가 있고 RSC도 등록(CPW_070603_06) → **설문 화면의 잘못된 URL 호출(결함 의심)**, 설문현황 권한만 가진 사용자는 CPW_070503_10 권한 부재로 거부될 수 있음 | 설문 화면은 설문 알림 API로 정정, 본 API는 서약서 전용 | QustnrSttusController.java:L101-113, INSERT_CPSOL_MENU.sql:L1671 |
| 세션 사용자 | CommonVO suserId (EgovUserDetailsHelper) → PRSENTR.RGS_USER_ID | SecurityContext | CommonVO.java:L126, OathSttusMapper.xml:L596, L605 |
| 대상자 검증 | 알림·사유 입력 시 대상 userId가 해당 계획 대상자인지 서버 검증 없음 | 계획 대상자 검증 추가 | OathSttusController.java:L141-144, L168-176 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건. 정렬 파라미터 경로 확인 필요 (6.2)
- [ ] 권한 미등록 변경 API(ajaxInsertPrvonsh, ajaxDelete) 보호
- [ ] Mass Assignment: suserId 위조 가능 (DISALLOWED_FIELDS 빈 배열)
- [ ] 제출 완료(Y) 행을 사유 입력으로 'E' 덮어쓰기/삭제 가능 → 서버 상태 검증 (OathSttusMapper.xml:L591-596)
- [ ] XSS: 대상자 목록에서 prvonsh를 문자열 결합으로 HTML 삽입 (OathSttusView.jsp:L375) — 이스케이프 처리 확인 필요
- [ ] 알림 남용: userIdArr 임의 지정으로 임의 사용자에게 메일 발송 가능

---

## 9. 배치·스케줄러 (알림)

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 서약서 제출 독촉 알림 | 수동(관리자 버튼) → TrsmUtil 스레드, 알림종류 CPW_312 (메일 템플릿 CPW_312_001 "[알림]서약서 제출[독촉] 안내") | 수동 | 선택 대상자에게 메일 | TB_COSY_TRSM_* (발송로그) | 스레드 내 로그만 | 비동기 알림 서비스, 발송 이력 | OathSttusController.java:L133-156, INSERT_CPSOL_BASIS.sql:L242, L407 |
| 자동 독촉/자동 종료 | 해당 없음 (제출기간 만료 시 자동 종료·자동 독촉 스케줄 없음, 종료는 수동 update srchPage=end) | - | - | - | - | 필요 시 신규 요구로 검토 | spring/*.xml, config/*.xml quartz/@Scheduled 검색 결과 없음 |

---

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 독촉 알림 메일 | 메일 서버 | 송신 | SMTP (TrsmEmail via TrsmUtil) | TrsmUtil.setTrsm("CPW_312", "", userIdArr).start() | 수동 | Spring Mail + @Async | TrsmUtil.java:L92-94, L303-309 |

---

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 예외 처리 | 조회·저장 예외 삼킴(StringUtil.exceptionMsg) | 표준 오류 응답 |
| 알림 실패 | 스레드 내부 로그 | 발송 이력·재시도 |
| 개인정보 | 대상자 성명·부서·사번 엑셀 다운로드 — 다운로드 이력 기록 없음 (확인 필요) | 개인정보 다운로드 사유/이력 기록 검토 |

---

## 12. 빌드·배포·운영 환경

| 항목 | AS-IS | TO-BE 방안 | 비고 |
|---|---|---|---|
| 빌드/패키징/실행 | 공통 기준선 | 공통 결정 | 공통 |

---

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 제출현황 목록(대상구분별 상관 서브쿼리) 응답시간 | AS-IS 이하 | 부하 테스트, 실행계획 점검 |
| NF-002 | 성능 | 전사 대상 엑셀 다운로드 메모리 | OOM 없음 | SXSSF 대용량 테스트 |
| NF-003 | 정합성 | 대상구분 5종 대상자수/제출수/제출률이 AS-IS와 동일 | 100% | SQL 결과 비교 |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | 대상구분 5종 × (목록, 대상자, 통계) 쿼리, insertPrvonsh MERGE, update(delay/end) | 결과 일치 |
| API 비교 | AS-IS ajaxList/stats/list와 TO-BE 응답 비교 | 일치 |
| SQL 결과 비교 | 17개 SQL | 100% |
| 통합 테스트 | 결재완료 계획 → 제출현황 노출 → 독촉 → 사유 입력/삭제 → 연장 → 종료 | 시나리오 통과 |
| 보안 점검 | 8.2 | 조치 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-ENV-001 | OathSttus* 의 javax.* 를 jakarta.* 로 전환한다 | 2.1 | TC-ENV-001 | |
| REQ-LIB-001 | Service/Mapper 시그니처의 PageBounds 의존을 제거하고 대체 페이징으로 총건수가 AS-IS와 같아야 한다 | 3.1, 5.1 | TC-LIB-001 | |
| REQ-LIB-002 | 엑셀 다운로드를 최신 POI SXSSF 스트리밍으로 전환한다 | 3.1, 7.5 | TC-LIB-002 | |
| REQ-EGV-001 | OathSttusController의 GenericController 상속을 제거하고 실사용 12개 URL 기능만 REST API로 구현한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | OathSttusServiceImpl의 GenericServiceImpl 상속과 update/delete 시 불필요한 첨부·결재 공통 호출을 제거한다 | 5.1, 5.2 | TC-EGV-002 | |
| REQ-EGV-003 | EgovMap·eGov @Mapper·BaseException/EgovBizException·EgovMessageSource를 DTO·MyBatis @Mapper·업무 예외·MessageSource로 전환한다 | 5.1 | TC-EGV-003 | |
| REQ-DAT-001 | OathSttusMapper 17개 SQL(+공유 OathPlanFormMapper.list)을 이관하고 대상구분 5종 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | update SQL의 srchPage 분기를 연장/종료 개별 SQL로 분리해 SET 절 누락 오류를 없앤다 | 6.2 | TC-DAT-002 | |
| REQ-DAT-003 | 제외 사유 입력(MERGE)과 사유 삭제를 하나의 API·트랜잭션으로 처리한다 | 6.3 | TC-DAT-003 | |
| REQ-DAT-004 | MERGE ON 조건(USER_BGNDE 포함)과 PK(PLAN_ID, USER_ID, FORM_ID) 불일치 여부를 확인하고 정렬한다 | 6.4 | TC-DAT-004 | |
| REQ-DAT-005 | 대상구분별 중복 쿼리(목록·엑셀·통계 3곳 분기)를 서비스 전략으로 통합한다 | 5.3 | TC-DAT-005 | |
| REQ-DAT-006 | 제출일 한글 포맷 조립(SQL) 대신 날짜 값을 반환하고 프론트에서 포맷한다 | 6.2, 7.2 | TC-DAT-006 | |
| REQ-WEB-001 | 제출현황 계획 목록 API는 제출중/완료(COM_024_005/006) 계획만 조건·페이징과 함께 제공한다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 계획 상세 API는 대상자수·제출수·제외수·양식 목록을 반환한다 | 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 대상자 제출 현황 API는 대상구분에 따라 5종 조회를 수행하고 양식·제출여부(Y/E/미제출)·성명/부서 검색을 지원한다 | 7.1 | TC-WEB-003 | |
| REQ-WEB-004 | 제출 서약서 보기 API는 양식 이력본, 항목별 확인여부, 계획·제출자 첨부 정보를 반환한다 | 7.1 | TC-WEB-004 | |
| REQ-WEB-005 | 통계 API는 부서·양식별 대상자수/제출/제외/미제출/제출률을 반환한다 (제외자를 모수에서 제외하는 AS-IS 산식 유지) | 7.1, 6.2 | TC-WEB-005 | |
| REQ-WEB-006 | 제출기간 연장 API와 제출 종료 API를 분리 제공하고 제출중(COM_024_005) 상태에서만 허용한다 | 7.1 | TC-WEB-006 | |
| REQ-WEB-007 | 엑셀 다운로드 API는 대상구분별 전체 대상자를 출력하고 헤더 라벨 중복(사번 컬럼)을 정정한다 | 7.5 | TC-WEB-007 | |
| REQ-WEB-008 | 상속된 미사용 URL(regist, modify, insert, delete, ajaxUpdate, save 등)을 TO-BE에 만들지 않는다 | 7.1(나) | TC-WEB-008 | |
| REQ-SEC-001 | CPW_070503_01~11 권한을 이관하고 미등록 URL(popupView, stats, ajaxInsertPrvonsh, ajaxDelete)도 제출현황 권한으로 보호한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 독촉 알림·사유 입력 대상 userId가 해당 계획 대상자인지 서버에서 검증한다 | 8.1, 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | 제출 완료(Y) 건은 사유 입력·삭제로 변경되지 않도록 서버에서 차단한다 | 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | 등록자 ID는 인증 정보에서 서버가 주입하고 @SessionAttributes를 제거한다 | 8.1, 7.6 | TC-SEC-004 | |
| REQ-SEC-005 | 설문현황 화면(QustnrSttusView)의 /cobz/oathsttus/ajaxTrsmSend.do 호출을 설문 알림 API(/cobz/qustnrsttus/ajaxTrsmSend.do 대응)로 정정하고 본 API는 서약서 전용으로 한다 | 8.1 | TC-SEC-005 | |
| REQ-BAT-001 | 독촉 알림(CPW_312)을 비동기 알림 서비스로 발송하고 발송 이력을 남긴다 | 9 | TC-BAT-001 | |
| REQ-INT-001 | TrsmUtil(Thread) 메일 발송을 Spring Mail + 비동기 실행기로 대체한다 | 10 | TC-INT-001 | |
| REQ-LOG-001 | 조회 예외 삼킴과 null 입력 NPE를 제거하고 입력 검증·표준 오류 응답을 적용한다 | 7.4, 11 | TC-LOG-001 | |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 대상구분별 대상자 산정 SQL(이력 기간 겹침, 업무담당자 이력)이 복잡해 TO-BE 재작성 시 수치 불일치 | 상 | 중 | SQL 원문 유지 + 결과 비교 자동화 | |
| RSK-002 | 목록 상관 서브쿼리 성능 (전사 대상 계획 다수 시) | 중 | 중 | 실행계획 점검, 집계 쿼리 개선 | |
| RSK-003 | 설문현황이 서약서 알림 API를 호출 중 → 전환 시 설문 화면 기능 변경 | 중 | 상 | 설문 문서와 동시 정정 | |
| RSK-004 | 전사 대상 엑셀 다운로드 메모리 부족 | 중 | 중 | SXSSF | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | QustnrSttusView의 /cobz/oathsttus/ajaxTrsmSend.do 호출이 의도인지(설문 알림 CPW_314 대신 서약서 독촉 CPW_312 발송) | 8.1 | 업무 담당 | | 미결 | |
| 2 | 미등록 URL(popupView, stats, ajaxInsertPrvonsh, ajaxDelete)의 egov-security 접근 정책 | 8.1 | 보안 담당 | | 미결 | |
| 3 | 엑셀 3열 헤더(oath.plan.user 중복) 정정 라벨 | 7.5 | 업무 담당 | | 미결 | |
| 4 | 목록 기간검색 기준 UPD_DT 여부 | 6.2 | 업무 담당 | | 미결 | |
| 5 | OathSttusController에 주입된 OathPlanUserService(L37-38) 미사용 — 매핑서상 연관 프로그램이나 실제 호출 없음 | 7.1 | 개발 | | 미결 | 제거 예정 |
| 6 | update.do 시 부수 comFile 호출이 첨부에 미치는 영향 | 5.2 | 개발 | | 미결 | |

---

## 부록 A. 전환 매핑표 (본 프로그램 적용분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속 /cobz/oathsttus/* | @RestController /api/oath/submissions |
| 오버라이드 ajaxList/exceldown + srchPage 분기 update | 동작별 명시 API |
| PageBounds 시그니처 | Pageable / page DTO |
| EgovMap | DTO |
| ExcelUtil(XSSF) | SXSSF 다운로드 컴포넌트 |
| TrsmUtil(Thread) CPW_312 | 비동기 알림 서비스 |
| MERGE USING DUAL | 유지(Oracle) |
| @SessionAttributes | 제거 |

## 부록 B. 소스 분석 체크리스트 (본 프로그램 결과)

| 점검 항목 | 결과 |
|---|---|
| extends EgovAbstractServiceImpl (간접) | 1건 (OathSttusServiceImpl) + 공유 2건 |
| `${` | 0건 |
| ROWNUM / DECODE / (+) / CONNECT BY | 0건 |
| MERGE USING DUAL / NVL / TO_CHAR FM 포맷 / SYSDATE / `DELETE 테이블` | 있음 |
| 엑셀(POI) | 있음 (exceldown) |
| Thread 직접 사용 | TrsmUtil.start() (OathSttusController.java:L144) |
| @Scheduled / Quartz | 없음 |

## 부록 C. 전환 작업 단계 (본 프로그램)

1. 대상구분 5종 SQL 결과 기준선 확보(운영 데이터 샘플)
2. DTO·Mapper 정리(PageBounds 제거, update 분리, 사유 처리 통합)
3. 서비스 재작성(대상구분 전략, 상태 검증, 대상자 검증)
4. REST Controller(목록/상세/대상자/엑셀/팝업/통계/연장/종료/독촉/사유)
5. 설문현황 호출 정정 협의, 권한 매핑, 비교·통합 테스트
