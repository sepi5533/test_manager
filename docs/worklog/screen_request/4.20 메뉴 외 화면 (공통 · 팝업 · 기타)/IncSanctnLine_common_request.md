# JSP → React 전환 요구사항 정의서 — IncSanctnLine (결재선 부분화면(Include))

> 근거: `blueit/docs/screen_analize.pdf` 4.20 메뉴 외 화면 — (2) 메뉴 미연결 업무 화면 No.22 · 구분 Include  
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
| 포함 범위 | 4.20 메뉴 외 화면 (2) 메뉴 미연결 업무 화면 No.22 — `/WEB-INF/jsp/cosy/sanctn/IncSanctnLine.jsp` 1본 |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) |
| 제외 범위 | 이 화면을 호출하는 업무 메뉴 화면 자체(각 메뉴 `*_screen_request.md`) |
| 전제 조건 | 공통 컴포넌트로 전환 시 사용하는 모든 업무 화면에 동일 적용 (사용처: cobz/oath/OathPlanRegist.jsp, cobz/qustnr/QustnrPlanRegist.jsp, cosy/mndt/MndtRegist.jsp, cpad/acptnc/CpadAcptncRegist.jsp, cpad/dlbrtsttus/CpadDlbrtsttusRegist.jsp) |
| 제약 사항 | - |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 결재자 구분 | 공통코드 COM_008 — 기안, 결재, 검토, 합의 |
| 결재자 상태 | 공통코드 COM_009 — 대기, 회수, 진행, 반려, 완료 |
| 결재자 처리 상태 | 공통코드 COM_010 — 결재, 전결, 반려, 회수, 승인반려 |
| 결재선유형 | 공통코드 COM_017 — 업무담당자, 부서장, 부서담당자, 직급, 직책, 직위 |
| 담당자구분 | 공통코드 COM_904 — 책임자, 정, 부 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| ETC022 | 결재선 부분화면(Include) | COM_020301 결재관리 > 결재문서관리; COM_910101 결재함 > 결재 대기문서; COM_910102 결재함 > 결재(진행,참조)현황; COM_910103 결재함 > 결재선 그룹 관리; COM_920101 결재함 > 결재 대기문서; COM_920102 결재함 > 결재(진행,참조)현황 | /WEB-INF/jsp/cosy/sanctn/IncSanctnLine.jsp | /sanctn/incSanctnLine.do | SanctnController.incSanctnLine() | 부분화면(Include) | N | 개선(공통 컴포넌트) | 중 | 상 | 전자결재 |

### 2.1 공통 레이아웃·Include 목록

_해당 없음_

## 3. 화면 상세 분석

### 3.1 [ETC022] 결재선 부분화면(Include)

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | ETC022 / 결재선 부분화면(Include) |
| JSP 경로 | /WEB-INF/jsp/cosy/sanctn/IncSanctnLine.jsp (589 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | - |
| 진입 경로 | SanctnController.incSanctnLine → /sanctn/incSanctnLine.do; c:import: cobz/oath/OathPlanRegist.jsp; c:import: cobz/qustnr/QustnrPlanRegist.jsp; c:import: cosy/mndt/MndtRegist.jsp |
| 호출 파라미터 | sanctnKndId |
| 화면 목적 | 결재선 부분화면(Include) — 메뉴에 직접 등록되지 않고 업무 화면에서 팝업·탭·부분화면·하위 화면으로 호출되는 결재선 부분화면(Include) 화면이다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 화면 영역(제목) |  | page-header 기준 영역 구분 | cosy/sanctn/IncSanctnLine.jsp |
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | 데이터: ${llist} | cosy/sanctn/IncSanctnLine.jsp:L24-L158 |
| 목록 영역 — 표 #2 | 그리드(7개 컬럼) | 데이터: ${addlist} | cosy/sanctn/IncSanctnLine.jsp:L172-L297 |
| 버튼 영역 | 추가, 결재 그룹, 결재자, 참조인 | 권한(버튼유형)·상태 조건에 따라 노출 | cosy/sanctn/IncSanctnLine.jsp:L21-L168 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 구분 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L24 |
| 2 | 결재자 | userNm | 출력(그리드) | - | - | - | ${llist[].userNm} | - | 목록 표 #1 L24 |
| 3 | 상태 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L24 |
| 4 | 결재일시 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #1 L24 |
| 5 | 의견 | sanctnOpnCn | 출력(그리드) · 장문(textarea) | - | - | - | ${llist[].sanctnOpnCn} | - | 목록 표 #1 L24 |
| 6 | (무제) | psanctnHead | 출력(그리드) | - | - | - | ${addlist[].psanctnHead} | - | 목록 표 #2 L172 |
| 7 | 구분 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L172 |
| 8 | 결재자 | userNm | 출력(그리드) | - | - | - | ${addlist[].userNm} | - | 목록 표 #2 L172 |
| 9 | 부서 | deptNm | 출력(그리드) | - | - | - | ${addlist[].deptNm} | - | 목록 표 #2 L172 |
| 10 | 상태 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L172 |
| 11 | 결재일시 | - | 출력(그리드) | - | - | - | - | - | 목록 표 #2 L172 |
| 12 | 의견 | sanctnOpnCn | 출력(그리드) · 장문(textarea) | - | - | - | ${addlist[].sanctnOpnCn} | - | 목록 표 #2 L172 |
| 13 | sanctnKndId | sanctnKndId | hidden | - | - | - | ${model.sanctnKndId} | - | 화면 간 전달 값 · L7 |
| 14 | sanctnSjNm | sanctnSjNm | hidden | - | - | - | ${model.sanctnSjNm} | - | 화면 간 전달 값 · L8 |
| 15 | sanctnSttusNm | sanctnSttusNm | hidden | - | - | - | ${model.sanctnSttusNm} | - | 화면 간 전달 값 · L9 |
| 16 | sanctnCnncNm | sanctnCnncNm | hidden | - | - | - | ${model.sanctnCnncNm} | - | 화면 간 전달 값 · L10 |
| 17 | sanctnVriablNm | sanctnVriablNm | hidden | - | - | - | ${model.sanctnVriablNm} | - | 화면 간 전달 값 · L11 |
| 18 | sanctnUserIdArr | sanctnUserIdArr | hidden | - | - | - | ${model.sanctnUserIdArr} | - | 화면 간 전달 값 · L86 |
| 19 | sanctnUserBgndeArr | sanctnUserBgndeArr | hidden | - | - | - | ${model.sanctnUserBgndeArr} | - | 화면 간 전달 값 · L87 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 결재라인추가 | 팝업(window.open) | fn_addSanctnRow | 팝업 표시 → 선택 값 콜백 반영 | cosy/sanctn/IncSanctnLine.jsp:L21, cosy/sanctn/IncSanctnLine.jsp:L547 |
| 2 | 결재 그룹 | click | 결재선 그룹 선택 | 팝업(window.open) | /sanctn/group/findSanctnGroup.do / fn_findSanctnGroup | 팝업 표시 → 선택 값 콜백 반영 | cosy/sanctn/IncSanctnLine.jsp:L166, cosy/sanctn/IncSanctnLine.jsp:L452 |
| 3 | 결재자 | click | 결재자 | 팝업(window.open) | goFindUserPopup | 팝업 표시 → 선택 값 콜백 반영 | cosy/sanctn/IncSanctnLine.jsp:L167 |
| 4 | 참조인 | click | 공람자 선택 | 팝업(window.open) | fn_dsplayUser | 팝업 표시 → 선택 값 콜백 반영 | cosy/sanctn/IncSanctnLine.jsp:L168, cosy/sanctn/IncSanctnLine.jsp:L433 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${fn:length(slist) > 0 and slist[0].sanctnUserSttusCdId ne 'COM_009_002'}"> (외 동일 1건) | 업무 상태(코드)에 따른 표시 분기 — fn:length(slist) > 0 and slist[0].sanctnUserSttusCdId ne 'CO | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L62 |
| JSTL <c:if> | <c:if test="${empty psvo.psanctnId}"> (외 동일 2건) | 데이터 존재 여부에 따른 표시 — empty psvo.psanctnId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L66 |
| JSTL <c:if> | <c:if test="${r.tyCdId == 'COM_017_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.tyCdId == 'COM_017_001'(업무담당자) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L75 |
| JSTL <c:if> | <c:if test="${ss.count == 1}"> (외 동일 1건) | 반복 순번에 따른 표시 — ss.count == 1 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L81 |
| JSTL <c:if> | <c:if test="${fn:length(r.jobChrgUserList) > 1}"> (외 동일 1건) | 데이터 존재 여부에 따른 표시 — fn:length(r.jobChrgUserList) > 1 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L83 |
| JSTL <c:if> | <c:if test="${r.tyCdId != 'COM_017_001'}"> | 업무 상태(코드)에 따른 표시 분기 — r.tyCdId != 'COM_017_001'(업무담당자) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L90 |
| JSTL <c:if> | <c:if test="${not empty r.jobChrgCdId}"> | 데이터 존재 여부에 따른 표시 — not empty r.jobChrgCdId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L117 |
| JSTL <c:if> | <c:if test="${empty r.jobChrgCdId}"> | 데이터 존재 여부에 따른 표시 — empty r.jobChrgCdId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L132 |
| JSTL <c:if> | <c:if test="${s.count >= fn:length(llist)}"> | 반복 순번에 따른 표시 — s.count >= fn:length(llist) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L145 |
| JSTL <c:if> | <c:if test="${s.count < fn:length(llist)}"> | 반복 순번에 따른 표시 — s.count < fn:length(llist) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L150 |
| JSTL <c:if> | <c:if test="${!empty psvo.psanctnSubTitle}"> | 데이터 존재 여부에 따른 표시 — !empty psvo.psanctnSubTitle | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L164 |
| JSTL <c:if> | <c:if test="${!empty psvo.psanctnHead}"> (외 동일 3건) | 데이터 존재 여부에 따른 표시 — !empty psvo.psanctnHead | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L174 |
| JSTL <c:if> | <c:if test="${empty r.ahead}"> (외 동일 1건) | 데이터 존재 여부에 따른 표시 — empty r.ahead | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L199 |
| JSTL <c:if> | <c:if test="${!empty psvo.psanctnHead && ss.index == 0}"> | 반복 순번에 따른 표시 — !empty psvo.psanctnHead && ss.index == 0 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L206 |
| JSTL <c:if> | <c:if test="${sr.mndtAt == 'Y'}"> | 조건부 표시 — sr.mndtAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L207 |
| JSTL <c:if> | <c:if test="${!empty sr.realSanctnUserId && sr.sanctnUserId != sr.realSanctnUserId}"> | 작성자 본인 여부에 따른 분기 — !empty sr.realSanctnUserId && sr.sanctnUserId != sr.realSanc | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L210 |
| JSTL <c:if> | <c:if test="${sr.sanctnProcsCdId == 'COM_010_002'}"> | 업무 상태(코드)에 따른 표시 분기 — sr.sanctnProcsCdId == 'COM_010_002'(전결) | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L213 |
| JSTL <c:if> | <c:if test="${fn:length(slist) < 1}"> | 데이터 존재 여부에 따른 표시 — fn:length(slist) < 1 | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L226 |
| JSTL <c:if> | <c:if test="${sknd.sanctnDprlrAt == 'Y'}"> | 조건부 표시 — sknd.sanctnDprlrAt == 'Y' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L257 |
| JSTL <c:if> | <c:if test="${!empty user.dprlrUserId && user.userId != user.dprlrUserId}"> | 작성자 본인 여부에 따른 분기 — !empty user.dprlrUserId && user.userId != user.dprlrUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L258 |
| JSTL <c:if> | <c:if test="${user.userId != r.sanctnUserId}"> | 작성자 본인 여부에 따른 분기 — user.userId != r.sanctnUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L278 |
| JSTL <c:choose>/<c:when> | <c:when test="${!empty sknd.sanctnLnList && fn:length(sknd.sanctnLnList) > 0}"> | 데이터 존재 여부에 따른 표시 — !empty sknd.sanctnLnList && fn:length(sknd.sanctnLnList) > 0 | 삼항 연산자/switch 렌더링 | L17 |
| JSTL <c:choose>/<c:when> | <c:when test="${fn:length(r.alist) == 0}"> | 데이터 존재 여부에 따른 표시 — fn:length(r.alist) == 0 | 삼항 연산자/switch 렌더링 | L197 |
| JSTL <c:choose>/<c:when> | <c:when test="${sknd.sanctnDprlrAt == 'Y'}"> | 조건부 표시 — sknd.sanctnDprlrAt == 'Y' | 삼항 연산자/switch 렌더링 | L229 |
| JSTL <c:forEach> | <c:forEach items="${llist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L67 |
| JSTL <c:forEach> | <c:forEach items="${r.jobChrgUserList}" var="sr"> (외 동일 1건) | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L79 |
| JSTL <c:forEach> | <c:forEach items="${slist}" var="r"> (외 동일 1건) | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L110 |
| JSTL <c:forEach> | <c:forEach items="${addlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L195 |
| JSTL <c:forEach> | <c:forEach items="${r.alist}" var="sr"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L204 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L304 |
| JSTL <c:set> | <c:set var="sanctnLnAt" value="N"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L15 |
| JSTL <c:set> | <c:set var="sanctnLnAt" value="Y"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L18 |
| JSTL <c:set> | <c:set var="sanctnOpnCnTemp" value="${slist[0].sanctnOpnCn}"> (외 동일 1건) | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L62 |
| JSTL <c:set> | <c:set var="jobChrgUserListStr" value=""> (외 동일 1건) | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L77 |
| JSTL <c:set> | <c:set var="jobChrgUserListTitle" value=""> (외 동일 1건) | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L78 |
| JSTL <c:set> | <c:set var="jobChrgUserListTitle" value="${jobChrgUserListTitle}${sr.userNm} ${sr"> (외 동일 1건) | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L80 |
| JSTL <c:set> | <c:set var="jobChrgUserListStr" value="${sr.userNm} ${sr.clsfNm} ${sr.deptNm}"> (외 동일 1건) | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L81 |
| JSTL <c:set> | <c:set var="psanctnHeadLen" value="${fn:length(slist) }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L225 |
| JSTL <c:set> | <c:set var="psanctnHeadLen" value="${1}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L230 |
| JSTL <c:set> | <c:set var="psanctnHeadLen" value="${0}"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L233 |

_외 4건 생략 (동일 유형 반복)_

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 화면 초기화(document.ready) | 인라인 <script> 함수 | jQuery | useEffect(초기 조회·초기값 세팅) | L582 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L383 |
| 사용자/부서 찾기 | 인라인 <script> 함수 | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> | L95 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost / window.open | 모달 컴포넌트 + 콜백 prop | L454 |
| DOM 조작(표시/숨김/동적 행) | 인라인 <script> 함수 | jQuery | state 변경으로 재렌더링 | L446 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L326 |

화면 스크립트 함수: `sanctnCheck()` L317 — 결재선 정보 체크 : import한 곳에서 호출 * ex) if(!sanctnCheck()) { return; } * @return boolea, `jobChargerCheck()` L376, `fn_dsplayUser()` L433 — 공람자 선택, `fn_setDsplayUser()` L438 — 공람자 셋팅, `fn_findSanctnGroup()` L452 — 결재선 그룹 선택, `fn_setFindSanctnGroup()` L458 — 결재선 그룹 셋팅, `fn_setFindSanctnUser()` L463 — 결재자 셋팅, `fn_setSanctnUserInfo()` L517 — 자동완성 사용자 선택 및 초기화 처리, `fn_addSanctnRow()` L547 — 결재라인추가, `fn_delSanctnRow()` L577 — 결재선 삭제

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| goFindUserPopup | 호출 | "M", "fn_setDsplayUser", "dsplayUserIdAr | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| FindSanctnGroup (/sanctn/group/findSanctnGroup.do) | 호출 | sanctnKndId | 팝업 + 콜백 | React: 모달 + onSelect 콜백 prop |
| cobz/oath/OathPlanRegist.jsp | 피포함(상위) | c:param | c:import | React: 상위 화면에서 컴포넌트로 사용 |
| cobz/qustnr/QustnrPlanRegist.jsp | 피포함(상위) | c:param | c:import | React: 상위 화면에서 컴포넌트로 사용 |
| cosy/mndt/MndtRegist.jsp | 피포함(상위) | c:param | c:import | React: 상위 화면에서 컴포넌트로 사용 |
| cpad/acptnc/CpadAcptncRegist.jsp | 피포함(상위) | c:param | c:import | React: 상위 화면에서 컴포넌트로 사용 |
| cpad/dlbrtsttus/CpadDlbrtsttusRegist.jsp | 피포함(상위) | c:param | c:import | React: 상위 화면에서 컴포넌트로 사용 |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-ETC022-001 | FN | '목록' 목록에 구분, 결재자, 상태, 결재일시, 의견 컬럼을 표시해야 한다. | 유지 | 중 | ② 표 #1, ③ |
| REQ-FN-ETC022-002 | FN | '목록' 목록에 구분, 결재자, 부서, 상태, 결재일시, 의견 컬럼을 표시해야 한다. | 유지 | 중 | ② 표 #2, ③ |
| REQ-FN-ETC022-003 | FN | [추가] 기능을 제공해야 한다 — 결재라인추가. | 유지 | 중 | ④-1 |
| REQ-FN-ETC022-004 | FN | [결재 그룹] 기능을 제공해야 한다 — 결재선 그룹 선택 (/sanctn/group/findSanctnGroup.do). | 유지 | 중 | ④-2 |
| REQ-FN-ETC022-005 | FN | [결재자] 기능을 제공해야 한다 — 결재자. | 유지 | 중 | ④-3 |
| REQ-FN-ETC022-006 | FN | [참조인] 기능을 제공해야 한다 — 공람자 선택. | 유지 | 중 | ④-4 |
| REQ-UI-ETC022-007 | UI | 팝업(window.open) 화면은 모달 컴포넌트로 전환하고 선택 결과는 콜백 prop으로 전달한다. | 개선 | 중 | ④, ⑦ |
| REQ-DT-ETC022-008 | DT | 화면에서 사용하는 서버 요청 3건(/sanctn/incSanctnLine.do, /cobz/jobchrg/ajaxUserList.do, /sanctn/group/findSanctnGroup.do)을 REST API로 제공한다. | 신규 | 중 | 4.1, 4.2 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | ETC022 | /sanctn/incSanctnLine.do | POST | 화면 진입(GET/POST) | - | ModelAndView → IncSanctnLine, IncSanctnLineBase | SanctnController.incSanctnLine | 처리(incSanctnLine) |
| 2 | ETC022 | /cobz/jobchrg/ajaxUserList.do | POST | Ajax POST(동기, JSON) | params 객체 | JSON (VO/ResultVO) | JobChrgController.ajaxUserList | 비동기 목록 조회 |
| 3 | ETC022 | /sanctn/group/findSanctnGroup.do | POST | 팝업(window.open) | - | ModelAndView → FindSanctnGroup | SanctnGroupController.findSanctnGroup | 처리(findSanctnGroup) |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| ETC022 | addlist, dlist, jobChrgUserListStr, jobChrgUserListTitle, llist, psvo, sanctnLnAt, sanctnOpnCnTemp, sknd, slist | /api/sanctn/{id} | GET | path: id | { detail } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| ETC022 | /cobz/jobchrg/ajaxUserList.do | /api/cobz/jobchrg | GET | 검색 조건 쿼리 | { items, total } | offset | 백엔드팀(미정) | 미개발 |
| ETC022 | /sanctn/group/findSanctnGroup.do | /api/sanctn/group/findSanctnGroup | POST | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| COM_008 | 결재자 구분 | JSP/JS에 코드값 하드코딩(COM_008_001 등) | /api/codes/COM_008 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |
| COM_009 | 결재자 상태 | JSP/JS에 코드값 하드코딩(COM_009_002 등) | /api/codes/COM_009 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |
| COM_010 | 결재자 처리 상태 | JSP/JS에 코드값 하드코딩(COM_010_002 등) | /api/codes/COM_010 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |
| COM_017 | 결재선유형 | JSP/JS에 코드값 하드코딩(COM_017_001 등) | /api/codes/COM_017 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |
| COM_904 | 담당자구분 | JSP/JS에 코드값 하드코딩(COM_904_001 등) | /api/codes/COM_904 (상수는 enum으로 공유) | TanStack Query, 세션 동안 유지(제안) |

### 4.4 파일 업로드·다운로드

_해당 없음_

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

| 테이블 | 설명 | ETC022 | 비고 |
|---|---|---|---|
| TB_COSY_SANCTN | 결재 정보 | C, R, U, D | 결재 연계 |
| TB_COSY_SANCTN_DSPLAY | 결재 공람 | C, R, U, D | 결재 연계 |
| TB_COSY_SANCTN_KND | 결재 종류 | C, R, U, D | 결재 연계 |
| TB_COSY_SANCTN_LN | 결재선관리 | C, R, D | 결재 연계 |
| TB_COSY_SANCTN_OPN | 결재 의견 | C, R, D | 결재 연계 |
| TB_COSY_SANCTN_USER | 결재권자 | C, R, U, D | 결재 연계 |
| TB_COBZ_JOBCHRG | 업무담당자관리 | R |  |
| TB_COBZ_JOBCHRG_USER | 업무담당자 | R |  |
| TB_COCM_FILE | 첨부파일 | R | 첨부파일 |
| TB_COSY_CODE | 공통 코드 | R |  |
| TB_COSY_MNDT | 사용자 위임관리 | R |  |
| TB_COSY_MNDT_KND | 위임종류 | R |  |
| TB_COSY_PSN_DEPT | 부서 | R |  |
| TB_COSY_PSN_USER | 사용자 | R |  |
| TB_COSY_PSN_USER_HIST | 사용자이력 | R |  |
| TB_COSY_RSC | 자원 | R |  |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| ETC022 | SanctnController | SanctnServiceImpl | SanctnMapper, SanctnUserMapper, SanctnDsplayMapper, SanctnOpnMapper | cosy/sanctn/SanctnMapper.xml |
| ETC022 | SanctnController | SanctnUserServiceImpl | SanctnUserMapper | cosy/sanctn/SanctnUserMapper.xml |
| ETC022 | SanctnController | SanctnDsplayServiceImpl | SanctnDsplayMapper | cosy/sanctn/SanctnDsplayMapper.xml |
| ETC022 | SanctnController | SanctnOpnServiceImpl | SanctnOpnMapper | cosy/sanctn/SanctnOpnMapper.xml |
| ETC022 | SanctnController | SanctnKndServiceImpl | SanctnKndMapper | cosy/sanctn/SanctnKndMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/sanctn/{id} | path: id | SanctnController.incSanctnLine → SanctnServiceImpl → SanctnMapper, SanctnUserMapper, SanctnDsplayMapper, SanctnOpnMapper | { detail } 상세 필드 | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cobz/jobchrg | 검색 조건 쿼리 | JobChrgController.ajaxUserList → JobChrgServiceImpl → JobChrgMapper | { items, total } | offset | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/sanctn/group/findSanctnGroup | - | SanctnGroupController.findSanctnGroup → SanctnGroupServiceImpl → SanctnGroupMapper | JSON | - | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | ETC022 | sanctnCntView() — sanctnCntView [코드: COM_011_003(진행), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L57 |
| BR-002 | ETC022 | view() — view [코드: COM_011_003(진행), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L66 |
| BR-003 | ETC022 | getSanctnId() — getSanctnId [코드: COM_011_003(진행), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L73 |
| BR-004 | ETC022 | comSanctn() — comSanctn [코드: COM_011_001(작성), COM_011_003(진행), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L104 |
| BR-005 | ETC022 | sanctnSave() — 결재 정보 입력 [코드: COM_009_001(대기), COM_009_003(진행), COM_009_005(완료), COM_010_001(결재), COM_011_001(작성)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L164 |
| BR-006 | ETC022 | insertSanctnUser() — 결재자 입력 [코드: COM_009_001(대기), COM_009_003(진행), COM_009_005(완료), COM_010_001(결재)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L207 |
| BR-007 | ETC022 | insertDsplayUser() — 공람자 입력 [코드: COM_009_005(완료), COM_010_001(결재), COM_010_004(회수), COM_011_003(진행), COM_011_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L276 |
| BR-008 | ETC022 | deleteSanctnAll() — deleteSanctnAll [코드: COM_009_003(진행), COM_009_005(완료), COM_010_001(결재), COM_010_002(전결), COM_010_004(회수)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L292 |
| BR-009 | ETC022 | deleteSanctnCom() — 결재자, 공람자, 의견 삭제 [코드: COM_009_003(진행), COM_009_005(완료), COM_010_001(결재), COM_010_002(전결), COM_010_004(회수)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L298 |
| BR-010 | ETC022 | sanctnProcs() — sanctnProcs [코드: COM_009_003(진행), COM_009_005(완료), COM_010_001(결재), COM_010_002(전결), COM_010_004(회수)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L305 |
| BR-011 | ETC022 | sanctnReturn() — sanctnReturn [코드: COM_010_005(승인반려), COM_019_002(결재), COM_021_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L531 |
| BR-012 | ETC022 | sanctnReturn() — sanctnReturn [코드: COM_010_005(승인반려), COM_019_002(결재), COM_021_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L536 |
| BR-013 | ETC022 | sanctnReturn() — sanctnReturn [코드: COM_010_005(승인반려), COM_019_002(결재), COM_021_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L545 |
| BR-014 | ETC022 | sanctnReturn() — sanctnReturn [코드: COM_019_002(결재), COM_021_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L550 |
| BR-015 | ETC022 | getSanctnUserId() — 결재자 리스트에서 사번 추출 [코드: COM_019_002(결재), COM_021_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L559 |
| BR-016 | ETC022 | getDrafterInfo() — 결재자 리스트에서 기안자 / 기안일 추출 [코드: COM_019_002(결재), COM_021_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L573 |
| BR-017 | ETC022 | getSanctnAgentUserIdArr() — 결재자관련 대리자ID 검사 [코드: COM_019_002(결재), COM_021_005(완료)] | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L596 |
| BR-018 | ETC022 | getSanctnCcUserIdArr() — 참조자ID | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L632 |
| BR-019 | ETC022 | sanctnProcsAfter() — 각 품의 상태 변경 메소드 | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnServiceImpl.java:L667 |
| BR-020 | ETC022 | trsmSanctnUserArr() — 결재자를 array로 리턴 | 서버(ServiceImpl) | 백엔드 서비스 유지 | SanctnUserServiceImpl.java:L56 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| userIdLen == 0 | 스크립트 검증 | 결재자를 지정하세요. | JS | Zod refine / 서버 검증 | cosy/sanctn/IncSanctnLine.jsp:L325 |
| userId == null \|\| userId == "" | 스크립트 검증 | 결재자를 지정하세요. | JS | Zod refine / 서버 검증 | cosy/sanctn/IncSanctnLine.jsp:L345 |
| dupLen > 1 | 스크립트 검증 | 중복된 결재자가 존재합니다. | JS | Zod refine / 서버 검증 | cosy/sanctn/IncSanctnLine.jsp:L352 |
| lastSeCdId != "COM_008_002" | 스크립트 검증 | 최종 결재권자는 결재만 선택 가능합니다. | JS | Zod refine / 서버 검증 | cosy/sanctn/IncSanctnLine.jsp:L360 |
| !jobChrgUserAt | 스크립트 검증 | 업무담당자를 결재자로 지정하세요. \n | JS | Zod refine / 서버 검증 | cosy/sanctn/IncSanctnLine.jsp:L415 |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 알림 | 결재자를 지정하세요. | alert() → Toast | cosy/sanctn/IncSanctnLine.jsp:L326 |
| MSG-002 | 확인 | 기안자 1인 결재로 진행합니다. 계속하시겠습니까? | confirm() → 확인 모달 | cosy/sanctn/IncSanctnLine.jsp:L333 |
| MSG-003 | 알림 | 결재자를 n명 지정하세요. | alert() → Toast | cosy/sanctn/IncSanctnLine.jsp:L339 |
| MSG-004 | 알림 | 중복된 결재자가 존재합니다. | alert() → Toast | cosy/sanctn/IncSanctnLine.jsp:L353 |
| MSG-005 | 알림 | 최종 결재권자는 결재만 선택 가능합니다. | alert() → Toast | cosy/sanctn/IncSanctnLine.jsp:L361 |
| MSG-006 | 알림 | 등록된 업무담당자가 없습니다. | alert() → Toast | cosy/sanctn/IncSanctnLine.jsp:L410 |
| MSG-007 | 알림 | 업무담당자를 결재자로 지정하세요. \n | alert() → Toast | cosy/sanctn/IncSanctnLine.jsp:L416 |
| MSG-008 | 알림 | 업무담당자를 n(자)로 지정하세요. \n | alert() → Toast | cosy/sanctn/IncSanctnLine.jsp:L425 |
| MSG-009 | 서버 | {0} 되었습니다. (common.msg.become) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | {0} 상태가 아닙니다. (common.msg.noSttus) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 저장중 실패하였습니다. (common.msg.save.fail) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 결재 (sanctn.apprv) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 전결 (sanctn.dcrb) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | {0}중 실패하였습니다. (sanctn.msg.fail2) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 결재 정보가 없습니다.결재문서 연결 리소스를 확인 부탁드립니다. (sanctn.msg.noCnncRscPttrn) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 결재 정보가 없습니다.[결재종류, 결재 URL] 확인 부탁드립니다. (sanctn.msg.noSanctnKnd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 완료된 결재가 존재합니다. (sanctn.msg.sttus.compt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 진행중인 결재가 존재합니다. (sanctn.msg.sttus.progrs) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 반려 (sanctn.return) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 회수 (sanctn.rtrvl) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 일반 사용자 | 관리자 | 현행 제어 위치 | 출처 |
|---|---|---|---|---|
| [추가] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cosy/sanctn/IncSanctnLine.jsp:L21 |
| [결재 그룹] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cosy/sanctn/IncSanctnLine.jsp:L166 |
| [결재자] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cosy/sanctn/IncSanctnLine.jsp:L167 |
| [참조인] 버튼 | O | O | 호출 화면의 URL 자원 권한 | cosy/sanctn/IncSanctnLine.jsp:L168 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 51곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: sanctnCnncNm, sanctnKndId, sanctnSjNm, sanctnSttusNm, sanctnUserBgndeArr, sanctnUserIdArr, sanctnVriablNm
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
| ETC022 | /sanctn/incSanctnLine.do | 컴포넌트(라우트 없음) | -(상위 화면 내) | 호출 메뉴 권한 상속 |  |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | ETC022 |  |
| 공통 | <ConfirmModal /> | confirm() | ETC022 |  |
| 공통 | <UserFindModal /> | goFindUserPopup (FindUserPopup.jsp) | ETC022 |  |
| 업무 | <IncSanctnLine /> | cosy/sanctn/IncSanctnLine.jsp | ETC022 | 부분화면(Include) |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | ETC022 | 새 창(window.open) 팝업 사용 | 모달 또는 사이드 패널 | 팝업 차단 문제 제거, 흐름 유지 | 중 |
| UX-002 | ETC022 | 브라우저 기본 alert/confirm 사용 | 확인 모달·Toast 표준화 | 일관된 UX | 중 |
| UX-003 | ETC022 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |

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
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | ETC022 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| ETC022 | REQ-FN-ETC022-001 — '목록' 목록에 구분, 결재자, 상태, 결재일시, 의견 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC022 | REQ-FN-ETC022-002 — '목록' 목록에 구분, 결재자, 부서, 상태, 결재일시, 의견 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC022 | REQ-FN-ETC022-003 — [추가] 기능을 제공해야 한다 — 결재라인추가. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC022 | REQ-FN-ETC022-004 — [결재 그룹] 기능을 제공해야 한다 — 결재선 그룹 선택 (/sanctn/group/findSanctnGroup.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC022 | REQ-FN-ETC022-005 — [결재자] 기능을 제공해야 한다 — 결재자. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| ETC022 | REQ-FN-ETC022-006 — [참조인] 기능을 제공해야 한다 — 공람자 선택. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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

