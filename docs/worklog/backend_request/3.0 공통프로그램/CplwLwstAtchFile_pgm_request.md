# CplwLwstAtchFile 프로그램 요구사항 정의서 (전자정부 프레임워크 → Spring Boot 전환)

## 공유 현황 (다수 화면 공유 프로그램 — 사용 메뉴 2개)

화면-프로그램 매핑서 3장 No.46. 소송 상세 화면의 **판결문** 탭(TB_CPLW_LWST_ATCH_FILE: 심급·내용·판결문 첨부)을 담당하는 Controller(`/cplw/lwstatchfile/*`)입니다. 소송 마스터(CplwLwst) 상세 화면에 include되어 마스터와 같은 두 메뉴에서 쓰입니다. 하위 탭 5개는 복제 구조(이 프로그램이 diff 기준본)이며 **공통 구조는 CplwLwst_pgm_request.md 부록 D 참조**. 이 문서는 판결문 고유 사항만 상세히 적습니다.

| 메뉴ID | 메뉴명(메뉴 경로) | 부서 구분 | 사용 형태 | 실제 호출 URL | 호출 JSP(출처) |
|---|---|---|---|---|---|
| CPW_040101 | 법무지원 > 소송관리 > 소송 관리현황 | 관리부서 CPW (COM_005_002) | include(상세 탭) + 팝업 | `/cplw/lwstatchfile/listAll.do`(c:import, plwstId), view.do, regist.do, modify.do, insert.do, update.do, ajaxDelete.do, ajaxListAll.do | CplwLwstView.jsp:L131-138, L146-168 / CplwLwstAtchFileList.jsp:L9, L38 / CplwLwstAtchFileView.jsp:L38-41, L55, L61 / CplwLwstAtchFileRegist.jsp:L58 |
| CPS_040101 | 법무지원(현업) > 소송관리 > 소송 현황 | 현업 CPS (COM_005_003) | include + 팝업(조회) | listAll.do, view.do (+ ajaxListAll.do), 판결문 파일 다운로드(공통 /file/*) | 동일 (버튼 숨김) |

출처(메뉴·자원): blueit/cpms/DATABASE/CPSOL/20.INSERT/INSERT_CPSOL_MENU.sql:L85, L222, L1143-1149(자원 CPW_040101_11 list, _13 view, _14 regist, _15 modify, _16 insert, _17 update, _18 delete — 자원명 "판결문"), L2520-2526(CPW), L2559-2560(CPS: _11, _13만).

### 메뉴별 파라미터·동작 분기 (같은 URL, 다른 동작)

| 항목 | CPW_040101 (관리부서) | CPS_040101 (현업) | 근거 |
|---|---|---|---|
| 탭 목록 조회 범위 | 해당 소송의 판결문 전부 + 파일명 | 동일 (부서·사용자 조건 없음) — 판결문 파일 목록이 현업 전원에 노출 | CplwLwstAtchFileMapper.xml:L24-30 |
| 행 추가·수정·삭제 버튼 | 세션 menuMngrAt='Y'일 때만 | 항상 숨김 | CplwLwstAtchFileList.jsp:L6-11, CplwLwstAtchFileView.jsp:L38-42, CplwLwstAtchFileRegist.jsp:L41 |
| URL 권한 | 7개 전부 | list/view만 | INSERT_CPSOL_MENU.sql:L2520-2526, L2559-2560 |
| 삭제 URL | 미등록 ajaxDelete.do | 직접 호출 시 삭제 가능한 것으로 보임(확인 필요) | CplwLwstAtchFileView.jsp:L59-67 |
| 화면 파라미터 | plwstId / lwstId, atchFileSn / 저장: lwstId(세션 cplwLwstVO), atchFileSn(세션 VO), instCdId(CPW_053), atchFileRm, unityId + 파일 | 동일 | CplwLwstAtchFileRegist.jsp:L6-35 |

---

## 0. 템플릿 사용 안내 (표기 규칙)

표기 규칙은 CplwLwst_pgm_request.md 0장과 같습니다. 출처 약어:

| 약어(파일명) | 전체 경로 |
|---|---|
| CplwLwstAtchFileController.java 외 Java | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwstatchfile/ |
| CplwLwstAtchFileMapper.xml | blueit/cpms/src/main/resources/sqlmap/mappers/oracle/cplw/lwstatchfile/CplwLwstAtchFileMapper.xml |
| CplwLwstAtchFile.xml (validator) | blueit/cpms/src/main/resources/validator/cplw/lwstatchfile/CplwLwstAtchFile.xml |
| CplwLwstAtchFile{List,View,Regist}.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwstatchfile/ |
| CplwLwstView.jsp | blueit/cpms/WebContent/WEB-INF/jsp/cplw/lwst/CplwLwstView.jsp |
| INSERT_CPSOL_MENU.sql / CREATE_TB_CPSOL.sql | blueit/cpms/DATABASE/CPSOL/20.INSERT/, 10.CREATE_ORACLE/ |
| GenericController.java / GenericServiceImpl.java | blueit/cpms/src/main/java/com/tyli/cpms/cosy/generic/ |

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | CPMS(준법감시시스템) 전자정부→Spring Boot 전환 |
| 대상 시스템 | 다수 화면 공유 프로그램 — CplwLwstAtchFileController (사용 메뉴 2개) / 판결문 탭 |
| AS-IS 프레임워크 | 전자정부 표준프레임워크 2.x~3.x 계열 / Spring 3.2 / MyBatis |
| TO-BE 프레임워크 | Spring Boot 4.x 최신 GA / Spring Framework 7.x / Java 21 (정확한 버전은 작성 시점 확인 필요) |
| 프론트엔드 연계 | JSP 3개를 소송 상세 React 화면의 탭·모달로 전환 |
| 작성자 / 작성일 | Claude (자동 분석) / 2026-12-03 |
| 검토·승인자 | (미정) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-03 | Claude (자동 분석) | 최초 작성 |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CplwLwstAtchFileController(114줄), Service(8), ServiceImpl(16, protected 생성자), Mapper(13), VO(69), CplwLwstAtchFileMapper.xml(90줄, SQL 6개), validator(21줄), JSP 3개(184줄) |
| 제외 범위 | 소송 마스터, 공통 파일(/file/fileUpload.do, /file/fileList.do, 다운로드) — 의존 관계만 |
| 전환 원칙 | `/api/lawsuits/{lwstId}/judgments` 하위 리소스로 통합 |
| 전제 조건 | TB_CPLW_LWST_ATCH_FILE 스키마 변경 없음 |
| 제약 사항 | 판결문 파일은 개인정보·소송 민감 정보 포함 가능 → 파일 다운로드까지 접근 통제 |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 판결문(ATCH_FILE) | TB_CPLW_LWST_ATCH_FILE (테이블 주석 '소송 판결문 첨부파일'). PK (LWST_ID, ATCH_FILE_SN NUMBER(10)) (CREATE_TB_CPSOL.sql:L3260-3285) |
| 내용(ATCH_FILE_RM) | VARCHAR2(1000), 메시지 라벨 "내용" |
| UNITY_ID | 첨부문서ID → TB_COCM_FILE.UNITY_ID (1:N) |

## 2. AS-IS 시스템 현황

공통 기준선과 CplwLwst 2장을 따릅니다.

| 항목 | 내용 | 출처 |
|---|---|---|
| 세션 사용 | `@SessionAttributes(types=CplwLwstAtchFileVO.class)` + 마스터 세션 속성 참조 (부록 D.4) | CplwLwstAtchFileController.java:L25 |
| 소스 규모 | Java 5개 220줄 / 오버라이드 4개 / XML SQL 6개 / JSP 3개 | |
| 모듈 | com.tyli.cpms.cplw.lwstatchfile. CplwLwstServiceImpl이 Mapper 주입·deleteAll 호출 | blueit/cpms/src/main/java/com/tyli/cpms/cplw/lwst/CplwLwstServiceImpl.java:L10, L35-36, L52 |

## 3. 의존성·라이브러리 분석

공통 구조와 같음 (CplwLwst 3장). 엑셀 없음. 비공개 라이브러리 해당 없음.

## 4. 설정 분석

CplwLwst 4장과 같음. 고유: validator form `cplwLwstAtchFileVO` (CplwLwstAtchFile.xml:L8-20), 메시지 cpw.lw.lwstAtchFile.* (blueit/cpms/src/main/resources/message/message-common.properties:L2071-2078, msg.noAtchFile "판결문 제출 필수입니다.").

## 5. eGov 프레임워크 의존 코드 분석

| eGov 클래스/인터페이스 | 사용 형태 | 사용 위치 | 용도 | TO-BE 전환 방안 | 난이도 |
|---|---|---|---|---|---|
| GenericController | 상속 | CplwLwstAtchFileController.java:L26 | 상속 URL + 오버라이드 4개 | 제거 (부록 D.2) | 중 |
| GenericServiceImpl → EgovAbstractServiceImpl | 상속 | CplwLwstAtchFileServiceImpl.java:L10-14 | 기본 CRUD + comFile | 일반 @Service | 하 |
| @Mapper / EgovMap | 어노테이션·반환 | CplwLwstAtchFileMapper.java:L8-13, CplwLwstAtchFileMapper.xml:L24 | list | DTO | 하 |
| BaseException / EgovBizException | throws/catch | Controller 전반 | 예외 삼킴 | 업무 예외 | 하 |

공통컴포넌트: **첨부파일이 이 탭의 핵심 데이터**(FileService.comFile, 부록 D.5), 결재 연동 없음.

## 6. 데이터 접근 계층

### 6.1 DataSource

공통 dataSource 1개.

### 6.2 SQL Mapper 목록

| Mapper 파일 | 유형 | DAO 클래스 | SQL 수 | DB 종속 문법 | 전환 방안 | 난이도 | 출처 |
|---|---|---|---|---|---|---|---|
| sqlmap/mappers/oracle/cplw/lwstatchfile/CplwLwstAtchFileMapper.xml | MyBatis | CplwLwstAtchFileMapper | 6 (+sql 조각 1) | NVL, SUBSTR/TO_NUMBER, SYSDATE | 이관, 파일 조인 정리 | 하 | L1-90 |

| SQL id | 종류 | 대상 테이블 | 호출 위치 (URL / 메뉴) | 파라미터 | Oracle 종속 문법 | `${}` | 비고 | 출처 |
|---|---|---|---|---|---|---|---|---|
| lwstAtchFileColumns | sql 조각 | TB_CPLW_LWST_ATCH_FILE A, **TB_COCM_FILE B**(UNITY_ID), TB_COSY_CODE C1(심급) | list | - | - | 없음 | `B.FILE_ORGINL_NM FILE_NM`. UNITY_ID당 파일이 여러 개면 **판결문 1건이 파일 수만큼 중복 행**으로 나옴, 삭제 표시 파일 필터 없음(확인 필요) | L4-22 |
| list | select (EgovMap) | 위 | listAll.do(두 메뉴), ajaxListAll.do(미등록) | lwstId | - | 없음 | ORDER BY RGS_DT DESC | L24-30 |
| view | select (VO, resultType 소문자 `cplwLwstAtchFileVO` 별칭) | A, C1 (파일 조인 없음) | view.do, modify.do | lwstId, atchFileSn | - | 없음 | sql 조각 대신 컬럼 직접 나열 | L32-51 |
| insert | insert (+selectKey) | TB_CPLW_LWST_ATCH_FILE | insert.do (CPW) | lwstId(세션 마스터 값), instCdId, atchFileRm, unityId(comFile 채번), suserId | NVL(MAX(TO_NUMBER(SUBSTR(ATCH_FILE_SN,0))))+1, SYSDATE | 없음 | | L53-66 |
| update | update | 동일 | update.do (CPW) | 위 + **updUserId**, atchFileSn | SYSDATE | 없음 | PK 컬럼 SET. **UPD_USER_ID = #{updUserId}** → 직전 수정자 유지 | L68-79 |
| delete | delete | 동일 | ajaxDelete.do (미등록) | lwstId, atchFileSn(세션 VO) | - | 없음 | 파일(TB_COCM_FILE·물리 파일)은 남음 | L81-85 |
| deleteAll | delete | 동일 | CplwLwstServiceImpl.delete | lwstId | - | 없음 | 파일 남음 | L87-90 |

- `${}` 0건. XML에 없는 상속 id: save, duplchk, updateSttus.

### 6.3 트랜잭션

공통(GenericServiceImpl @Transactional). insert/update는 comFile("S")로 TB_COCM_FILE 저장(물리 파일 저장 포함) 후 DML — DB 롤백 시 이미 저장된 물리 파일은 남을 수 있음(확인 필요).

### 6.4 ID 채번·기타

| 항목 | AS-IS 방식 | 사용 테이블/시퀀스 | TO-BE 방안 |
|---|---|---|---|
| ATCH_FILE_SN | selectKey MAX+1 (lwstId별) | TB_CPLW_LWST_ATCH_FILE | 동시성 보장 채번 |
| UNITY_ID | FileService.comFile에서 unityIdService.getNextStringId()를 암호화(EgovFileScrty.getEncryptFile)해 채번 | (공통 파일 채번) | 공통 파일 API |

출처: blueit/cpms/src/main/java/com/tyli/cpms/cocm/file/FileServiceImpl.java:L80-101.

## 7. 웹 계층 (Controller·API)

### 7.1 Controller·URL 목록

`@RequestMapping("/cplw/lwstatchfile/*")` (CplwLwstAtchFileController.java:L24). 하위 5개 diff의 기준본이며 공통 구조는 CplwLwst 부록 D.2.

| Controller | URL | Method | 반환 유형 | 뷰/응답 | 호출 화면 (사용 메뉴) | TO-BE API | 전환 방식 | 출처 |
|---|---|---|---|---|---|---|---|---|
| **오버라이드** listAll | /cplw/lwstatchfile/listAll.do | GET(c:import) | String(JSP 조각) | CplwLwstAtchFileList, 모델 list (심급·내용·파일명) | CplwLwstView.jsp:L134-136 (두 메뉴) | GET /api/lawsuits/{lwstId}/judgments | 변경 | CplwLwstAtchFileController.java:L32-57 |
| 상속 ajaxListAll | ajaxListAll.do | POST(goAjax, 파라미터 없음) | jsonView | {list} | CplwLwstAtchFileList.jsp:L38 | 위와 동일 | 변경 | GenericController.java:L494-505 |
| **오버라이드** view | view.do | POST(goPopupPost) | String(뷰) | tilespopup CplwLwstAtchFileView (POPUP_TITLE 판결문 정보, 파일 목록·다운로드) | CplwLwstAtchFileList.jsp:L26-32 → CplwLwstView.jsp:L151-165 | GET /api/lawsuits/{lwstId}/judgments/{atchFileSn} | 변경 | CplwLwstAtchFileController.java:L59-76 |
| **오버라이드** regist / modify | regist.do, modify.do | POST | String(뷰) | tilespopup CplwLwstAtchFileRegist (multipart) | CplwLwstAtchFileList.jsp:L9, CplwLwstAtchFileView.jsp:L39-40 (calBtn) | (React 모달) | 제거 | CplwLwstAtchFileController.java:L78-105 |
| 상속 insert / update | insert.do, update.do | POST(multipart) | RedirectView → view.do | 검증(심급 필수, 내용 1000자) → comFile("S") → DML. 파일 1개 이상 필수는 **화면 JS에서만** 검사 | CplwLwstAtchFileRegist.jsp:L50-63 | POST / PUT (multipart 또는 파일 API 선업로드) | 변경 | GenericController.java:L308-367 |
| 상속 ajaxDelete | ajaxDelete.do | POST(goAjax, 파라미터 없음) | jsonView | 세션 VO 기준 삭제, **판결문 파일 미삭제** | CplwLwstAtchFileView.jsp:L59-67 | DELETE (파일 동시 삭제) | 변경 | GenericController.java:L669-687 |

(B) 추가 매핑 없음. (C) 상속 URL 문제는 CplwLwst 부록 D.7.

### 7.2 API 설계 원칙

CplwLwst 7.2와 같음. 고유: 판결문 1건 = 파일 N개 구조를 응답에서 중첩 배열로 표현(AS-IS의 중복 행 제거).

### 7.3 Interceptor·Filter·ArgumentResolver

공통. DISALLOWED_FIELDS 빈 배열 (CplwLwstAtchFileController.java:L107-112) → unityId를 임의 값으로 보내면 다른 문서의 첨부 묶음을 판결문에 연결 가능(확인 필요).

### 7.4 예외 처리

공통. 저장 실패 시 regist.do 재이동(선택 파일 유실) (CplwLwstAtchFileView.jsp:L54-56).

### 7.5 파일 업로드·다운로드·엑셀

| 기능 | AS-IS 구현 | 제한 | TO-BE 방안 |
|---|---|---|---|
| 판결문 업로드 | CplwLwstAtchFileRegist.jsp:L32-34 `/file/fileUpload.do` (pfileUnityId=unityId), 저장 시 comFile("S") | 확장자 제한 파라미터 없음. 1개 이상 필수는 JS(`selector_temp.getFileTotal()<1`, L53-55)만 | 공통 파일 API + 확장자 화이트리스트(PDF 등) + 서버 필수 검사 |
| 판결문 목록·다운로드 | CplwLwstAtchFileView.jsp:L30-32 `/file/fileList.do` | 다운로드 URL(fileDwld.do)의 권한·소송 단위 접근 검사는 공통 파일 프로그램 범위(확인 필요) | 다운로드 시 소송 조회 권한 확인 |
| 판결문 삭제 | 행 삭제·마스터 삭제 모두 파일 미삭제 (부록 D.5) | - | 행 삭제 시 파일 삭제 |
| 엑셀 | 없음 | - | - |

### 7.6 CORS·세션 (React 연계)

팝업 + `eval("opener.fn_ajaxAtchFileList()")` (CplwLwstAtchFileView.jsp:L50-53, L62-65) → React 모달. 세션 VO 제거.

## 8. 보안·인증·권한

### 8.1 인증·권한 현황

| 항목 | AS-IS | TO-BE 방안 | 출처 |
|---|---|---|---|
| 등록 자원 | CPW_040101_11, _13~_18 | 사용 API만 | INSERT_CPSOL_MENU.sql:L1143-1149 |
| 메뉴별 | CPW_040101 전부 / CPS_040101 _11, _13 | REQ-SEC-001 | L2520-2526, L2559-2560 |
| 미등록 URL | listAll.do, ajaxListAll.do, **ajaxDelete.do** 외 상속 ajax | 전부 권한 등록 또는 제거 | DATABASE grep 0건 |
| 민감 정보 접근 통제 | 판결문 목록·파일 조회에 부서·사용자 검사 없음 → 현업 메뉴 권한자 전원이 모든 소송 판결문 열람·다운로드 가능(다운로드 검사는 확인 필요) | 마스터 조회 범위 정책 + 파일 다운로드 권한 연동 | CplwLwstAtchFileMapper.xml:L24-51 |
| 쓰기 서버 검증 | 버튼 숨김만 | 마스터 쓰기 권한자만 | CplwLwstAtchFileView.jsp:L38-42 |
| 감사 | UPD_USER_ID = #{updUserId} | 현재 사용자 | CplwLwstAtchFileMapper.xml:L76 |

### 8.2 보안 취약점 점검

- [x] SQL Injection: `${}` 0건
- [ ] 접근 통제: 판결문 조회·다운로드 범위 무제한, ajax URL 미등록
- [ ] 권한 우회: 현업의 ajaxDelete 직접 호출 (부록 D.7)
- [ ] 파일 업로드: 확장자 제한 없음, 필수 첨부 서버 검증 없음
- [ ] 세션 의존 오기록 (부록 D.4)
- [ ] 입력 길이: atchFileRm 검증이 maxlength 1000(문자 수)인데 컬럼은 VARCHAR2(1000) → 한글 334자 초과 시 DB 오류 가능(바이트 기준 확인 필요) (CplwLwstAtchFile.xml:L12-19)

## 9. 배치·스케줄러

해당 없음 (lwstatchfile 패키지 org.quartz/@Scheduled 0건).

## 10. 외부 연계

해당 없음 (결재 무동작, 외부 호출 0건).

## 11. 로깅·예외·모니터링

공통 시스템 로그(CustomInterceptor). 파일 다운로드는 공통 로그 COM_004_007(fileDwld.do) 대상(blueit/cpms/src/main/java/com/tyli/cpms/cosy/util/CustomInterceptor.java:L62). 판결문 열람 감사 강화.

## 12. 빌드·배포·운영 환경

공통 기준선. 판결문 물리 파일 저장 경로·고아 파일 정리는 공통 파일 정책을 따름.

## 13. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 보안 | 판결문 다운로드 감사 로그 | 100% 기록 | 로그 점검 |
| NF-002 | 운영 | 삭제된 판결문의 물리 파일 잔존 | 0건 | 정리 배치/점검 |

## 14. 테스트·검증

### 14.1 검증 전략

| 단계 | 내용 | 기준 |
|---|---|---|
| 단위 | list(파일 다건 시 행 수), view, insert(파일 포함), update, delete, deleteAll | 정의된 기대값 |
| 메뉴별 | CPW 메뉴관리자 쓰기 / CPS 조회·다운로드 허용 범위 | 권한 매트릭스 |
| 파일 | 행 삭제·마스터 삭제 후 TB_COCM_FILE·물리 파일 | 잔존 0 |

### 14.2 요구사항 추적

| 요구사항 ID | 요구사항 내용 | 근거 (분석 항목) | 테스트 케이스 | 결과 |
|---|---|---|---|---|
| REQ-WEB-001 | 판결문 목록·상세·등록·수정·삭제를 `/api/lawsuits/{lwstId}/judgments`로 구현하고 두 메뉴가 같은 API를 쓴다 | 공유 현황, 7.1 | TC-WEB-001 | |
| REQ-WEB-002 | 판결문 1건에 파일 N개를 중첩 배열로 반환한다 (AS-IS 파일 조인 중복 행 제거) | 6.2 lwstAtchFileColumns | TC-WEB-002 | |
| REQ-WEB-003 | lwstId는 경로 파라미터로만 받는다 (세션 마스터 VO 의존 제거) | 부록 D.4 | TC-WEB-003 | |
| REQ-DAT-001 | CplwLwstAtchFileMapper.xml SQL 6개를 이관하고 결과가 AS-IS와 같아야 한다(중복 행 규칙 변경분 제외) | 6.2 | TC-DAT-001 | |
| REQ-DAT-002 | 판결문 행 삭제·소송 삭제 시 첨부(TB_COCM_FILE·물리 파일)를 함께 삭제한다 | 7.5 | TC-DAT-002 | |
| REQ-DAT-003 | UPD_USER_ID에 현재 사용자를 기록하고 ATCH_FILE_SN 채번 동시성을 보장한다 | 6.2, 6.4 | TC-DAT-003 | |
| REQ-SEC-001 | 판결문 쓰기는 CPW_040101 메뉴관리자만, 조회·다운로드는 조회 범위 정책 통과자만 허용한다 | 8.1 | TC-SEC-001 | |
| REQ-SEC-002 | 판결문 파일 다운로드 시 소속 소송의 조회 권한을 서버에서 확인한다 | 7.5, 8.1 | TC-SEC-002 | |
| REQ-SEC-003 | 업로드 확장자 화이트리스트와 첨부 1개 이상 필수를 서버에서 검증한다 | 7.5, 8.2 | TC-SEC-003 | |
| REQ-SEC-004 | 미등록 상속 URL을 두지 않고, unityId는 서버가 발급·검증한 값만 받는다 | 7.3, 8.1 | TC-SEC-004 | |

## 15. 리스크·미결 사항

### 15.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | **공유로 인한 변경 영향 — 마스터 의존**: 등록 lwstId·버튼이 마스터 세션 VO에 묶이고 마스터 삭제가 deleteAll 직접 호출. 마스터 변경 시 두 메뉴의 판결문 탭이 깨짐 | 상 | 중 | 마스터와 동시 전환 | |
| RSK-002 | **공유로 인한 변경 영향 — 공통 파일 의존**: 업로드·목록·다운로드가 공통 /file/* 프로그램에 의존. 공통 파일 API를 다른 업무 기준으로 바꾸면(UNITY_ID 채번, 권한) 두 메뉴의 판결문 기능이 함께 바뀜. 현업 메뉴에서 판결문 다운로드를 막는 정책을 공통 파일 쪽에 넣으면 다른 업무 첨부까지 영향 | 상 | 중 | 소송 단위 권한 검사를 소송 API에서 수행하고 파일 API는 위임 토큰 방식 검토 | |
| RSK-003 | 판결문 파일 고아화 누적 | 중 | 상 | REQ-DAT-002 + 기존 데이터 정리 | |

### 15.2 미결 사항

| No | 내용 | 관련 장 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 현업 메뉴의 판결문 열람·다운로드 허용 여부 (CplwLwst 미결 2) | 8.1 | 법무 업무 담당·정보보호 | | 미결 | |
| 2 | 공통 파일 다운로드(fileDwld.do)의 권한 검사 방식 | 7.5 | 개발팀 | | 미결 | |
| 3 | TB_COCM_FILE 삭제 표시 컬럼 존재 여부와 list 조인 필터 필요성 | 6.2 | 개발팀 | | 미결 | |
| 4 | 판결문 허용 확장자 | 7.5 | 업무 담당 | | 미결 | |

## 부록 A. 전환 매핑

| AS-IS | TO-BE |
|---|---|
| listAll.do / ajaxListAll.do | GET /api/lawsuits/{lwstId}/judgments (files[] 중첩) |
| view.do / modify.do | GET /api/lawsuits/{lwstId}/judgments/{atchFileSn} |
| insert.do / update.do (multipart + comFile) | POST / PUT + 공통 파일 API |
| ajaxDelete.do | DELETE (파일 동시 삭제) |

## 부록 B. 소스 분석 체크리스트

- [x] eGov 상속: GenericController/GenericServiceImpl, @Mapper, EgovMap
- [x] `${}` 0건 / Oracle: NVL, SUBSTR, SYSDATE
- [x] SQL 없는 상속 Mapper id: save, duplchk, updateSttus
- [x] 화면 제어만: 추가·수정·삭제 버튼, 첨부 필수 검사
- [x] DISALLOWED_FIELDS 빈 배열
- [x] 배치·외부 연계·결재: 없음

## 부록 C. 전환 작업 단계

CplwLwst_pgm_request.md 부록 C와 함께 진행. 고유: 공통 파일 API 연동 방식과 판결문 다운로드 권한 확정, 고아 파일 정리.
