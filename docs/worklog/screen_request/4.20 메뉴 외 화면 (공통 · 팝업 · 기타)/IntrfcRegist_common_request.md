# JSP → React 전환 요구사항 정의서 — IntrfcRegist (인터페이스 등록/수정)

> 근거: `blueit/docs/screen_analize.pdf` 4.20 메뉴 외 화면 — (2) 메뉴 미연결 업무 화면 No.14 · 구분 등록/수정  
> 템플릿: `blueit/docs/screen_request_template.md` · 소스 분석(`blueit/cpms`) 기반 자동 역분석 결과 — **전환 방식·우선순위·API 설계는 제안값이며 현업/설계 검토 후 확정**한다.

## 1. 문서 개요

### 1.1 프로젝트 정보

| 항목 | 내용 |
|---|---|
| 프로젝트명 | 준법지원시스템(CPMS, COMPLIANCE WARE) JSP → React 전환 |
| 대상 시스템 | 준법지원시스템 CPMS (eGovFrame 3.x · Spring MVC · Spring Security 3.2 · JSP/Apache Tiles · MyBatis · Oracle) |
| 전환 목표 기술 | React + TypeScript + Vite (확정 필요) |
| 백엔드 방식 | 기존 Spring Controller → Service → Mapper 재사용, REST API(JSON) 엔드포인트 신규 개발 (확정 필요) |
| 작성자 | (작성자 기입) |
| 작성일 | 2026-12-02 |
| 검토/승인자 | (기입) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-02 |  | 최초 작성 (소스 역분석 자동 생성) |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | 4.20 메뉴 외 화면 (2) 메뉴 미연결 업무 화면 No.14 — `/WEB-INF/jsp/cosy/intrfc/IntrfcRegist.jsp` 1본 |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) |
| 제외 범위 | 이 화면을 호출하는 업무 메뉴 화면 자체(각 메뉴 `*_screen_request.md`) |
| 전제 조건 | 공통 컴포넌트로 전환 시 사용하는 모든 업무 화면에 동일 적용 (사용처: 확인 필요) |
| 제약 사항 | - |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 인터페이스 구분방법 | 공통코드 COM_040 — 특수문자, 바이트 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| ETC014 | 인터페이스 등록/수정 | -(메뉴 외) | /WEB-INF/jsp/cosy/intrfc/IntrfcRegist.jsp | /cosy/intrfc/regist.do, /cosy/intrfc/modify.do | IntrfcController.regist(), IntrfcController.modify() | 등록·수정 | N | 유지 | 중 | 하 | 첨부파일 |

### 2.1 공통 레이아웃·Include 목록

| 파일 | 역할 | 사용 화면 수 | React 대응 |
|---|---|---|---|
| /WEB-INF/jsp/cocm/layout/layout.jsp | Tiles 기본 레이아웃(tilesbase/tilessub) | 전 화면(Tiles) | <MainLayout /> |
| /layout/incHead.do (IncHead.jsp) | 공통 CSS/JS 로딩, 메타 | 전 화면(Tiles) | index.html · 전역 스타일 |
| /layout/incHeader.do (IncHeader.jsp) | 상단 헤더(로그인 사용자·로그아웃) | 전 화면(Tiles) | <AppHeader /> |
| /layout/incTopMenuList.do (IncTopMenu.jsp) | 상단 GNB 메뉴 | 전 화면(Tiles) | <TopMenu /> |
| /layout/incLeftMenuList.do (IncLeftMenu.jsp) | 좌측 메뉴 | 전 화면(Tiles) | <SideMenu /> |
| /layout/incLocationList.do (IncLocation.jsp) | Location(브레드크럼) | 전 화면(Tiles) | <Breadcrumb /> |
| /layout/incBtn.do (IncBtn.jsp) | 권한(버튼유형)별 버튼 제어 | 전 화면(Tiles) | useAuth() · <AuthButton /> |
| /WEB-INF/jsp/cocm/layout/IncFooter.jsp | 하단 푸터 | 전 화면(Tiles) | <AppFooter /> |
| /WEB-INF/jsp/cocm/com/Common.jsp | 공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등) | 606 | 공통 유틸(utils) · <EmptyState /> |

## 3. 화면 상세 분석

### 3.1 [ETC014] 인터페이스 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | ETC014 / 인터페이스 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cosy/intrfc/IntrfcRegist.jsp (295 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | IntrfcController.regist → /cosy/intrfc/regist.do; IntrfcController.modify → /cosy/intrfc/modify.do |
| 호출 파라미터 | - |
| 화면 목적 | 인터페이스 등록/수정 — 메뉴에 직접 등록되지 않고 업무 화면에서 팝업·탭·부분화면·하위 화면으로 호출되는 인터페이스 등록/수정 화면이다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 인터페이스 명, 내용, 타입, 사용여부, 파일 경로, 파일 확장자, 파일 접두어, 파일 접미어, 필드 사용 여부, 필드 구분, 필드 바이트, 필드 명, 실행문 타입, 실행문 | 항목 14개 · 필수 11개 | cosy/intrfc/IntrfcRegist.jsp:L15-L216 |
| 버튼 영역 | 목록, 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/intrfc/IntrfcRegist.jsp:L220-L222 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 인터페이스 명 | intrfcNm | 텍스트 | Y | - | 최대 200 byte | ${intrfcVO.intrfcNm} | - | 입력 · 표 #1 L15 |
| 2 | 내용 | intrfcCn | 장문(textarea) | N | - | 최대 4000 byte | ${intrfcVO.intrfcCn} | - | 입력 · 표 #1 L15 |
| 3 | 타입 | intrfcTyCdId | 선택(콤보) | Y | 전체 | - | ${intrfcVO.intrfcTyCdId} | 코드조회: (COM_042) | 입력 · 표 #1 L15 |
| 4 | 사용여부 | useAt | 라디오 | Y | Y | - | ${intrfcVO.useAt} | - | 입력 · 표 #1 L15 |
| 5 | 파일 경로 | intrfcPath | 텍스트 | Y | - | - | ${intrfcVO.intrfcPath} | - | 입력 · 표 #1 L15 |
| 6 | 파일 확장자 | intrfcExtsn | 텍스트 | Y | - | - | ${intrfcVO.intrfcExtsn} | - | 입력 · 표 #1 L15 |
| 7 | 파일 접두어 | intrfcPrefix | 텍스트 | Y | - | - | ${intrfcVO.intrfcPrefix} | - | 입력 · 표 #1 L15 |
| 8 | 파일 접미어 | intrfcSuffixAt | 라디오 | Y | Y | - | ${intrfcVO.intrfcSuffixAt} | - | 입력 · 표 #1 L15 |
| 9 | 파일 접미어 | intrfcSuffixDay | 텍스트 | Y | - | - | ${intrfcVO.intrfcSuffixDay} | - | 입력 · 표 #1 L15 |
| 10 | 필드 사용 여부 | fieldHderAt | 체크박스 | N | Y | - | ${intrfcVO.fieldHderAt} | - | 입력 · 표 #1 L15 |
| 11 | 필드 사용 여부 | fieldDataAt | 체크박스 | N | Y | - | ${intrfcVO.fieldDataAt} | - | 입력 · 표 #1 L15 |
| 12 | 필드 사용 여부 | fieldTrlerAt | 체크박스 | N | Y | - | ${intrfcVO.fieldTrlerAt} | - | 입력 · 표 #1 L15 |
| 13 | 필드 구분 | fieldSprtr | 텍스트 | Y | - | 최대 5자 | ${intrfcVO.fieldSprtr} | - | 입력 · 표 #1 L15 |
| 14 | 필드 구분 | fieldCdId | 선택(콤보) | Y | 전체 | - | ${intrfcVO.fieldCdId} | 코드조회: (COM_040) | 입력 · 표 #1 L15 |
| 15 | 필드 바이트 | fieldByte | 텍스트 | Y | - | - | ${intrfcVO.fieldByte} | - | 입력 · 표 #1 L15 |
| 16 | 필드 명 | fieldNm | 텍스트 | Y | - | - | ${intrfcVO.fieldNm} | - | 입력 · 표 #1 L15 |
| 17 | 실행문 타입 | intrfcExecutCdId | 선택(콤보) | Y | - | - | ${intrfcVO.intrfcExecutCdId} | 코드조회: (COM_043) | 입력 · 표 #1 L15 |
| 18 | 실행문 | intrfcExecut | 장문(textarea) | N | - | - | ${intrfcVO.intrfcExecut} | - | 입력 · 표 #1 L15 |
| 19 | _fieldHderAt | _fieldHderAt | hidden | - | - | - | ${intrfcVO._fieldHderAt} | - | 화면 간 전달 값 · L130 |
| 20 | _fieldDataAt | _fieldDataAt | hidden | - | - | - | ${intrfcVO._fieldDataAt} | - | 화면 간 전달 값 · L134 |
| 21 | _fieldTrlerAt | _fieldTrlerAt | hidden | - | - | - | ${intrfcVO._fieldTrlerAt} | - | 화면 간 전달 값 · L138 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | form submit(POST) | /cosy/intrfc/list.do / goAction | 페이지 새로고침(목록 재조회) | cosy/intrfc/IntrfcRegist.jsp:L220 |
| 2 | 저장 | click | 저장 | form submit(POST) | /cosy/intrfc/insert.do, /cosy/intrfc/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cosy/intrfc/IntrfcRegist.jsp:L222, cosy/intrfc/IntrfcRegist.jsp:L258 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:choose>/<c:when> | <c:when test="${empty intrfcVO.intrfcId}"> | 데이터 존재 여부에 따른 표시 — empty intrfcVO.intrfcId | 삼항 연산자/switch 렌더링 | L7 |
| JSTL <c:choose>/<c:when> | <c:when test="${empty intrfcVO.intrfcExtsn}"> | 데이터 존재 여부에 따른 표시 — empty intrfcVO.intrfcExtsn | 삼항 연산자/switch 렌더링 | L74 |
| JSTL <c:choose>/<c:when> | <c:when test="${(intrfcVO.intrfcSuffixAt == 'Y' \|\| empty intrfcVO.intrfcSuffixAt)}"> | 데이터 존재 여부에 따른 표시 — (intrfcVO.intrfcSuffixAt == 'Y' \|\| empty intrfcVO.intrfcSuff | 삼항 연산자/switch 렌더링 | L104 |
| JSTL <c:choose>/<c:when> | <c:when test="${empty intrfcVO.fieldSprtr}"> | 데이터 존재 여부에 따른 표시 — empty intrfcVO.fieldSprtr | 삼항 연산자/switch 렌더링 | L151 |
| JSTL <c:choose>/<c:when> | <c:when test="${intrfcVO.fieldCdId == 'COM_040_002'}"> | 업무 상태(코드)에 따른 표시 분기 — intrfcVO.fieldCdId == 'COM_040_002'(바이트) | 삼항 연산자/switch 렌더링 | L159 |
| JSTL <c:choose>/<c:when> | <c:when test="${(intrfcVO.fieldCdId == 'COM_040_001' \|\| empty intrfcVO.fieldCdId)}"> | 업무 상태(코드)에 따른 표시 분기 — (intrfcVO.fieldCdId == 'COM_040_001'(특수문자) \|\| empty intrfcVO | 삼항 연산자/switch 렌더링 | L175 |
| JSTL <c:choose>/<c:when> | <c:when test="${registFlag == 'insert'}"> | 조건부 표시 — registFlag == 'insert' | 삼항 연산자/switch 렌더링 | L288 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L11 |
| JSTL <c:set> | <c:set var="extsnTemp" value="sam"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L75 |
| JSTL <c:set> | <c:set var="extsnTemp" value="${intrfcVO.intrfcExtsn }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L78 |
| JSTL <c:set> | <c:set var="setVal" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L104 |
| JSTL <c:set> | <c:set var="setVal" value="display:none;"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L105 |
| JSTL <c:set> | <c:set var="sprtrTemp" value="^"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L152 |
| JSTL <c:set> | <c:set var="sprtrTemp" value="${intrfcVO.fieldSprtr}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L155 |
| JSTL <c:set> | <c:set var="setVal1" value="display:none;"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L160 |
| JSTL <c:set> | <c:set var="setVal1" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L163 |
| JSTL <c:set> | <c:set var="setVal2" value="display:none;"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L176 |
| JSTL <c:set> | <c:set var="setVal2" value=""> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L179 |
| JSTL <c:set> | <c:set var="setUrl" value="/cosy/intrfc/insert.do"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L288 |
| JSTL <c:set> | <c:set var="setUrl" value="/cosy/intrfc/update.do"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L289 |
| <spring:message> | 다국어 메시지 키 34건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L25 |
| <form:form> | <form:form commandName="intrfcVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| 커스텀 태그 <ct:comm> | <ct:comm id="intrfcTyCdId" queryKey="" paramVal="COM_042"> | 공통코드 COM_042(인터페이스 타입) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_042" /> + /api/codes/COM_042 | L44 |
| 커스텀 태그 <ct:comm> | <ct:comm id="fieldCdId" queryKey="" paramVal="COM_040"> | 공통코드 COM_040(인터페이스 구분방법) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_040" /> + /api/codes/COM_040 | L149 |
| 커스텀 태그 <ct:comm> | <ct:comm id="intrfcExecutCdId" queryKey="" paramVal="COM_043"> | 공통코드 COM_043(인터페이스 실행문 방법) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="COM_043" /> + /api/codes/COM_043 | L204 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="intrfcVO" staticJavascript="false" xhtml="true" cdata="fal | Commons Validator 클라이언트 검증 스크립트 생성(intrfcVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L220 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L259 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L267 |

화면 스크립트 함수: `fn_suffixAt()` L230 — 접미어 사용여부, `fn_changeFieldCdId()` L240 — 필드 구분 변경, `fn_cintrfcExecutCdId()` L253 — 실행문 타입 변경, `fn_save()` L258 — 저장

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| IntrfcList (/cosy/intrfc/list.do) | 이동 | form 값 | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cosy/intrfc/insert.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cosy/intrfc/update.do) | 처리 | form 값 | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-ETC014-001 | FN | 인터페이스 명, 내용, 타입, 사용여부, 파일 경로, 파일 확장자, 파일 접두어, 파일 접미어, 필드 사용 여부, 필드 구분, 필드 바이트, 필드 명, 실행문 타입, 실행문 항목을 입력·수정해야 한다 (필수: 인터페이스 명, 타입, 사용여부, 파일 경로, 파일 확장자, 파일 접두어, 파일 접미어, 필드 구분, 필드 바이트, 필드 명, 실행문 타입). | 유지 | 중 | ② 표 #1, ③ |
| REQ-FN-ETC014-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/intrfc/list.do). | 유지 | 중 | ④-1 |
| REQ-FN-ETC014-003 | FN | [저장] 기능을 제공해야 한다 — 저장 (/cosy/intrfc/insert.do, /cosy/intrfc/update.do). | 유지 | 중 | ④-2 |
| REQ-UI-ETC014-004 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-ETC014-005 | DT | 화면에서 사용하는 서버 요청 5건(/cosy/intrfc/regist.do, /cosy/intrfc/modify.do, /cosy/intrfc/insert.do, /cosy/intrfc/list.do 외)을 REST API로 제공한다. | 신규 | 중 | 4.1, 4.2 |
| REQ-BR-ETC014-006 | BR | 필수 항목(인터페이스 명, 타입, 사용여부, 파일 경로, 파일 확장자, 파일 접두어, 파일 접미어, 필드 구분, 필드 바이트, 필드 명, 실행문 타입) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 중 | ③, 6.2 |
| REQ-SC-ETC014-007 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 중 | ④, 7.1 |
| REQ-FN-ETC014-008 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 중 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | ETC014 | /cosy/intrfc/regist.do | POST | 화면 진입(GET/POST) | intrfcNm, intrfcCn, intrfcTyCdId, useAt, intrfcPath, intrfcExtsn, intrfcPrefix, intrfcSuffixAt 외 10 | ModelAndView → IntrfcRegist | IntrfcController.regist (GenericController) | 등록 화면 |
| 2 | ETC014 | /cosy/intrfc/modify.do | POST | 화면 진입(GET/POST) | intrfcNm, intrfcCn, intrfcTyCdId, useAt, intrfcPath, intrfcExtsn, intrfcPrefix, intrfcSuffixAt 외 10 | ModelAndView → IntrfcRegist | IntrfcController.modify (GenericController) | 수정 화면 |
| 3 | ETC014 | /cosy/intrfc/insert.do | POST | form submit(POST) | intrfcNm, intrfcCn, intrfcTyCdId, useAt, intrfcPath, intrfcExtsn, intrfcPrefix, intrfcSuffixAt 외 10 | redirect / ModelAndView | IntrfcController.insert (GenericController) | 등록 처리 |
| 4 | ETC014 | /cosy/intrfc/list.do | POST | form submit(POST) | intrfcNm, intrfcCn, intrfcTyCdId, useAt, intrfcPath, intrfcExtsn, intrfcPrefix, intrfcSuffixAt 외 10 | ModelAndView → IntrfcList | IntrfcController.list (GenericController) | 목록 조회 |
| 5 | ETC014 | /cosy/intrfc/update.do | POST | form submit(POST) | intrfcNm, intrfcCn, intrfcTyCdId, useAt, intrfcPath, intrfcExtsn, intrfcPrefix, intrfcSuffixAt 외 10 | redirect / ModelAndView | IntrfcController.update (GenericController) | 수정 처리 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| ETC014 | extsnTemp, intrfcVO, msgSuffix, registFlag, setUrl, setVal, setVal1, setVal2, sprtrTemp | /api/cosy/intrfc/{id} | GET | path: id | { intrfcVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| ETC014 | /cosy/intrfc/insert.do | /api/cosy/intrfc | POST | IntrfcRegistReq(JSON) | { id } | - | 백엔드팀(미정) | 미개발 |
| ETC014 | /cosy/intrfc/update.do | /api/cosy/intrfc/{id} | PUT | IntrfcRegistReq(JSON) | { id } | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_040 | 인터페이스 구분방법 | JSP/JS에 코드값 하드코딩(COM_040_001 등) | /api/codes/COM_040 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| ETC014 | 첨부파일 업로드 | multipart form submit + c:import /file/fileUpload.do (egovMultiFile.js, FileController) | CommonsMultipartResolver maxUploadSize 미설정(주석 처리) — 제한 확인 필요 | FormData 업로드 API + <FileUpload /> |

## 5. 백엔드 전환 요건 (JSP 내 DB 직접 접근)

JSP가 스크립틀릿 JDBC, JSTL SQL 태그, DAO 직접 호출 등으로 DB에 접근하는 코드는 React로 옮길 수 없으므로 백엔드 API로 전환한다. 본 장은 대상 화면의 탐지 결과와 테이블 CRUD를 정리한다.

### 5.1 탐지 기준

| 유형 | 탐지 패턴 (검색 키워드) | 비고 | 탐지 결과 |
|---|---|---|---|
| 스크립틀릿 JDBC | java.sql · DriverManager · PreparedStatement · ResultSet · bStatementbs+w+s*= | 가장 흔한 유형 | 0건 |
| JSTL SQL 태그 | <sql:w+ | taglib .../jstl/sql | 0건 |
| JNDI DataSource | InitialContexts*(s*)s*.lookup |  | 0건 |
| 저장 프로시저 | CallableStatement · {s*calls+w+ |  | 0건 |
| DAO·Mapper 직접 호출 | news+w+DAOs*( · SqlSession · getBeans*( | 서비스 계층을 건너뜀 | 0건 |
| 처리 전용 JSP | request.getParameters*(.*?(sendRedirect · executeUpdate) | form action을 따라가며 찾음 | 0건 |
| 접속 정보 하드코딩 | jdbc:w+: · passwords*=s*"[^"]+" | 보안 이슈로 함께 기록 | 0건 |

### 5.2 DB 직접 접근 목록

해당 없음 — 대상 JSP 1본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

| 테이블 | 설명 | ETC014 | 비고 |
|---|---|---|---|
| TB_COSY_INTFRC | 인터페이스 관리 | C, R, U, D |  |
| TB_COSY_CODE | 공통 코드 | R |  |
| TB_COSY_PSN_USER | 사용자 | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| ETC014 | IntrfcController | IntrfcServiceImpl | IntrfcMapper | cosy/intrfc/IntrfcMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cosy/intrfc/{id} | path: id | IntrfcController.regist → IntrfcServiceImpl → IntrfcMapper | { intrfcVO } 상세 필드 | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/intrfc | IntrfcRegistReq(JSON) | IntrfcController.insert → IntrfcServiceImpl → IntrfcMapper | { id } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cosy/intrfc/{id} | IntrfcRegistReq(JSON) | IntrfcController.update → IntrfcServiceImpl → IntrfcMapper | { id } | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

※ BE ID '-' : JSP 내 DB 직접 접근이 아닌 기존 서비스 계층 재사용 API (4.2 매핑표와 동일)

### 5.6 백엔드 전환 요구사항

| 요구사항 ID | 요구사항 내용 | 근거 BE ID | 우선순위 | 비고 |
|---|---|---|---|---|
| - | JSP 내 DB 직접 접근이 없으므로 별도 BE 전환 요구사항 없음. 기존 Controller의 ModelAndView 반환을 JSON 응답(@RestController/@ResponseBody)으로 추가 제공한다. | - | 상 | 4.2, 5.5 참조 |

### 5.7 백엔드 전환 체크리스트

- [ ] 문자열 연결 SQL을 바인딩 변수(#{}, ?)로 바꿨다 — 해당 없음(JSP 내 SQL 없음) · Mapper XML의 `${}` 사용 여부 확인
- [ ] JSP의 수동 commit/rollback을 서비스 계층 트랜잭션(@Transactional)으로 옮겼다 — 해당 없음(JSP 내 SQL 없음)
- [ ] JSP에서 화면 분기로만 막던 권한을 API에서도 검증한다
- [ ] 서버 측 입력값 검증(@Valid)을 추가했다 (현행 Commons Validator 규칙 이관)
- [ ] JSP·설정에 하드코딩된 DB 접속 정보를 제거했다 — 해당 없음(JSP 내 SQL 없음)
- [ ] Connection·ResultSet 미반환(누수) 코드가 신규 코드에 남지 않았다 — 해당 없음(JSP 내 SQL 없음)
- [ ] 이력·감사 로그 기록이 현행과 같다
- [ ] 코드→명칭 변환, 합계 계산 같은 가공 로직의 위치(백엔드/프론트)를 정했다
- [ ] 대량 조회에 페이징·정렬 조건을 추가했다
- [ ] 현행 JSP 결과와 신규 API 결과를 같은 조건으로 비교 검증했다

## 6. 비즈니스 규칙 및 유효성 검증

### 6.1 비즈니스 규칙

| 규칙 ID | 화면 ID | 규칙 내용 | 적용 위치 (현행) | 적용 위치 (전환 후) | 출처 |
|---|---|---|---|---|---|
| BR-001 | ETC014 | 업무 상태(코드)에 따른 표시 분기 — intrfcVO.fieldCdId == 'COM_040_002'(바이트) | JSP <c:when> | API 응답 상태값 기준 렌더링 | cosy/intrfc/IntrfcRegist.jsp:L159 |
| BR-002 | ETC014 | 업무 상태(코드)에 따른 표시 분기 — (intrfcVO.fieldCdId == 'COM_040_001'(특수문자) \|\| empty intrfcVO | JSP <c:when> | API 응답 상태값 기준 렌더링 | cosy/intrfc/IntrfcRegist.jsp:L175 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 인터페이스 명(intrfcNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |
| 타입(intrfcTyCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |
| 사용여부(useAt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |
| 파일 경로(intrfcPath) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |
| 파일 확장자(intrfcExtsn) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |
| 파일 접두어(intrfcPrefix) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |
| 파일 접미어(intrfcSuffixAt,intrfcSuffixDay) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |
| 필드 구분(fieldSprtr,fieldCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |
| 필드 바이트(fieldByte) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |
| 필드 명(fieldNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |
| 실행문 타입(intrfcExecutCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cosy/intrfc/IntrfcRegist.jsp:L15 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | n은(는) 필수 입력값입니다. | alert() → Toast | cosy/intrfc/IntrfcRegist.jsp:L267 |
| MSG-002 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cosy/intrfc/IntrfcRegist.jsp:L286 |
| MSG-003 | 서버 | 사용여부 (common.useAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-004 | 서버 | 필드 바이트 (intrfc.fieldByte) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 필드 구분 (intrfc.fieldCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 데이터 (intrfc.fieldDataAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 헤더 (intrfc.fieldHderAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 필드 명 (intrfc.fieldNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 구분자 (intrfc.fieldSprtr) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 트레일러 (intrfc.fieldTrlerAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 인터페이스 (intrfc.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 내용 (intrfc.intrfcCn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 실행문 (intrfc.intrfcExecut) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 실행문 타입 (intrfc.intrfcExecutCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 파일 확장자 (intrfc.intrfcExtsn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 인터페이스 ID (intrfc.intrfcId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 인터페이스 명 (intrfc.intrfcNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 파일 경로 (intrfc.intrfcPath) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 파일 접두어 (intrfc.intrfcPrefix) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 파일 접미어 (intrfc.intrfcSuffixAt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 계산일자 (intrfc.intrfcSuffixDay) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 타입 (intrfc.intrfcTyCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 수동실행이 실패했습니다. (intrfc.msg.execut.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-024 | 서버 | 수동실행이 정상적으로 수행되었습니다. (intrfc.msg.execut.success) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-025 | 서버 | 인터페이스 선택 (intrfc.popup.title) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 일반 사용자 | 관리자 | 현행 제어 위치 | 출처 |
|---|---|---|---|---|
| [목록] 버튼 | 버튼유형 권한 보유 시 | O | IncBtn 버튼유형 조회 | cosy/intrfc/IntrfcRegist.jsp:L220 |
| [저장] 버튼 | 버튼유형 권한 보유 시 | O | IncBtn 버튼유형 저장 | cosy/intrfc/IntrfcRegist.jsp:L222 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 0곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: _fieldDataAt, _fieldHderAt, _fieldTrlerAt
- [ ] 프론트 권한 제어와 별도로 API 단에서 권한을 검증하는지 확인 (현행 URL 자원 권한 TB_COSY_RSC 유지)
- [ ] 개인정보 마스킹 위치 — 개인정보 추정 필드: 미검출

## 8. React UI/UX 요구사항

### 8.1 기술 스택

| 영역 | 선정 기술 | 비고 |
|---|---|---|
| 프레임워크 | React + Vite (제안) | SPA, 기존 Spring은 API 서버 |
| 언어 | TypeScript |  |
| 라우팅 | React Router (제안) | 8.2 |
| 서버 상태 | TanStack Query (제안) | 현행 동기 Ajax 대체 |
| 클라이언트 상태 | Zustand (제안) | 사용자·권한·메뉴 |
| 폼·검증 | React Hook Form + Zod (제안) | Commons Validator 규칙 이관 |
| UI 라이브러리 | 사내 디자인 시스템 / MUI / Ant Design 중 선정 | 현행 Bootstrap 3 기반 |
| 그리드 | AG Grid / TanStack Table 중 선정 | 정렬(orderNm)·페이징·체크박스 지원 필요 |
| 차트 | 해당 시 선정 | 현행 echarts·Chart.js·jqPlot |

### 8.2 라우팅 설계

| 화면 ID | 현행 URL | 신규 Route | 레이아웃 | 권한 | 비고 |
|---|---|---|---|---|---|
| ETC014 | /cosy/intrfc/regist.do, /cosy/intrfc/modify.do | /cosy/intrfc/new , /cosy/intrfc/:id/edit | MainLayout | 호출 메뉴 권한 상속 | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <ConfirmModal /> | confirm() | ETC014 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 태그 | ETC014 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | ETC014 |  |
| 업무 | <IntrfcRegist /> | cosy/intrfc/IntrfcRegist.jsp | ETC014 | 등록·수정 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | ETC014 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | ETC014 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |

함께 검토할 개선 관점: 로딩·빈 상태·오류 표시, 반응형, 키보드 조작, 일괄 처리, 검색 조건 유지, 알림(Toast) 표준화

## 9. 비기능 요구사항

| ID | 구분 | 요구사항 | 기준 값 | 검증 방법 |
|---|---|---|---|---|
| NF-001 | 성능 | 첫 화면 로딩 시간 | LCP 2.5초 이하 (제안) | Lighthouse |
| NF-002 | 성능 | 목록 조회 응답 | 1초 이하 (제안, 데이터 규모 확인 필요) | API 응답시간 측정 |
| NF-003 | 브라우저 | 지원 브라우저 | Chrome, Edge 최신 2개 버전 (제안) | 크로스 브라우저 테스트 |
| NF-004 | 해상도 | 최소 해상도 | 1280×720 (제안) | 화면 점검 |
| NF-005 | 접근성 | 웹 접근성 | KWCAG 2.2 AA (제안) | 접근성 점검 도구 |
| NF-006 | 다국어 | 지원 언어 | 한국어, 영어 (현행 message-common / message-common_en) | i18n 리소스 점검 |
| NF-007 | 로깅 | 프론트 오류 수집 | Sentry 등 (제안) | 오류 수집 대시보드 |
| NF-008 | 보안 | 권한 없는 API 호출 차단 | 403 응답, 메뉴 자원 권한 동일 | 권한별 테스트 |

## 10. 전환 리스크, 미결 사항, 검수 기준

### 10.1 리스크

| ID | 리스크 | 영향 | 발생 가능성 | 대응 방안 | 담당 |
|---|---|---|---|---|---|
| RSK-001 | JSP 안에 숨은 비즈니스 로직(c:if 상태 분기 등)이 누락됨 | 상 | 중 | ⑤ 서버측 로직 목록 전수 검토, 현업 검증 |  |
| RSK-002 | API 개발 일정 지연 | 상 | 중 | Mock API(MSW)로 병행 개발 |  |
| RSK-003 | 구·신 화면 병행 운영 중 세션 공유 문제 | 중 | 중 | 세션/토큰 공유 방식 사전 결정 |  |
| RSK-004 | JSP에 흩어진 SQL·트랜잭션 처리가 백엔드 전환 때 누락됨 | 상 | 하 | 5.1 탐지 결과 0건 — Mapper/서비스 계층 재사용, 5.3 CRUD 매트릭스로 교차 확인 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | ETC014 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |
| 5 | 첨부파일 용량·확장자 제한 기준 (현행 maxUploadSize 미설정) | 4.4 | 현업·보안 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| ETC014 | REQ-FN-ETC014-001 — 인터페이스 명, 내용, 타입, 사용여부, 파일 경로, 파일 확장자, 파일 접두어, 파일 접미어, 필드 사용 여부, 필드 구분, 필드 바이트, 필드 명, 실행문 타 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC014 | REQ-FN-ETC014-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cosy/intrfc/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC014 | REQ-FN-ETC014-003 — [저장] 기능을 제공해야 한다 — 저장 (/cosy/intrfc/insert.do, /cosy/intrfc/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC014 | REQ-BR-ETC014-006 — 필수 항목(인터페이스 명, 타입, 사용여부, 파일 경로, 파일 확장자, 파일 접두어, 파일 접미어, 필드 구분, 필드 바이트, 필드 명, 실행문 타입) 입력 검증 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC014 | REQ-SC-ETC014-007 — 버튼유형(COM_020) 권한에 따라 [목록, 저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC014 | REQ-FN-ETC014-008 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

- [ ] 모든 요구사항 ID가 테스트 시나리오와 연결되어 있다
- [ ] 현행과 신규 화면의 조회 결과가 같다 (데이터 정합성)
- [ ] 권한별 노출·차단이 현행과 같다
- [ ] 현업 담당자가 검수에 서명했다

## 부록 A. JSP → React 변환 매핑표

| JSP / 현행 | React 대응 |
|---|---|
| <c:if>, <c:choose> | 조건부 렌더링 (&&, 삼항 연산자) |
| <c:forEach> | array.map() + key |
| ${model.attr} (EL) | API 응답 → state / props |
| <fmt:formatNumber>, <fmt:formatDate> | Intl.NumberFormat, date-fns/dayjs 유틸 |
| <spring:message> | i18n 라이브러리 (react-i18next) |
| <form:form>, form submit | React Hook Form + API 호출 |
| <jsp:include>, Tiles, SiteMesh | 레이아웃 컴포넌트, 공통 컴포넌트 |
| sessionScope, request.getAttribute | 사용자 정보 API + 전역 상태 |
| hidden 필드로 값 전달 | state, URL 파라미터 |
| window.open 팝업 + opener | 모달 컴포넌트 + 콜백 prop |
| location.href 이동 | useNavigate() / <Link> |
| $.ajax | fetch/axios + TanStack Query |
| jQuery DOM 조작 ($('#id').show()) | state 변경으로 다시 렌더링 |
| alert / confirm | Toast / 확인 모달 |
| 전역 JS 변수 | 컴포넌트 state, 전역 store |
| 서버 측 페이징 (page 파라미터) | API 페이징 + URL 쿼리 동기화 |
| 스크립틀릿 JDBC (Connection, PreparedStatement) | 백엔드 Controller → Service → Mapper + React에서 API 호출 |
| <sql:query>, <sql:update> | 백엔드 Mapper SQL + REST API |
| JSP 수동 commit() / rollback() | 백엔드 @Transactional |
| 처리 전용 JSP (xxx_proc.jsp) | 백엔드 POST/PUT/DELETE API + React 저장 후 화면 이동 |
| JSP 안의 코드→명칭 if문 변환 | 백엔드 응답에 명칭 포함, 또는 공통 코드 API |
| (본 시스템) goAction(url, form) — common.js | React Router 이동 / API 호출 후 navigate |
| (본 시스템) goAjax / goAjaxSubmit — common.js (동기 POST, JSON) | axios + TanStack Query (비동기) |
| (본 시스템) <ct:comm> 공통코드 커스텀 태그 | <CodeSelect group="..." /> + /api/codes/{group} |
| (본 시스템) goFindUserPopup / goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect 콜백 |
| (본 시스템) <validator:javascript> (Commons Validator) | Zod 스키마 + 서버 @Valid |
| (본 시스템) IncBtn 버튼유형(COM_020) 권한 제어 | useAuth() 훅 + <AuthButton btnType="..." /> |

## 부록 B. 코드 분석 체크리스트

**JSP 파일**

- [x] 상단 `<%@ page %>`, `<%@ taglib %>`, `<%@ include %>` 지시어 (Common.jsp 공통 taglib)
- [x] 스크립틀릿(`<% %>`, `<%= %>`)에 들어 있는 로직 — ⑤
- [x] JSTL·EL로 출력하는 모델 속성 목록 — ③, 4.2
- [x] 커스텀 태그(.tld: BITTag·BITMessage·BITFunction) 사용 여부 — ⑤
- [x] 권한·세션 분기 조건 — ⑤, 7.1
- [x] hidden 필드와 그 용도 — ③
- [x] 인라인 `<script>`와 onclick 같은 인라인 이벤트 — ④, ⑥
- [x] DB 직접 접근 코드 (5.1 탐지 기준의 키워드로 전체 검색) → 5장 — 0건
- [x] form action이 다른 JSP를 가리키는 경우의 DB 반영 로직 — 해당 없음(Controller 경유)

**JS 파일**

- [x] 이벤트 바인딩 목록 (인라인 onclick/onchange) — ④
- [x] Ajax 호출 URL·파라미터·성공/실패 처리 — ④, 4.1
- [x] 입력값 검증 함수 — 6.2
- [ ] 전역 변수와 공통 함수 의존성 (common.js goAction/goAjax 등 상세 동작은 공통 분석 필요)
- [ ] 외부 라이브러리와 버전 (jquery-1.11.3, bootstrap 3, zebra_datepicker 등 — 전체 목록 확정 필요)

**서버 측 (함께 확인)**

- [x] 컨트롤러 매핑, 모델에 담는 속성 — 2장, 4.1
- [ ] Interceptor·Filter의 권한·로그 처리 (context-security.xml, 메뉴 자원 권한 — 상세 확인 필요)
- [x] 서비스 계층의 비즈니스 규칙 — 6.1
- [x] 화면 전용 SQL(MyBatis mapper) 조회 조건 — 5.3, 5.4 Mapper XML 목록

