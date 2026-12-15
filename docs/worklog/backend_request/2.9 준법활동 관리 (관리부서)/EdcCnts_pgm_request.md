# EdcCnts 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 화면-프로그램 매핑 요약

| No | 메뉴ID | 메뉴경로 | 진입 URL | 공통기능 | 진입/호출 프로그램 |
|---|---|---|---|---|---|
| 82 | CPW_070108 | 준법활동 관리(관리부서) > 교육관리 > 교육컨텐츠 관리 | /cped/cnts/list.do | 첨부파일(업로드·조회), 공통코드(COM_034) | 진입: EdcCntsController / EdcCntsService └ EdcCntsServiceImpl / EdcCntsMapper (EdcCntsMapper.xml), VO: EdcCntsVO · 호출: EdcCntsUsrController(/cped/cntsusr/incView.do 댓글 조각, /cped/cntsusr/reply/ajaxSave.do·ajaxDelete.do — 같은 EdcCntsService 사용, 본 문서에서 함께 상세 분석) · 공통: FileController(/file/fileUpload.do, /file/fileList.do), FileService, SanctnService(GenericServiceImpl 경유) |
| (참고) | CPS_070102 | 준법활동 관리(현업) > 교육컨텐츠 조회 | /cped/cntsusr/list.do | 첨부파일(조회), 댓글 | EdcCntsUsrController — 현업 메뉴이나 서비스·SQL을 공유하므로 본 문서에 포함 |

- 메뉴 등록: blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L136 (CPW_070108), L267 (CPS_070102 '교육컨텐츠 조회', MENU_TY COM_005_003)
- 리소스 등록: CPW_070108_01~11 L1499~L1509, CPS_070102_01~04 L1511~L1514, 메뉴-리소스 매핑 L2932~L2947

---

## 0. 템플릿 사용 안내 (표기 규칙)

| 항목 | 규칙 |
|---|---|
| 요구사항 ID | REQ-[구분]-[순번] — 본 문서(EdcCnts) 범위 내 유일 |
| 출처 | `blueit/cpms/상대경로:L라인` |
| 전환 방식 | 유지 · 변경 · 대체 · 제거 · 신규 |
| 우선순위 / 난이도 | 상·중·하 |
| 확인 필요 | 소스만으로 확정 불가 → 15.2 |

---

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 준법활동 관리(관리부서) > 교육관리 > 교육컨텐츠 관리 (CPW_070108) / 프로그램: EdcCnts (EdcCntsController, EdcCntsUsrController, EdcCntsService, EdcCntsServiceImpl, EdcCntsMapper) |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열 / Spring 3.2 (공통 기준선) |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x (버전 확인 필요) |
| 프론트엔드 연계 | EdcCntsList/View/Regist.jsp, EdcCntsUsrList/UsrView.jsp, EdcCntsIncView.jsp(댓글 조각)는 React로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | EdcCntsController(26줄), EdcCntsUsrController(105), EdcCntsService(14), EdcCntsServiceImpl(37), EdcCntsMapper(17), EdcCntsVO(152), EdcCntsMapper.xml(205줄, SQL 9건), validator/cped/cnts/EdcCnts.xml, JSP 6개가 호출하는 URL |
| 제외 범위 | 첨부파일 공통(FileController/FileService), 결재 공통(SanctnService), 공통코드 태그(ct:comm) 자체 — 3.0 공통프로그램 문서 |
| 전환 원칙 | 컨텐츠 CRUD·조회이력·댓글 기능과 데이터 유지, 권한·소유자 검증은 보강 |
| 전제 조건 | DB 스키마(TB_CPED_CNTS, TB_CPED_CNTS_RPLY, TB_CPED_CNTS_IQRRSN) 변경 없음 |
| 제약 사항 | 관리부서(CPW_070108)와 현업(CPS_070102) 메뉴가 같은 서비스를 공유 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 교육컨텐츠 | TB_CPED_CNTS (유형 코드 COM_034, 제목, 내용, 첨부 UNITY_ID, 논리삭제 DEL_AT) |
| 조회이력 | TB_CPED_CNTS_IQRRSN (컨텐츠·사용자당 1건, 조회수 = 건수) |
| 댓글 | TB_CPED_CNTS_RPLY (EDC_CNTS_ID + EDC_RPLY_SN) |
| rplyAt | 댓글 입력 허용 여부 — 현업 상세에서 'Y'로 전달 (EdcCntsUsrView.jsp:L51-L53), 관리 상세는 기본 'N' |
| deleteAt | 컨텐츠 삭제 가능 여부 — 댓글 0건일 때 'Y' (SQL 계산) |

---

## 2. AS-IS 시스템 현황

### 2.1 기술 스택 비교 (공통 기준선 요약)

| 구분 | AS-IS | TO-BE (예시) | 전환 방식 | 비고 |
|---|---|---|---|---|
| JDK | Java 1.8 | Java 21 LTS | 변경 | |
| 프레임워크 | eGovFrame / Spring 3.2 | Spring Boot 4.x | 변경 | |
| 서블릿 API | javax.servlet (EdcCntsUsrController.java:L3) | jakarta.servlet | 변경 | |
| 퍼시스턴스 | MyBatis + paginator | MyBatis 3.5+ + 페이징 대체 | 변경 | |
| 입력 검증 | commons-validator (EdcCnts.xml) + validator:javascript | Bean Validation | 대체 | |
| 파일 업로드 | CommonsMultipartResolver (maxUploadSize 주석 처리) | StandardServletMultipartResolver | 대체 | 7.5 |
| 뷰 | JSP + Tiles + jsonView | REST + React | 제거 | |
| DB | Oracle | 동일 | 유지 | |

### 2.2 시스템 구성
공통 기준선과 동일.

### 2.3 모듈·패키지 구성

| 모듈/패키지 | 역할 | 주요 클래스 수 | 비고 |
|---|---|---|---|
| com.tyli.cpms.cped.cnts | 교육컨텐츠 관리·조회·댓글 | 6 (Controller 2, Service, ServiceImpl, Mapper, VO) | EdcCntsVO extends CommonVO (blueit/cpms/src/main/java/com/tyli/cpms/cped/cnts/EdcCntsVO.java:L5) |

### 2.4 소스 규모

| 구분 | 수량 | 비고 |
|---|---|---|
| Java 파일 | 6 | |
| Controller 수 / URL 수 | 2 / 실사용 14 (EdcCnts 8 + EdcCntsUsr 6) | 7.1 |
| SQL Mapper XML / SQL 문 수 | 1 / 9 (select 3, insert 2[MERGE 1 포함], update 3[MERGE 1 포함], delete 1) + selectKey 1 | |
| 검증 XML | 1 (validator/cped/cnts/EdcCnts.xml) | |
| JSP 수 | 6 | blueit/cpms/WebContent/WEB-INF/jsp/cped/cnts/ |
| 배치 Job 수 | 0 | |

---

## 3. 의존성·라이브러리 분석

### 3.1 라이브러리 목록

| No | groupId:artifactId | AS-IS 버전 | 용도 | TO-BE 대응 | TO-BE 버전 | 전환 방식 | 비고 |
|---|---|---|---|---|---|---|---|
| 1 | egovframework.rte (fdl.cmmn, psl.dataaccess) | 미확인 | BaseException, EgovBizException, @Mapper | 제거 | - | 대체 | |
| 2 | commons-validator (ComDefaultBeanValidator) | 미확인 | 등록·수정 서버 검증 | jakarta.validation | Boot 관리 | 대체 | EdcCnts.xml |
| 3 | commons-fileupload (CommonsMultipartResolver) | 미확인 | 첨부 업로드 | Spring 표준 Multipart | Boot 관리 | 대체 | context-common.xml:L71 |
| 4 | mybatis-paginator | 미확인 | 목록 페이징 | 대체 | | 대체 | |
| 5 | Jackson (jsonView) | 미확인 | 댓글 ajax 응답 | Boot Jackson | | 변경 | |

### 3.2 지원 종료·보안 취약 라이브러리

| 라이브러리 | AS-IS 버전 | 문제 | 대체 방안 | 출처 |
|---|---|---|---|---|
| Commons FileUpload | 미확인 | Jakarta 미지원, 구버전 CVE(DoS) 가능 | 표준 Multipart | blueit/cpms/src/main/resources/spring/context-common.xml:L66-L75 |
| commons-validator (eGov) | 미확인 | Jakarta 미지원 | Bean Validation | |

### 3.3 사내·외부 비공개 라이브러리
해당 없음 (import 검색 결과).

---

## 4. 설정 분석

### 4.1 web.xml 분석

| 구분 | 이름 | 클래스 | 설정 내용 | TO-BE 전환 방안 | 출처 |
|---|---|---|---|---|---|
| Filter | HTMLTagFilter | | 컨텐츠 제목·내용·댓글 XSS 치환 (저장 데이터에 치환 문자 저장 여부 확인 필요) | 저장 원문 정책 + 출력 이스케이프 | web.xml:L51 |
| Servlet | DispatcherServlet | | *.do | /api/** | web.xml:L81 |
| Filter | springSecurityFilterChain | | URL 권한 (dispatcher 미지정 → REQUEST만, c:import include에는 미적용으로 추정 — 확인 필요) | SecurityFilterChain | web.xml:L101-L106 |

### 4.2 Spring 설정 XML 분석

| 파일 | 주요 Bean / 설정 | 역할 | TO-BE 전환 방안 | 전환 방식 | 출처 |
|---|---|---|---|---|---|
| context-common.xml | CommonsMultipartResolver (defaultEncoding UTF-8, maxUploadSize 주석 → 무제한, maxInMemorySize 200,000,000) | 첨부 업로드 | spring.servlet.multipart.max-file-size 등 명시 | 대체 | context-common.xml:L70-L75 |
| context-validator.xml + validator/cped/cnts/EdcCnts.xml | form edcCntsVO: edcCntsTyCdId required, edcCntsSj required·maxByte 500, edcCntsCn required·maxByte 4000 | 등록·수정 검증 | DTO @NotBlank + 바이트 길이 커스텀 검증 | 대체 | blueit/cpms/src/main/resources/validator/cped/cnts/EdcCnts.xml:L8-L27 |
| dispatcher-servlet.xml | jsonView, TilesViewResolver, UrlBasedViewResolver(incView 뷰 "cped/cnts/EdcCntsIncView"), SimpleMappingExceptionResolver(MaxUploadSizeExceededException → fileMaxSizeException) | 뷰·예외 | @RestController, @RestControllerAdvice | 대체 | dispatcher-servlet.xml:L79-L88,L96,L113,L118 |
| context-transaction.xml | *Impl 포인트컷, rollback-for=Exception | EdcCntsServiceImpl 쓰기 트랜잭션 | @Transactional | 변경 | context-transaction.xml:L26,L37 |

### 4.3 Properties·환경별 설정
첨부 저장 경로 등은 FileService 공통 설정 사용 (공통 문서). 이 프로그램 고유 키 없음.

---

## 5. eGov 프레임워크 의존 코드 분석

### 5.1 eGov 클래스 상속·사용 현황

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController<EdcCntsVO, EdcCntsService> (EdcCntsController) | 상속 (오버라이드 없음) | blueit/cpms/src/main/java/com/tyli/cpms/cped/cnts/EdcCntsController.java:L14, 2인자 생성자 L16-L18 → 뷰 경로 tilessub/cped/cnts, 접두어 EdcCnts (VO명에서 계산, GenericController.java:L69-L75,L906-L936) | 목록·상세·등록·수정·삭제 전부 부모 메서드 그대로 | CRUD @RestController | 중 |
| GenericController<EdcCntsVO, EdcCntsService> (EdcCntsUsrController) | 상속 + 추가 @RequestMapping 3개 | EdcCntsUsrController.java:L25, 생성자 L27-L29 (filePath "/cped/cnts/", suffix "EdcCntsUsr" → 뷰명 "tilessub/cped/cnts//EdcCntsUsrList" 이중 슬래시) | 현업 목록·상세, 댓글 조각·저장·삭제 | 댓글 API를 컨텐츠 API 하위 리소스로 통합 | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 + view 오버라이드 + 메서드 3개 추가 | EdcCntsServiceImpl.java:L12, L18-L35 | view 시 조회이력 MERGE 후 상세 조회, 댓글 목록/저장/삭제. insert/update/delete는 부모 구현(첨부·결재 공통 호출) 사용 | @Service, 조회이력 기록을 명시 메서드로 분리 | 중 |
| GenericServiceImpl.insert/update/delete 내 FileService·SanctnService | 상속 호출 | GenericServiceImpl.java:L110-L146 | 첨부 저장(fileVriablNm 파라미터 기반 리플렉션), 결재(sanctnVriablNm 파라미터 있을 때만 동작 — 이 화면은 미사용으로 판단) | 첨부 연계만 명시 호출, 결재 호출 제거 | 중 |
| GenericMapper<EdcCntsVO> + 추가 메서드 | 상속 | EdcCntsMapper.java:L11-L17 | GenericMapper의 save를 '조회이력 MERGE'로 전용(XML id="save") | 메서드명 의미대로 재정의 (insertInquiryHistory 등) | 하 |
| egovframework.rte.psl.dataaccess.mapper.Mapper | 애노테이션 | EdcCntsMapper.java:L8,L10 | | MyBatis @Mapper | 하 |
| BaseException / EgovBizException | throws / catch | EdcCntsUsrController.java:L19-L20, L37-L41, L62-L66, L89-L93 / EdcCntsServiceImpl.java:L9 | 예외 메시지 추출 후 JSON 반환 | 공통 예외 | 하 |
| EgovMessageSource | 주입(부모) | EdcCntsUsrController.java:L56,L61,L83,L88 / GenericController.java:L276-L423 | 성공·실패 메시지(common.msg.save.*, common.msg.delete.*) | MessageSource | 하 |
| ComDefaultBeanValidator (commons-validator) | 주입(부모) | GenericController.java:L313, L348, L997-L1012 | insert/update 서버 검증 (form edcCntsVO) | Bean Validation | 중 |
| EgovMap | resultType | EdcCntsMapper.xml:L6, L124 | 목록·댓글 목록 (camelCase 키: edcCntsHit, rplyCnt, updUserNm, modifyRplyAt 등) | DTO | 중 |
| PageBounds/PageList | 사용 | GenericController.java:L154-L155 | 목록 페이징 | page/size/total | 중 |
| @SessionAttributes(types=EdcCntsVO.class) | 애노테이션 (두 Controller 모두, 같은 속성명 edcCntsVO) | EdcCntsController.java:L13, EdcCntsUsrController.java:L24 | insert/update/delete 후 RedirectView(view.do/list.do)로 이동할 때 세션의 VO(edcCntsId)를 재사용 | 생성 ID를 응답으로 반환, 세션 제거 | 중 |
| RedirectAttributes FlashAttribute + CommonUtil.getRedirectView | 사용(부모) | GenericController.java:L294-L296, L329-L331, L364-L366, L421-L423 | 저장 후 결과 메시지 전달 | JSON 응답 | 하 |
| EgovUserDetailsHelper | 간접 (CommonVO.suserId 초기값) | CommonVO.java:L126, CommonUtil.java:L37-L44 | 등록자·수정자·조회자·댓글 작성자 ID | SecurityContext에서 서버 측 주입 | 중 |

### 5.2 eGov 공통컴포넌트 사용 현황

| 공통컴포넌트 | 패키지 | 커스터마이징 여부 | 사용 업무 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|
| 첨부 업로드 | /file/fileUpload.do (c:import, pfileMaxNum=1, pfileMaxSize="", pfileAllowExtsn="") + FileService.comFile | Y | 컨텐츠 등록·수정 | 공통 파일 업로드 API, 확장자·용량 제한 명시 | EdcCntsRegist.jsp:L34-L41, FileController.java:L43, FileServiceImpl.java:L56-L61 |
| 첨부 목록 | /file/fileList.do | Y | 관리·현업 상세 | 공통 파일 API | EdcCntsView.jsp:L39-L41, EdcCntsUsrView.jsp:L34-L36 |
| 결재 | SanctnService.getSanctnId/comSanctn | Y | 부모 insert/update/delete가 항상 호출 (sanctnVriablNm 파라미터 없으면 무동작) | 호출 제거 | SanctnServiceImpl.java:L73-L76, L104-L110 |
| 공통코드 선택 태그 | ct:comm (queryKey selectCodeList, groupId COM_034) | Y | 컨텐츠 유형 검색·입력 | 공통코드 API | EdcCntsList.jsp:L14, EdcCntsUsrList.jsp:L13, EdcCntsRegist.jsp:L22 |
| 페이징 렌더링 | /goPagination.do | Y | 목록 | 프론트 | EdcCntsList.jsp:L73, EdcCntsUsrList.jsp:L61 |

### 5.3 전환 방향 결정

| 항목 | 선택지 | 결정 | 근거 |
|---|---|---|---|
| 관리/현업 Controller | 2개 유지 / 하나의 리소스 API + 권한 분기 | 확인 필요 | 같은 SQL 사용, 차이는 화면·권한·댓글 입력 허용(rplyAt)뿐 |
| 조회이력 기록 시점 | view 내부 부수효과(현행) / 상세 조회 API 명시 기록 | 명시 기록 권장 | modify.do(수정화면)·ajaxView에서도 이력이 기록됨 |

---

## 6. 데이터 접근 계층

### 6.1 DataSource
공통 dataSource 사용.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cped/cnts/EdcCntsMapper.xml | MyBatis 3 | EdcCntsMapper | 9 (+selectKey 1) | SYSDATE, NVL, MERGE ... USING DUAL, TO_CHAR(date), MAX+1 채번, `\|\|`, paginator ROWNUM | 문법 유지(Oracle), 채번을 시퀀스로 대체 검토, EgovMap→DTO | 중 | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cped/cnts/EdcCntsMapper.xml:L1-L205 |

SQL id별 상세

| SQL id | 문 유형 | 호출 경로 | 대상 테이블 | 주요 파라미터 | Oracle 종속 문법 | `${}` | 출처 |
|---|---|---|---|---|---|---|---|
| list | SELECT (EgovMap) | /cped/cnts/list·search.do, /cped/cntsusr/list·search.do → service.list(vo, PageBounds) | TB_CPED_CNTS, 스칼라 서브쿼리 COUNT(TB_CPED_CNTS_IQRRSN, TB_CPED_CNTS_RPLY), TB_COSY_PSN_USER, TB_COSY_CODE | srchTy(sj/cn)+srchWrd, srchEdcCntsTyCdId | TO_CHAR(A.UPD_DT,'YYYY-MM-DD HH24:MI:SS') L25-L26, `'%' \|\| UPPER(#{srchWrd}) \|\| '%'` L37-L38, ROWNUM(paginator) | 없음 | EdcCntsMapper.xml:L6-L45 |
| view | SELECT (edcCntsVO) | EdcCntsServiceImpl.view → view.do, modify.do, ajaxView.do (두 Controller) | TB_CPED_CNTS, TB_CPED_CNTS_RPLY(COUNT → DELETE_AT), TB_COSY_CODE, TB_COSY_PSN_USER | edcCntsId | TO_CHAR L55 | 없음 | EdcCntsMapper.xml:L48-L70 |
| insert | INSERT + selectKey(BEFORE) | /cped/cnts/insert.do → GenericServiceImpl.insert | TB_CPED_CNTS | edcCntsTyCdId, edcCntsSj, edcCntsCn, unityId, delAt, suserId | selectKey `TO_CHAR(NVL(MAX(TO_NUMBER(EDC_CNTS_ID)),0)+1)` L74-L77 (동시 등록 시 PK 중복 위험), SYSDATE L96,L98 | 없음 | EdcCntsMapper.xml:L73-L101 |
| update | UPDATE | /cped/cnts/update.do → GenericServiceImpl.update | TB_CPED_CNTS | 위 + edcCntsId (DEL_AT도 요청값으로 갱신) | SYSDATE L111 | 없음 | EdcCntsMapper.xml:L104-L114 |
| delete | UPDATE (논리삭제 DEL_AT='Y') | /cped/cnts/delete.do → GenericServiceImpl.delete (첨부 comFile "D", 결재 comSanctn "D" 후 실행) | TB_CPED_CNTS | edcCntsId | - | 없음 | EdcCntsMapper.xml:L117-L121 |
| edcCntsReplyList | SELECT (EgovMap) | /cped/cntsusr/incView.do → service.edcCntsReplyList | TB_CPED_CNTS_RPLY, TB_COSY_PSN_USER | edcCntsId, suserId(MODIFY_RPLY_AT 계산) | TO_CHAR L128,L130 | 없음 | EdcCntsMapper.xml:L124-L141 |
| saveReply | MERGE (`<update>` 태그) | /cped/cntsusr/reply/ajaxSave.do → service.replySave | TB_CPED_CNTS_RPLY | edcCntsId, edcRplySn(신규 '0'), edcRplyCn, suserId | `MERGE INTO ... USING DUAL` L145-L146, 일치 시 UPDATE(작성자 조건 없음) L150-L156, 불일치 시 INSERT + `NVL(MAX(EDC_RPLY_SN),0)+1` 서브쿼리 L168-L171, SYSDATE | 없음 | EdcCntsMapper.xml:L144-L178 |
| deleteReply | DELETE (물리삭제) | /cped/cntsusr/reply/ajaxDelete.do → service.replyDelete | TB_CPED_CNTS_RPLY | edcCntsId, edcRplySn (작성자 조건 없음) | - | 없음 | EdcCntsMapper.xml:L181-L186 |
| save (조회이력) | MERGE (`<insert>` 태그) | EdcCntsServiceImpl.view → mapper.save (EdcCntsServiceImpl.java:L19-L23). 부모 GenericServiceImpl.save(save.do/ajaxSave.do)도 같은 id를 호출 | TB_CPED_CNTS_IQRRSN | edcCntsId, suserId | `MERGE ... USING DUAL WHEN NOT MATCHED THEN INSERT` L190-L203, SYSDATE | 없음 | EdcCntsMapper.xml:L189-L204 |

- `${}` 사용: 0건 (전수 검색 결과).
- GenericMapper의 duplchk, updateSttus는 XML에 없음 → 해당 상속 URL 호출 시 BindingException.
- 의미 불일치: XML id "save"가 '조회이력 기록'이므로 상속 URL /cped/cnts/save.do·ajaxSave.do를 호출하면 컨텐츠 저장이 아니라 조회이력이 기록되고 첨부 처리(comFile "S")가 실행됨 (GenericServiceImpl.java:L95-L107). 화면에서는 미사용.
- 주석 테이블명 불일치: EdcCntsServiceImpl.java:L20 주석 'TB_CO_EDC_CNTS_IQRRSN' vs 실제 TB_CPED_CNTS_IQRRSN.

### 6.3 트랜잭션

| 구분 | AS-IS 설정 | 적용 범위 | TO-BE 방안 | 비고 |
|---|---|---|---|---|
| 선언적 AOP | tx:advice `*` rollback-for=Exception, pointcut execution(* com.tyli.cpms..*Impl.*(..)) | EdcCntsServiceImpl 전 메서드: view(조회이력 MERGE + 조회), replySave, replyDelete, 상속 insert/update/delete(첨부·결재·SQL 한 트랜잭션) | 쓰기 메서드 @Transactional, list는 readOnly. view는 쓰기 포함이므로 readOnly 금지 | context-transaction.xml:L26,L37 |
| 클래스 애노테이션 | GenericServiceImpl @Transactional | 동일 | 일원화 | GenericServiceImpl.java:L26 |
| 첨부 파일시스템 | comFile이 DB 트랜잭션 안에서 파일 저장/삭제 수행 (롤백 시 파일 잔존 가능 — 확인 필요) | insert/update/delete | 트랜잭션 이벤트(AFTER_COMMIT) 기반 파일 정리 | GenericServiceImpl.java:L112,L125,L143 |

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| 컨텐츠 ID (EDC_CNTS_ID, 문자형) | selectKey MAX(TO_NUMBER)+1 | TB_CPED_CNTS | DB 시퀀스 또는 채번 서비스 (기존 최대값 이후 시작) |
| 댓글 순번 (EDC_RPLY_SN) | MERGE INSERT 내 MAX+1 서브쿼리 | TB_CPED_CNTS_RPLY | 유지 + PK 위반 재시도, 또는 시퀀스 |
| eGov IdGnr | 사용 안 함 (context-idgen 미참조 — 검색 결과) | - | - |

---

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

EdcCntsController `@RequestMapping("/cped/cnts/*")` (EdcCntsController.java:L12) / EdcCntsUsrController `@RequestMapping("/cped/cntsusr/*")` (EdcCntsUsrController.java:L23).

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| EdcCntsController (상속 list) | /cped/cnts/list.do | GET/POST | String(Tiles) | tilessub/cped/cnts/EdcCntsList (list, edcCntsVO) | 메뉴 (CPW_070108_01), EdcCntsRegist.jsp:L50 | GET /api/edc/contents?type=&srchTy=&srchWrd=&page=&size= | 변경 | GenericController.java:L143-L164 |
| EdcCntsController (상속 search) | /cped/cnts/search.do | POST | String(Tiles) | 동일 | EdcCntsList.jsp:L29, EdcCntsView.jsp:L49 | 위 API 통합 | 변경 | GenericController.java:L143 |
| EdcCntsController (상속 view) | /cped/cnts/view.do | POST | String(Tiles) | tilessub/cped/cnts/EdcCntsView (+ c:import /cped/cntsusr/incView.do, rplyAt 기본 N) — 조회이력 기록 | EdcCntsList.jsp:L82, EdcCntsIncView.jsp:L135, insert/update 후 Redirect | GET /api/edc/contents/{edcCntsId} (+ 조회이력 기록) | 변경 | GenericController.java:L203-L218, EdcCntsServiceImpl.java:L18-L23 |
| EdcCntsController (상속 regist) | /cped/cnts/regist.do | POST | String(Tiles) | tilessub/cped/cnts/EdcCntsRegist (빈 VO) | EdcCntsList.jsp:L37, EdcCntsView.jsp:L50, EdcCntsUsrList.jsp:L34, EdcCntsUsrView.jsp:L45 | 제거 (React 화면) | 제거 | GenericController.java:L228-L236 |
| EdcCntsController (상속 modify) | /cped/cnts/modify.do | POST | String(Tiles) | EdcCntsRegist (service.view → 조회이력도 기록됨) | EdcCntsView.jsp:L51 | 상세 API 재사용 (이력 미기록 옵션) | 변경 | GenericController.java:L246-L261 |
| EdcCntsController (상속 insert) | /cped/cnts/insert.do | POST multipart | ModelAndView(RedirectView → /cped/cnts/view.do + selectedMenuParam, Flash resultCd/message) / 검증 실패 시 Regist 뷰 | 서버 검증(EdcCnts.xml) → GenericServiceImpl.insert(첨부 comFile, 결재, mapper.insert) | EdcCntsRegist.jsp:L70 (registFlag=insert) | POST /api/edc/contents (multipart 또는 파일 선업로드 후 unityId) → 201 + edcCntsId | 변경 | GenericController.java:L308-L332 |
| EdcCntsController (상속 update) | /cped/cnts/update.do | POST multipart | ModelAndView(Redirect view.do) | 위와 동일 흐름, mapper.update | EdcCntsRegist.jsp:L70 (registFlag=update) | PUT /api/edc/contents/{edcCntsId} | 변경 | GenericController.java:L343-L367 |
| EdcCntsController (상속 delete) | /cped/cnts/delete.do | POST | ModelAndView(Redirect list.do) | 첨부 comFile "D", 결재 "D", 논리삭제 | EdcCntsView.jsp:L53, EdcCntsRegist.jsp:L54 (deleteAt='Y'일 때만 버튼) | DELETE /api/edc/contents/{edcCntsId} (댓글 존재 시 409) | 변경 | GenericController.java:L407-L424 |
| EdcCntsUsrController (상속 list/search) | /cped/cntsusr/list.do, /cped/cntsusr/search.do | GET/POST | String(Tiles) | tilessub/cped/cnts//EdcCntsUsrList | 현업 메뉴 CPS_070102_01·02, EdcCntsUsrList.jsp:L28, EdcCntsUsrView.jsp:L44 | 컨텐츠 목록 API 공유 | 변경 | GenericController.java:L143, EdcCntsUsrController.java:L27-L29 |
| EdcCntsUsrController (상속 view) | /cped/cntsusr/view.do | POST | String(Tiles) | tilessub/cped/cnts//EdcCntsUsrView (+ incView rplyAt=Y) — 조회이력 기록 | EdcCntsUsrList.jsp:L69, EdcCntsIncView.jsp:L133,L164 | 컨텐츠 상세 API 공유 | 변경 | GenericController.java:L203 |
| EdcCntsUsrController (추가) | /cped/cntsusr/incView.do | GET(c:import include) | String(JSP 뷰 "cped/cnts/EdcCntsIncView") | 모델 rplyList(댓글), rplyAt, message="" | EdcCntsView.jsp:L58, EdcCntsUsrView.jsp:L51-L53 | GET /api/edc/contents/{edcCntsId}/replies | 변경 | EdcCntsUsrController.java:L31-L43 |
| EdcCntsUsrController (추가) | /cped/cntsusr/reply/ajaxSave.do | POST(goAjax) | ModelAndView(jsonView) | {resultCd S/F, message} | EdcCntsIncView.jsp:L141-L166 (edcCntsId, edcRplySn '0'=신규, edcRplyCn, 클라이언트 2000byte 검사) | POST /api/edc/contents/{id}/replies, PUT .../replies/{sn} (작성자 검증) | 변경 | EdcCntsUsrController.java:L53-L70 |
| EdcCntsUsrController (추가) | /cped/cntsusr/reply/ajaxDelete.do | POST(goAjax) | ModelAndView(jsonView) | {resultCd, message} | EdcCntsIncView.jsp:L121-L139 (modifyRplyAt='Y'인 본인 댓글만 버튼 표시) | DELETE /api/edc/contents/{id}/replies/{sn} (작성자 검증) | 변경 | EdcCntsUsrController.java:L80-L97 |
| 두 Controller 상속 (미사용) | listAll.do, searchAll.do, save.do, updateSttus.do, ajaxDuplChk.do, ajaxList.do, ajaxListAll.do, ajaxView.do, ajaxSave.do, ajaxInsert.do, ajaxUpdate.do, ajaxUpdateSttus.do, ajaxDelete.do, exceldown.do(빈 구현), exceldownJxls.do, exceldownJsp.do (EdcCntsUsr는 regist/modify/insert/update/delete.do도 미사용) | - | - | save.do/ajaxSave.do는 조회이력 MERGE 실행(6.2), ajaxInsert/Update/Delete는 실제 CRUD 수행 가능 | 호출 없음 | 제공하지 않음 | 제거 | GenericController.java:L174-L755 |
| (공통) FileController | /file/fileUpload.do, /file/fileList.do (c:import) | GET | 뷰 조각 | 첨부 업로드·목록 | EdcCntsRegist.jsp:L36, EdcCntsView.jsp:L39, EdcCntsUsrView.jsp:L34 | 공통 파일 API | 변경(공통) | FileController.java:L43,L80 |

### 7.2 API 설계 원칙

| 항목 | AS-IS | TO-BE 결정 |
|---|---|---|
| URL 규칙 | /cped/cnts/{동작}.do, /cped/cntsusr/{동작}.do | /api/edc/contents, /api/edc/contents/{id}/replies |
| 요청 파라미터 | @ModelAttribute EdcCntsVO (CommonVO 전체, DISALLOWED_FIELDS 빈 배열 — EdcCntsController.java:L20-L25, EdcCntsUsrController.java:L99-L104) | 생성·수정·댓글 전용 DTO, 작성자 ID는 서버에서 주입 |
| 응답 형식 | Tiles 뷰 / Redirect + Flash / jsonView{resultCd,message} | `{ code, message, data }` |
| 오류 응답 | 예외 메시지(BIZ-ERROR 접두 추출)를 alert | HTTP 상태 + 오류 바디 |
| 검증 | commons-validator(서버) + validator:javascript(클라이언트, EdcCntsRegist.jsp:L3), 댓글은 클라이언트 2000byte만 | Bean Validation(제목 500byte, 내용 4000byte, 댓글 2000byte 서버 검증) |
| 페이징 | PageBounds | page/size/total |

### 7.3 Interceptor·Filter·ArgumentResolver

| 이름 | 유형 | 기능 | 적용 URL | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|
| CustomInterceptor | Interceptor | 공통 | *.do | 공통 결정 | dispatcher-servlet.xml:L40 |
| HTMLTagFilter | Filter | XSS 치환 | *.do | 공통 결정 | web.xml:L51 |
| @InitBinder DISALLOWED_FIELDS {} | InitBinder | 금지 필드 없음 | 두 Controller | DTO | EdcCntsController.java:L20-L25 |

### 7.4 예외 처리

| AS-IS 방식 | 설정 | TO-BE 방안 |
|---|---|---|
| 조회 계열: 예외 로그 후 삼킴 | GenericController.java:L157-L161, EdcCntsUsrController.java:L37-L41 | 오류 응답 |
| 쓰기 계열: StringUtil.getExceptionMsg로 메시지 추출 → Flash/JSON 실패 메시지 | GenericController.java:L324-L328, EdcCntsUsrController.java:L62-L66 | 업무 예외 코드 체계 |
| 업로드 용량 초과: SimpleMappingExceptionResolver → cocm/error/fileMaxSizeException | dispatcher-servlet.xml:L88 | MaxUploadSizeExceededException 핸들러 (413) |

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 (용량·확장자) | TO-BE 방안 |
|---|---|---|---|
| 업로드 | 등록 화면 multipart form + /file/fileUpload.do 조각, 저장 시 GenericServiceImpl.insert/update → FileService.comFile(request, entity, "S") (fileVriablNm 파라미터로 VO 필드명 지정, 리플렉션으로 unityId 세팅) | 화면: 최대 1개, 용량·확장자 미지정(pfileMaxSize "", pfileAllowExtsn ""). 서버: maxUploadSize 주석 처리 → 무제한, FileService 기본 제한은 확인 필요 | 공통 업로드 API, 용량·확장자 화이트리스트 필수 |
| 삭제 | delete.do → FileService.comFile(request, entity, "D") (물리 파일 삭제 여부 확인 필요), 컨텐츠는 논리삭제 | - | 논리삭제 시 첨부 보존 정책 결정 |
| 다운로드 | /file/fileList.do 조각 내 링크 → /file/fileDwld.do (공통) | - | 공통 다운로드 API (권한 검증) |
| 엑셀 | 해당 없음 (exceldown 미오버라이드, 빈 구현 GenericController.java:L697-L701, 화면 버튼 없음) | - | - |

출처: EdcCntsRegist.jsp:L7,L34-L41, GenericServiceImpl.java:L110-L146, FileServiceImpl.java:L56-L61, FileController.java:L43,L80,L151, context-common.xml:L71-L75

### 7.6 CORS·세션 (React 연계)

| 항목 | TO-BE 요구사항 |
|---|---|
| 세션 의존 | @SessionAttributes(EdcCntsVO) 제거. AS-IS는 insert 후 Redirect view.do에서 세션 VO의 edcCntsId를 이용 → TO-BE는 생성 응답에 ID 반환 |
| 두 Controller 세션 키 공유 | 두 Controller가 같은 모델명(edcCntsVO)을 세션에 보관 — 탭 간 혼선 가능 (확인 필요), TO-BE에서 해소 |
| CSRF | 쓰기 API(컨텐츠·댓글) CSRF 토큰 적용 |

---

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| URL 권한 (관리) | CPW_070108_01~08: /cped/cnts/list·search·view·regist·modify·insert·update·delete.do | TO-BE API + HTTP 메서드 단위 권한 | INSERT_CPSOL_MENU.sql:L1499-L1506, L2932-L2939 |
| URL 권한 불일치 | CPW_070108_09~11은 /cped/cnts/incView.do, /cped/cnts/reply/ajaxSave.do, /cped/cnts/reply/ajaxDelete.do로 등록되었으나 실제 URL은 /cped/cntsusr/... → 관리 메뉴에서는 해당 리소스가 실제 URL과 매칭되지 않음 | 실제 API 기준으로 재등록 | INSERT_CPSOL_MENU.sql:L1507-L1509 vs EdcCntsUsrController.java:L23,L31,L53,L80 |
| URL 권한 (현업) | CPS_070102_01~04: /cped/cntsusr/list·search·view·incView.do. **/cped/cntsusr/reply/ajaxSave.do·ajaxDelete.do는 어느 메뉴에도 미등록** → 미등록 URL의 접근 허용 여부(egov-security 기본 동작)에 의존 | 댓글 API 권한 명시 | INSERT_CPSOL_MENU.sql:L1511-L1514, context-security.xml:L106-L134 |
| 현업 화면의 관리 URL 호출 | 현업 목록·상세에 등록 버튼이 /cped/cnts/regist.do(관리 메뉴 리소스)로 연결 | 현업 등록 허용 여부 결정 | EdcCntsUsrList.jsp:L34, EdcCntsUsrView.jsp:L45 |
| 세션 사용자 조회 | CommonVO 생성 시 suserId = CommonUtil.getUserId() (EgovUserDetailsHelper → LoginVO.userId). 등록자(RGS_USER_ID)·수정자·조회자·댓글 작성자·MODIFY_RPLY_AT 판정에 사용 | SecurityContextHolder에서 서버가 직접 주입 (요청 바인딩 금지) | CommonVO.java:L126,L578-L582, CommonUtil.java:L37-L44, EdcCntsMapper.xml:L97-L99,L132,L154,L174,L193 |
| 데이터 소유자 검증 | 컨텐츠 수정·삭제: 메뉴 권한만 검사(작성자 무관, 관리부서 공용으로 판단). 댓글 수정·삭제: **서버 검증 없음** — 화면에서만 본인 댓글에 삭제 버튼 표시 | 댓글 수정·삭제 시 UPD_USER_ID = 로그인 사용자 검증 (관리자 예외 정책 결정) | EdcCntsMapper.xml:L150-L156, L181-L186, EdcCntsIncView.jsp:L34 |
| 삭제 가능 조건 | deleteAt(댓글 0건)은 화면 버튼 표시용, 서버 delete는 조건 없이 실행 | 서버에서 댓글 존재 시 거부 | EdcCntsMapper.xml:L59-L62, L117-L121 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] **작성자 위조**: DISALLOWED_FIELDS가 비어 있어 요청 파라미터 suserId로 CommonVO.suserId를 덮어쓸 수 있음 → 등록자·댓글 작성자·조회자 위조 가능 (CommonVO.java:L126,L581, EdcCntsController.java:L20). TO-BE 필수 차단
- [ ] **댓글 IDOR**: 임의 edcCntsId/edcRplySn으로 타인 댓글 삭제(deleteReply)·수정(saveReply MATCHED) 가능
- [ ] 댓글 API URL 권한 미등록 (8.1)
- [ ] 상속 URL ajaxInsert/ajaxUpdate/ajaxDelete.do가 화면 없이 CRUD 수행 가능 — URL 권한 미등록 상태에서 접근 가능 여부 확인 필요
- [ ] 첨부 업로드 용량·확장자 제한 없음 (7.5)
- [ ] XSS: 컨텐츠 내용·댓글 저장값 출력 — HTMLTagFilter 의존, JSP는 c:out/form 태그 사용. React 출력 이스케이프 확인
- [ ] 댓글 길이 서버 검증 없음 (클라이언트 2000byte만, EdcCntsIncView.jsp:L146-L147)

---

## 9. 배치·스케줄러

| Job/작업명 | AS-IS 구현 | 실행 주기 | 처리 내용 | 대상 테이블 | 재시작·실패 처리 | TO-BE 방안 | 출처 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | cped/cnts 패키지 검색 결과 스케줄러 없음 |

## 10. 외부 연계

| 연계명 | 상대 시스템 | 방향 | 방식 | AS-IS 구현 | 주기 | TO-BE 방안 | 비고 |
|---|---|---|---|---|---|---|---|
| 해당 없음 | - | - | - | - | - | - | 외부 호출·메일 발송 코드 없음 (검색 결과) |

## 11. 로깅·예외·모니터링

| 항목 | AS-IS | TO-BE 방안 |
|---|---|---|
| 업무 로그 | 예외만 StringUtil.exceptionMsg / getExceptionMsg | SLF4J + 공통 예외 |
| 조회 이력 | TB_CPED_CNTS_IQRRSN (사용자당 1건, 최초 조회일시만) — 업무 기능(조회수) | 유지 |
| 감사 로그 | 컨텐츠·댓글 변경 이력 별도 없음 (UPD_DT/UPD_USER_ID만) | 필요 여부 확인 |

## 12. 빌드·배포·운영 환경
공통 기준선과 동일. 첨부 저장 경로(공통 FileService)의 TO-BE 외부화는 공통 문서에서 다룸.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 목록 조회(행마다 조회수·댓글수 스칼라 서브쿼리 2개) 응답 | AS-IS 이하 | 비교 측정 |
| NF-002 | 동시성 | 동시 등록·댓글 시 PK 중복 없음 | 0건 | 동시성 테스트 |

---

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 테스트 | EdcCntsMapper 9개 SQL (@MybatisTest), 조회이력 MERGE 중복 방지, 댓글 MERGE 신규/수정 | AS-IS 결과 일치 |
| API 비교 테스트 | 목록·상세·댓글 목록 응답 vs AS-IS 모델 | 필드·건수 일치 |
| 통합 테스트 | 등록(첨부 1개) → 상세(조회수 +1, 동일 사용자 재조회 불변) → 댓글 등록 → 삭제 불가 확인 → 댓글 삭제 → 컨텐츠 삭제 | 시나리오 통과 |
| 보안 점검 | suserId 위조, 타인 댓글 삭제·수정, 미등록 URL 접근, 업로드 확장자 | 모두 차단 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-EGV-001 | EdcCntsController의 GenericController 상속을 제거하고 컨텐츠 CRUD @RestController로 재작성한다 | 5.1, 7.1 | TC-EGV-001 | |
| REQ-EGV-002 | EdcCntsUsrController의 GenericController 상속을 제거하고 현업 조회·댓글 기능을 컨텐츠 API(권한 분기) 또는 별도 @RestController로 재구성한다 | 5.1, 5.3, 7.1 | TC-EGV-002 | |
| REQ-EGV-003 | EdcCntsServiceImpl의 GenericServiceImpl/EgovAbstractServiceImpl 상속을 제거하고 insert/update/delete의 첨부 연계를 명시 호출로 바꾸며 결재(SanctnService) 호출은 제거한다 | 5.1, 5.2 | TC-EGV-003 | |
| REQ-EGV-004 | EdcCntsMapper를 MyBatis @Mapper로 전환하고 id "save"(조회이력)를 의미에 맞는 메서드명으로 바꾼다 | 5.1, 6.2 | TC-EGV-004 | |
| REQ-EGV-005 | commons-validator 검증(유형 필수, 제목 500byte, 내용 4000byte)을 Bean Validation으로 이관한다 | 4.2, 5.1 | TC-EGV-005 | |
| REQ-EGV-006 | EgovMap 결과(목록·댓글 목록)를 DTO로 전환하고 응답 키를 유지한다 | 5.1 | TC-EGV-006 | |
| REQ-EGV-007 | 메시지(common.msg.save/delete.*)를 Spring MessageSource로 조회한다 | 5.1 | TC-EGV-007 | |
| REQ-DAT-001 | SQL 9건을 이관하고 결과가 AS-IS와 같아야 한다 | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 컨텐츠 ID 채번(selectKey MAX+1)을 시퀀스 등 동시성 안전 방식으로 대체한다 | 6.4 | TC-DAT-002 | |
| REQ-DAT-003 | 댓글 순번 MAX+1 채번의 동시 저장 충돌을 방지한다 | 6.4 | TC-DAT-003 | |
| REQ-DAT-004 | 조회이력은 상세 조회 API에서만 기록하고 수정화면용 조회에서는 기록하지 않는다 (업무 확인 후) | 5.3, 6.2 | TC-DAT-004 | |
| REQ-DAT-005 | 쓰기 메서드는 트랜잭션(rollback-for Exception)을 유지하고 목록은 readOnly로 한다 | 6.3 | TC-DAT-005 | |
| REQ-DAT-006 | 첨부 파일 저장·삭제는 DB 커밋 이후 정리되도록 처리한다 | 6.3 | TC-DAT-006 | |
| REQ-DAT-007 | 목록 페이징(PageBounds)을 TO-BE 페이징으로 대체한다 | 6.2 | TC-DAT-007 | |
| REQ-WEB-001 | 컨텐츠 목록 API(GET /api/edc/contents, 유형·제목/내용 검색, 페이징)를 제공한다 | 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 컨텐츠 상세 API(GET /api/edc/contents/{id})는 조회수·댓글수·삭제가능여부(deleteAt)를 포함하고 조회이력을 기록한다 | 7.1 | TC-WEB-002 | |
| REQ-WEB-003 | 등록(POST)·수정(PUT) API는 생성 ID를 응답으로 반환하고 Redirect/Flash/세션 VO 의존을 제거한다 | 7.1, 7.6 | TC-WEB-003 | |
| REQ-WEB-004 | 삭제 API(DELETE)는 논리삭제(DEL_AT='Y')를 유지하고 댓글이 있으면 거부한다 | 7.1, 8.1 | TC-WEB-004 | |
| REQ-WEB-005 | 댓글 목록·등록·수정·삭제 API를 컨텐츠 하위 리소스로 제공하고 댓글 입력 허용(rplyAt)은 메뉴 권한으로 판단한다 | 7.1 | TC-WEB-005 | |
| REQ-WEB-006 | 첨부 업로드·목록·다운로드는 공통 파일 API(unityId)와 연계한다 | 5.2, 7.5 | TC-WEB-006 | |
| REQ-WEB-007 | 컨텐츠 유형(COM_034) 선택값은 공통코드 API로 제공한다 (ct:comm 태그 대체) | 5.2 | TC-WEB-007 | |
| REQ-WEB-008 | 두 Controller의 미사용 상속 URL(save/ajaxInsert/ajaxUpdate/ajaxDelete 등)을 제공하지 않는다 | 7.1, 8.2 | TC-WEB-008 | |
| REQ-WEB-009 | @SessionAttributes(EdcCntsVO)를 제거한다 | 7.6 | TC-WEB-009 | |
| REQ-SEC-001 | 등록자·수정자·조회자·댓글 작성자 ID는 서버가 인증 정보에서 주입하고 요청 파라미터(suserId)로 받지 않는다 | 8.1, 8.2 | TC-SEC-001 | |
| REQ-SEC-002 | 댓글 수정·삭제는 작성자 본인(또는 정의된 관리자)만 가능하도록 서버에서 검증한다 | 8.1, 8.2 | TC-SEC-002 | |
| REQ-SEC-003 | URL 권한을 실제 API 기준으로 재등록한다 (CPW_070108_09~11 경로 불일치, 현업 댓글 URL 미등록 해소) | 8.1 | TC-SEC-003 | |
| REQ-SEC-004 | 첨부 업로드에 용량·확장자 화이트리스트를 적용한다 | 7.5, 8.2 | TC-SEC-004 | |
| REQ-SEC-005 | 댓글(2000byte) 길이를 서버에서 검증한다 | 7.2, 8.2 | TC-SEC-005 | |
| REQ-SEC-006 | 현업 사용자의 컨텐츠 등록 허용 여부를 결정하고 권한에 반영한다 (현업 화면의 /cped/cnts/regist.do 링크) | 8.1 | TC-SEC-006 | |
| REQ-LOG-001 | 예외를 삼키지 않고 업무 예외 코드로 오류 응답을 반환한다 (업로드 용량 초과 413 포함) | 7.4 | TC-LOG-001 | |
| REQ-NF-001 | 동시 등록·댓글에서 PK 중복이 발생하지 않는다 | 13 | TC-NF-001 | |

---

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | 관리/현업 Controller 통합 시 권한 분기 누락으로 현업이 관리 기능 사용 | 상 | 중 | 메서드 단위 권한 테스트 | |
| RSK-002 | 채번 방식 변경 시 기존 ID와 충돌 | 중 | 하 | 시퀀스 시작값 = 기존 MAX+1 | |
| RSK-003 | 조회이력 기록 시점 변경으로 조회수 집계 차이 | 하 | 중 | 업무 합의 | |
| RSK-004 | 첨부 공통 API 변경으로 기존 UNITY_ID 데이터 호환 문제 | 중 | 하 | 공통 문서와 정합성 확인 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | TB_COSY_RSC에 미등록 URL(/cped/cntsusr/reply/*, 상속 ajax*)의 egov-security 접근 허용 여부 | 8.1 | 공통/보안 | | 미결 | |
| 2 | c:import(include)로 호출되는 incView.do에 보안 필터 적용 여부 | 4.1, 8.1 | 개발 | | 미결 | |
| 3 | 댓글 수정 기능(화면 주석 처리 EdcCntsIncView.jsp:L35) 제공 여부 | 7.1 | 업무 담당 | | 미결 | |
| 4 | 관리 메뉴 사용자의 댓글 작성 허용 여부(관리 상세는 rplyAt=N) | 7.1 | 업무 담당 | | 미결 | |
| 5 | delete.do 시 첨부 물리 삭제 여부(FileService.comFile "D") | 7.5 | 개발 | | 미결 | |
| 6 | FileService 기본 업로드 용량·확장자 제한 | 7.5 | 공통 | | 미결 | |
| 7 | 두 Controller가 같은 세션 속성(edcCntsVO)을 공유할 때 혼선 사례 여부 | 7.6 | 개발 | | 미결 | |
| 8 | 이중 슬래시 뷰명(tilessub/cped/cnts//EdcCntsUsrList) 동작 — TO-BE 제거 시 불필요 | 5.1 | 개발 | | 미결 | |

---

## 부록 A. 전환 매핑 (이 프로그램 해당분)

| AS-IS | TO-BE |
|---|---|
| GenericController 상속(관리·현업 2개) | @RestController (컨텐츠 + 댓글 하위 리소스) |
| RedirectView + FlashAttribute + @SessionAttributes | JSON 응답 + 생성 ID 반환 |
| GenericServiceImpl insert/update/delete (첨부·결재 공통) | 명시적 첨부 연계 |
| commons-validator EdcCnts.xml | Bean Validation |
| selectKey MAX+1 | 시퀀스 |
| CommonsMultipartResolver | StandardServletMultipartResolver + 제한 |
| ct:comm 공통코드 태그 | 공통코드 API |
| CommonVO.suserId (바인딩 가능) | 서버 측 인증 사용자 주입 |

## 부록 B. 소스 분석 체크리스트 결과

- [x] extends GenericController 2 / GenericServiceImpl 1 / GenericMapper 1
- [x] EgovBizException catch, EgovMessageSource, ComDefaultBeanValidator 사용
- [x] `${` 검색: 0건
- [x] DB 종속 문법: MERGE USING DUAL, NVL, SYSDATE, TO_CHAR, MAX+1 채번
- [x] 뷰 반환·jsonView·RedirectView 혼재
- [x] 파일 업로드(multipart) 사용
- [x] 배치·연계: 없음
