# JSP → React 전환 요구사항 정의서 — CPW_040101 소송 관리현황

> 근거: `blueit/docs/screen_analize.pdf` 4.7 법무지원(관리부서) No.54 · 메뉴 ID CPW_040101 · 진입 URL `/cplw/lwst/list.do`  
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
| 작성일 | 2026-12-13 |
| 검토/승인자 | (기입) |

### 1.2 변경 이력

| 버전 | 일자 | 작성자 | 변경 내용 |
|---|---|---|---|
| v0.1 | 2026-12-13 |  | 최초 작성 (소스 역분석 자동 생성) |

### 1.3 전환 범위

| 구분 | 내용 |
|---|---|
| 포함 범위 | CPW_040101 메뉴(법무지원 > 소송관리 > 소송 관리현황) 화면 JSP 18본: CplwLwstList, CplwLwstRegist, CplwLwstView, CplwLwstAtchFileList, CplwLwstAtchFileRegist, CplwLwstAtchFileView, CplwLwstCostList, CplwLwstCostRegist, CplwLwstCostView, CplwLwstDscsList, CplwLwstDscsRegist, CplwLwstDscsView, CplwLwstIncdntList, CplwLwstIncdntRegist, CplwLwstIncdntView, CplwLwstStrwtList, CplwLwstStrwtRegist, CplwLwstStrwtView |
| 백엔드 전환 범위 | JSP 내 DB 직접 접근 0건 (5장) — 기존 서비스 계층 API화 |
| 제외 범위 | 공통 화면(첨부파일·결재·찾기 팝업·레이아웃)은 별도 `*_common_request.md`(4.20)에서 정의 |
| 전제 조건 | 기존 Spring 백엔드(Controller/Service/Mapper) 재사용, 인증·권한 체계(TB_COSY_RSC 메뉴 자원) 유지 (확정 필요) |
| 제약 사항 | 기존 URL(.do) 북마크 호환 여부, 전자결재·첨부파일 공통 모듈 선행 전환 필요 (확인 필요) |

### 1.4 용어 정의

| 용어 | 설명 |
|---|---|
| 소송분류 | 공통코드 CPW_052 — 재해사망, 질병사망, 일반사망, 장해, 암진단비, 일반진단비, 암입원보험금, 일반보험금 |
| 심급 | 공통코드 CPW_053 — 1심, 2심, 3심, 파기환송1심, 파기환송2심 |
| 진행상태 | 공통코드 CPW_054 — 1심 소장접수, 1심 진행중, 1심 종결, 2심 소장접수, 2심 진행중, 2심 종결, 3심 소장접수, 3심 진행중, 3심 종결, 파기1심 소장접수, 파기1심 진행중, 파기1심 종결, 파기2심 소장접수, 파기2심 진행중, 파기2심 종결 |
| 종결결과 | 공통코드 CPW_055 — 승소, 일부승소, 패소, 일부패소, 강제조정, 임의조정, 재판외합의 |
| 사건유형 | 공통코드 CPW_051 — 보험금, 채무부존재확인, 수수료환수, 대여금 |
| 사건번호 구분 | 공통코드 CPW_057 — 가합, 가단, 가소, 나, 다, 라, 마, 그, 바, 머, 자, 차, 러, 재가합, 재가단, 재가소, 재나, 재다, 재라, 재마, 재그, 재머, 재자, 재차, 준재가합, 준재가단, 준재가소, 준재나, 준재다, 준재라, 준재자, 준재머, 카, 카공, 카구, 카기, 카기전, 카단, 카담, 카명, 카조, 카합, 카확, 재카구, 재카기, 재카단, 재카담, 재카합, 준재카기, 준재카단, 쿤재카담, 준재카합, 카열, 카불, 카임, 카정, 카경, 카소, 타, 타경, 타채, 타기, 재타경, 재타기, 준재타경, 본, 가, 징, 타인, 타배, 비합, 비단, 파, 파합, 파단, 회합, 회단, 회확, 회기, 하, 하합, 하단, 하확, 하면, 하기, 하보, 개회, 개확, 개기, 개보, 국승, 국지, 과, 회, 회보, 책, 선, 유, 재비합, 재비단, 재하, 재과, 준재하, 준재과, 거, 화, 화보, 간회단, 간회합, 고합, 고단, 고정, 고약, 노, 도, 로, 모, 오, 보, 코, 조, 토, 초, 초적, 초보, 초기, 감고, 감노, 감도, 감로, 감모, 감오, 감토, 감초, 재고합, 재고단, 재고정, 재고약, 재노, 재도, 재감고, 재감노, 재감도, 고약전, 초사, 전로, 전초, 전모, 치고, 치노, 치도, 치오, 치초, 초치, 치로, 치모, 초재, 전고, 저노, 전도, 전오, 구, 구합, 구단, 누, 두, 루, 무, 부, 사, 아, 재구, 재구합, 재구단, 재누, 재두, 재루, 재무, 재아, 준재구, 준재구합, 준재구단, 준재누, 준재두, 준재루, 준재아, 재부, 정, 정가, 정명, 정라, 정마, 정고, 정기, 정로, 정모, 정드, 정브, 정스, 재정가, 재정명, 재정라, 재정마, 재정고, 재정기, 재정드, 재정브, 재정스, 허, 후, 흐, 히, 카허, 재허, 재후, 재흐, 호기, 호명 |
| 관할법원 | 공통코드 CPW_056 — 대법원, 법원행정처, 양형위원회, 서울고등법원, 서울중앙지방법원, 서울가정법원, 서울행정법원, 서울회생법원, 서울동부지방법원, 서울남부지방법원, 서울북부지방법원, 서울서부지방법원, 사법연수원, 사법정책연구원, 법원공무원교육원, 법원도서관, 수원고등법원, 의정부지방법원, 의정부지방법원 고양지원, 인천지방법원, 인천지방법원 부천지원, 인천가정법원, 인천가정법원 부천지원, 수원지방법원, 수원지방법원 성남지원, 수원지방법원 여주지원, 수원지방법원 평택지원, 수원지방법원 안산지원, 수원지방법원 안양지원, 수원가정법원, 의정부지방법원 포천시법원, 의정부지방법원 가평군법원, 의정부지방법원 남양주시법원, 의정부지방법원 연천군법원, 의정부지방법원 동두천시법원, 의정부지방법원 고양지원 파주시법원, 인천지방법원 강화군법원, 인천지방법원 부천지원 김포시법원, 수원지방법원 오산시법원, 수원지방법원 용인시법원, 수원지방법원 성남지원 광주시법원, 수원지방법원 여주지원 양평군법원, 수원지방법원 여주지원 이천시법원, 수원지방법원 평택지원 안성시법원, 수원지방법원 안산지원 광명시법원, 춘천지방법원, 춘천지방법원 강릉지원, 춘천지방법원 원주지원, 춘천지방법원 속초지원, 춘천지방법원 영월지원, 의정부지방법원 철원군법원, 춘천지방법원 인제군법원, 춘천지방법원 홍천군법원, 춘천지방법원 양구군법원, 춘천지방법원 화천군법원, 춘천지방법원 강릉지원 삼척시법원, 춘천지방법원 강릉지원 동해시법원, 춘천지방법원 원주지원 횡성군법원, 춘천지방법원 속초지원 고성군법원, 춘천지방법원 속초지원 양양군법원, 춘천지방법원 영월지원 정선군법원, 춘천지방법원 영월지원 태백시법원, 춘천지방법원 영월지원 평창군법원, 대전고등법원 원외재판부(청주), 청주지방법원, 청주지방법원 충주지원, 청주지방법원 제천지원, 청주지방법원 영동지원, 청주지방법원 보은군법원, 청주지방법원 괴산국법원, 청주지방법원 진천국법원, 청주지방법원 충주지원 음성군법원, 청주지방법원 제천지원 단양군법원, 청주지방법원 영동지원 옥천군법원, 대전고등법원, 특허법원[대전], 대전지방법원 홍성지원, 대전지방법원 공주지원, 대전지방법원 논산지원, 대전지방법원 서산지원, 대전지방법원 천안지원, 대전가정법원 홍성지원, 대전가정법원 공주지원, 대전가정법원 논산지원, 대전가정법원 서산지원, 대전가정법원 천안지원, 대전지방법원 세종특별자치시법원, 대전지방법원 금산군법원, 대전지방법원 홍성지원 서천군법원, 대전지방법원 홍성지원 보령시법원, 대전지방법원 홍성지원 예산군법원, 대전지방법원 공주지원 청양군법원, 대전지방법원 논산지원 부여군법원, 대전지방법원 서산지원 태안군법원, 대전지방법원 서산지원 당진시법원, 대전지방법원 천안지원 아산시법원, 대구고등법원, 대구지방법원, 대구지방법원 서부지원, 대구지방법원 안동지원, 대구지방법원 경주지원, 대구지방법원 포항지원, 대구지방법원 김천지원, 대구지방법원 상주지원, 대구지방법원 의성지원, 대구지방법원 영덕지원, 대구가정법원, 대구가정법원 안동지원, 대구가정법원 경주지원, 대구가정법원 포항지원, 대구가정법원 김천지원, 대구가정법원 상주지원, 대구가정법원 의성지원, 대구가정법원 영덕지원, 대구가정법원 청도군법원, 대구가정법원 영천시법원, 대구지방법원 칠곡군법원, 대구지방법원 경산시법원, 대구지방법원 서부지원 성주군법원, 대구지방법원 서부지원 고령군법원, 대구지방법원 안동지원 영주시법원, 대구지방법원 안동지원 봉화군법원, 대구지방법원 김천지원 구미시법원, 대구지방법원 상주지원 문경시법원, 대구지방법원 상주지원 예천군법원, 대구지방법원 의성지원 군위군법원, 대구지방법원 의성지원 청송군법원, 대구지방법원 영덕지원 영양군법원, 대구지방법원 영덕지원 울진군법원, 부산고등법원, 부산고등법원 원외재판부(창원), 부산지방법원, 부산지방법원 동부지원, 부산지방법원 서부지원, 부산가정법원, 울산지방법원, 울산가정법원, 창원지방법원, 창원지방법원 마산지원, 창원지방법원 통영지원, 창원지방법원 밀양지원, 창원지방법원 거창지원, 울산지방법원 양산시법원, 창원지방법원 창원남부시법원, 창원지방법원 김해시법원, 창원지방법원 마산지원 함안군법원, 창원지방법원 마산지원 의령군법원, 창원지방법원 진주지원 하동군법원, 창원지방법원 진주지원 사천시법원, 창원지방법원 진주지원 남해군법원, 창원지방법원 진주지원 산청군법원, 창원지방법원 통영지원 거제시법원, 창원지방법원 통영지원 고성군법원, 창원지방법원 밀양지원 창년군법원, 창원지방법원 거창지원 합천군법원, 창원지방법원 거창지원 함양군법원, 광주고등법원, 광주지방법원, 광주지방법원 목포지원, 광주지방법원 장흥지원, 광주지방법원 순천지원, 광주지방법원 해남지원, 광주가정법원, 광주가정법원 목포지원, 광주가정법원 장흥지원, 광주가정법원 순천지원, 광주가정법원 해남지원, 광주지방법원 담양군법원, 광주지방법원 곡성군법원, 광주지방법원 화순군법원, 광주지방법원 나주시법원, 광주지방법원 영광군법원, 광주지방법원 장선군법원, 광주지방법원 목포지원 함평군법원, 광주지방법원 목포지원 영암군법원, 광주지방법원 목포지원 무안군법원, 광주지방법원 장흥지원 강진군법원, 광주지방법원 순천지원 고흥군법원, 광주지방법원 순천지원 광양시법원, 광주지방법원 순천지원 구례군법원, 광주지방법원 순천지원 보성군법원, 광주지방법원 순천지원 여수시법원, 광주지방법원 해남지원 완도군법원, 광주지방법원 해남지원 진도군법원, 광주고등법원 원외재판부(전주), 전주지방법원 군산지원, 전주지방법원 정읍지원, 전주지방법원 남원지원, 전주지방법원 김제시법원, 전주지방법원 진안군법원, 전주지방법원 무주군법원, 전주지방법원 임실군법원, 전주지방법원 군산지원 익산시법원, 전주지방법원 정읍지원 고창군법원, 전주지방법원 정읍지원 부안군법원, 전주지방법원 남원지원 장수군법원, 전주지방법원 남원지원 순창군법원, 광주고등법원 원외재판부(제주), 제주지방법원, 제주지방법원 서귀포시법원 |

**표기 규칙(본 문서)**: 요구사항 ID `REQ-[FN|UI|DT|BE|BR|SC|NF]-[화면ID]-[순번]` · 백엔드 전환 ID `BE-[화면ID]-[순번]` · 출처 `JSP경로:L라인` · 전환 방식 유지/개선/신규/폐기 · 우선순위 상/중/하

## 2. 화면 목록 (인벤토리)

| 화면 ID | 화면명 | 메뉴 경로 | JSP 파일 | 요청 URL | 컨트롤러/메서드 | 화면 유형 | DB 직접 접근 | 전환 방식 | 우선순위 | 복잡도 | 비고 |
|---|---|---|---|---|---|---|---|---|---|---|---|
| CPW_040101_01 | 소송 관리현황 목록 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwst/CplwLwstList.jsp | /cplw/lwst/list.do, /cplw/lwst/search.do | CplwLwstController.list(), CplwLwstController.list() | 목록 | N | 유지 | 상 | 중 | 엑셀 다운로드 |
| CPW_040101_02 | 소송 관리현황 등록/수정 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwst/CplwLwstRegist.jsp | /cplw/lwst/regist.do, /cplw/lwst/modify.do | CplwLwstController.regist(), CplwLwstController.modify() | 등록·수정 | N | 유지 | 상 | 하 |  |
| CPW_040101_03 | 소송 관리현황 상세 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwst/CplwLwstView.jsp | /cplw/lwst/view.do | CplwLwstController.view() | 상세 | N | 유지 | 상 | 중 |  |
| CPW_040101_04 | 소송 관리현황 목록 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstatchfile/CplwLwstAtchFileList.jsp | /cplw/lwstatchfile/list.do, /cplw/lwstatchfile/listAll.do | CplwLwstAtchFileController.list(), CplwLwstAtchFileController.listAll() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_040101_05 | 소송 관리현황 등록/수정 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp | /cplw/lwstatchfile/regist.do, /cplw/lwstatchfile/modify.do | CplwLwstAtchFileController.regist(), CplwLwstAtchFileController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_040101_06 | 소송 관리현황 상세 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstatchfile/CplwLwstAtchFileView.jsp | /cplw/lwstatchfile/view.do | CplwLwstAtchFileController.view() | 상세 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_040101_07 | 소송 관리현황 목록 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstcost/CplwLwstCostList.jsp | /cplw/lwstcost/list.do, /cplw/lwstcost/listAll.do | CplwLwstCostController.list(), CplwLwstCostController.listAll() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_040101_08 | 소송 관리현황 등록/수정 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstcost/CplwLwstCostRegist.jsp | /cplw/lwstcost/regist.do, /cplw/lwstcost/modify.do | CplwLwstCostController.regist(), CplwLwstCostController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_040101_09 | 소송 관리현황 상세 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstcost/CplwLwstCostView.jsp | /cplw/lwstcost/view.do | CplwLwstCostController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPW_040101_10 | 소송 관리현황 목록 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstdscs/CplwLwstDscsList.jsp | /cplw/lwstdscs/list.do, /cplw/lwstdscs/listAll.do | CplwLwstDscsController.list(), CplwLwstDscsController.listAll() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_040101_11 | 소송 관리현황 등록/수정 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstdscs/CplwLwstDscsRegist.jsp | /cplw/lwstdscs/regist.do, /cplw/lwstdscs/modify.do | CplwLwstDscsController.regist(), CplwLwstDscsController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_040101_12 | 소송 관리현황 상세 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstdscs/CplwLwstDscsView.jsp | /cplw/lwstdscs/view.do | CplwLwstDscsController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPW_040101_13 | 소송 관리현황 목록 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstincdnt/CplwLwstIncdntList.jsp | /cplw/lwstincdnt/list.do, /cplw/lwstincdnt/listAll.do | CplwLwstIncdntController.list(), CplwLwstIncdntController.listAll() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_040101_14 | 소송 관리현황 등록/수정 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstincdnt/CplwLwstIncdntRegist.jsp | /cplw/lwstincdnt/regist.do, /cplw/lwstincdnt/modify.do | CplwLwstIncdntController.regist(), CplwLwstIncdntController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_040101_15 | 소송 관리현황 상세 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwstincdnt/CplwLwstIncdntView.jsp | /cplw/lwstincdnt/view.do | CplwLwstIncdntController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |
| CPW_040101_16 | 소송 관리현황 목록 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwststrwt/CplwLwstStrwtList.jsp | /cplw/lwststrwt/list.do, /cplw/lwststrwt/listAll.do | CplwLwstStrwtController.list(), CplwLwstStrwtController.listAll() | 목록 | N | 유지 | 상 | 하 |  |
| CPW_040101_17 | 소송 관리현황 등록/수정 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwststrwt/CplwLwstStrwtRegist.jsp | /cplw/lwststrwt/regist.do, /cplw/lwststrwt/modify.do | CplwLwstStrwtController.regist(), CplwLwstStrwtController.modify() | 등록·수정 | N | 유지 | 상 | 하 | 첨부파일 |
| CPW_040101_18 | 소송 관리현황 상세 | 법무지원 > 소송관리 > 소송 관리현황 | /WEB-INF/jsp/cplw/lwststrwt/CplwLwstStrwtView.jsp | /cplw/lwststrwt/view.do | CplwLwstStrwtController.view() | 상세 | N | 유지 | 상 | 중 | 첨부파일 |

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
| /WEB-INF/jsp/cocm/com/Common.jsp | 공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등) | 631 | 공통 유틸(utils) · <EmptyState /> |
| /goPagination.do | 페이징 네비게이션 | 210 | <Pagination /> |
| /cplw/lwstdscs/listAll.do | 부분 화면 포함(listAll) | 1 | <ListAll /> |
| /cplw/lwstcost/listAll.do | 부분 화면 포함(listAll) | 1 | <ListAll /> |
| /cplw/lwststrwt/listAll.do | 부분 화면 포함(listAll) | 1 | <ListAll /> |
| /cplw/lwstincdnt/listAll.do | 부분 화면 포함(listAll) | 1 | <ListAll /> |
| /cplw/lwstatchfile/listAll.do | 부분 화면 포함(listAll) | 1 | <ListAll /> |
| /file/fileUpload.do | 첨부파일 업로드 영역 | 99 | <FileUpload /> |
| /file/fileList.do | 첨부파일 목록·다운로드 | 205 | <FileList /> |

## 3. 화면 상세 분석

### 3.1 [CPW_040101_01] 소송 관리현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_01 / 소송 관리현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwst/CplwLwstList.jsp (197 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /goPagination.do |
| 진입 경로 | 메뉴 클릭 (/cplw/lwst/list.do); CplwLwstController.list → /cplw/lwst/list.do; CplwLwstController.list → /cplw/lwst/search.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 검색 영역 | 사건분류, 심급, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면제출일, ~, 소장접수일, ~, 원고, 원고 대리인, 피고, 피고 대리인, 소송담당자, 소송 의뢰부서, 조회 버튼 | 검색 조건 19개 · 조회 시 goAction/ajax 호출 | cplw/lwst/CplwLwstList.jsp:L8-L120 |
| 목록 영역 — 표 #1 | 그리드(17개 컬럼), 페이징 | 행 클릭: fn_view('${r.lwstId}'); | cplw/lwst/CplwLwstList.jsp:L121-L186 |
| 포함 영역 | /goPagination.do | 페이징 네비게이션 | cplw/lwst/CplwLwstList.jsp:L188 |
| 버튼 영역 | 검색, 신규등록, 엑셀다운 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwst/CplwLwstList.jsp:L98-L116 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사건분류 | srchLwstClCdId | 선택(콤보) | N | 전체 | - | ${cplwLwstVO.srchLwstClCdId} | 공통코드 CPW_052(소송분류) | 검색 조건 · L12 |
| 2 | 심급 | srchInstCdId | 선택(콤보) | N | 전체 | - | ${cplwLwstVO.srchInstCdId} | 공통코드 CPW_053(심급) | 검색 조건 · L16 |
| 3 | 진행상태 | srchProgrsCdId | 선택(콤보) | N | 전체 | - | ${cplwLwstVO.srchProgrsCdId} | 공통코드 CPW_054(진행상태) | 검색 조건 · L20 |
| 4 | 소송결과 | srchResultCdId | 선택(콤보) | N | 전체 | - | ${cplwLwstVO.srchResultCdId} | 공통코드 CPW_055(종결결과) | 검색 조건 · L24 |
| 5 | 사건명 | srchIncdntTyCd | 선택(콤보) | N | 전체 | - | ${cplwLwstVO.srchIncdntTyCd} | 공통코드 CPW_051(사건유형) | 검색 조건 · L30 |
| 6 | 사건년도 | srchIncdntYear | 텍스트 | N | - | - | ${cplwLwstVO.srchIncdntYear} | - | 검색 조건 · L34 |
| 7 | 사건구분코드 | srchIncdntCdId | 선택(콤보) | N | 전체 | - | ${cplwLwstVO.srchIncdntCdId} | 공통코드 CPW_057(사건번호 구분) | 검색 조건 · L38 |
| 8 | 사건번호 | srchIncdntNo | 텍스트 | N | - | - | ${cplwLwstVO.srchIncdntNo} | - | 검색 조건 · L42 |
| 9 | 관할법원 | srchCourtCdId | 선택(콤보) | N | 전체 | - | ${cplwLwstVO.srchCourtCdId} | 공통코드 CPW_056(관할법원) | 검색 조건 · L48 |
| 10 | 서면제출일 | srchDocmntBgnde | 날짜 | N | - | date | ${cplwLwstVO.srchDocmntBgnde} | - | 검색 조건 · L54 |
| 11 | ~ | srchDocmntEndde | 날짜 | N | - | date | ${cplwLwstVO.srchDocmntEndde} | - | 검색 조건 · L56 |
| 12 | 소장접수일 | srchRceptBgnde | 날짜 | N | - | date | ${cplwLwstVO.srchRceptBgnde} | - | 검색 조건 · L60 |
| 13 | ~ | srchRceptEndde | 날짜 | N | - | date | ${cplwLwstVO.srchRceptEndde} | - | 검색 조건 · L62 |
| 14 | 원고 | srchAcusrNm | 텍스트 | N | - | - | ${cplwLwstVO.srchAcusrNm} | - | 검색 조건 · L70 |
| 15 | 원고 대리인 | srchAcusrAgent | 텍스트 | N | - | - | ${cplwLwstVO.srchAcusrAgent} | - | 검색 조건 · L74 |
| 16 | 피고 | srchPrsnerNm | 텍스트 | N | - | - | ${cplwLwstVO.srchPrsnerNm} | - | 검색 조건 · L80 |
| 17 | 피고 대리인 | srchPrsnerAgent | 텍스트 | N | - | - | ${cplwLwstVO.srchPrsnerAgent} | - | 검색 조건 · L84 |
| 18 | 소송담당자 | srchFirUserNm | 텍스트 | N | - | - | ${cplwLwstVO.srchFirUserNm} | - | 검색 조건 · L90 |
| 19 | 소송 의뢰부서 | srchRequestDeptNm | 텍스트 | N | - | - | ${cplwLwstVO.srchRequestDeptNm} | - | 검색 조건 · L95 |
| 20 | 사건분류 | lwstClCdNm | 출력(그리드) | - | - | - | ${list[].lwstClCdNm} | - | 목록 표 #1 L121 · 정렬키 LWST_CL_CD_ID |
| 21 | 심급 | instCdNm | 출력(그리드) | - | - | - | ${list[].instCdNm} | - | 목록 표 #1 L121 · 정렬키 INST_CD_ID |
| 22 | 진행상태 | progrsCdNm | 출력(그리드) | - | - | - | ${list[].progrsCdNm} | - | 목록 표 #1 L121 · 정렬키 PROGRS_CD_ID |
| 23 | 소송결과 | resultCdNm | 출력(그리드) | - | - | - | ${list[].resultCdNm} | - | 목록 표 #1 L121 · 정렬키 RESULT_CD_ID |
| 24 | 사건명 | incdntTyCdNm | 출력(그리드) | - | - | - | ${list[].incdntTyCdNm} | - | 목록 표 #1 L121 · 정렬키 INCDNT_TY_CD |
| 25 | 사건년도 | incdntYear | 출력(그리드) | - | - | - | ${list[].incdntYear} | - | 목록 표 #1 L121 · 정렬키 INCDNT_YEAR |
| 26 | 사건구분코드 | incdntCdNm | 출력(그리드) | - | - | - | ${list[].incdntCdNm} | - | 목록 표 #1 L121 · 정렬키 INCDNT_CD_ID |
| 27 | 사건번호 | incdntNo | 출력(그리드) | - | - | - | ${list[].incdntNo} | - | 목록 표 #1 L121 · 정렬키 INCDNT_NO |
| 28 | 관할법원 | courtCdNm | 출력(그리드) | - | - | - | ${list[].courtCdNm} | - | 목록 표 #1 L121 · 정렬키 COURT_CD_ID |
| 29 | 서면 제출일자 | docmntDe | 출력(그리드) | - | - | - | ${list[].docmntDe} | - | 목록 표 #1 L121 · 정렬키 DOCMNT_DE |
| 30 | 소장접수일 | rceptDe | 출력(그리드) | - | - | - | ${list[].rceptDe} | - | 목록 표 #1 L121 · 정렬키 RCEPT_DE |
| 31 | 원고 | acusrNm | 출력(그리드) | - | - | - | ${list[].acusrNm} | - | 목록 표 #1 L121 · 정렬키 ACUSR_NM |
| 32 | 원고 대리인 | acusrAgent | 출력(그리드) | - | - | - | ${list[].acusrAgent} | - | 목록 표 #1 L121 · 정렬키 ACUSR_AGENT |
| 33 | 피고 | prsnerNm | 출력(그리드) | - | - | - | ${list[].prsnerNm} | - | 목록 표 #1 L121 · 정렬키 PRSNER_NM |
| 34 | 피고 대리인 | prsnerAgent | 출력(그리드) | - | - | - | ${list[].prsnerAgent} | - | 목록 표 #1 L121 · 정렬키 PRSNER_AGENT |
| 35 | 소송담당자 | firUserNm | 출력(그리드) | - | - | - | ${list[].firUserNm} | - | 목록 표 #1 L121 · 정렬키 FIR_USER_ID |
| 36 | 소송 의뢰부서 | requestDeptNm | 출력(그리드) | - | - | - | ${list[].requestDeptNm} | - | 목록 표 #1 L121 · 정렬키 REQUEST_DEPT_ID |
| 37 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstVO.lwstId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 목록 조회 | form submit(POST) | /cplw/lwst/search.do / goAction | 페이지 새로고침(목록 재조회) | cplw/lwst/CplwLwstList.jsp:L98 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cplw/lwst/regist.do / goAction | 페이지 이동(새로고침) | cplw/lwst/CplwLwstList.jsp:L114 |
| 3 | 엑셀다운 | click | 엑셀 다운로드 | form submit(파일 다운로드) | /cplw/lwst/exceldown.do / goAction | 엑셀 파일 다운로드 | cplw/lwst/CplwLwstList.jsp:L116 |
| 4 | 목록 행(표 #1) | click | 행 선택 → 상세 조회 | form submit(POST) | /cplw/lwst/view.do / fn_view | 페이지 이동(새로고침) | cplw/lwst/CplwLwstList.jsp:L121 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L113 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L164 |
| <spring:message> | 다국어 메시지 키 39건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L10 |
| <form:form> | <form:form commandName="cplwLwstVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchLwstClCdId" queryKey="selectCodeList" paramVal="CPW_052"> | 공통코드 CPW_052(소송분류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_052" /> + /api/codes/CPW_052 | L12 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchInstCdId" queryKey="selectCodeList" paramVal="CPW_053"> | 공통코드 CPW_053(심급) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_053" /> + /api/codes/CPW_053 | L16 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchProgrsCdId" queryKey="selectCodeList" paramVal="CPW_054"> | 공통코드 CPW_054(진행상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_054" /> + /api/codes/CPW_054 | L20 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchResultCdId" queryKey="selectCodeList" paramVal="CPW_055"> | 공통코드 CPW_055(종결결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_055" /> + /api/codes/CPW_055 | L24 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchIncdntTyCd" queryKey="selectCodeList" paramVal="CPW_051"> | 공통코드 CPW_051(사건유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_051" /> + /api/codes/CPW_051 | L30 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchIncdntCdId" queryKey="selectCodeList" paramVal="CPW_057"> | 공통코드 CPW_057(사건번호 구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_057" /> + /api/codes/CPW_057 | L38 |
| 커스텀 태그 <ct:comm> | <ct:comm id="srchCourtCdId" queryKey="selectCodeList" paramVal="CPW_056"> | 공통코드 CPW_056(관할법원) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_056" /> + /api/codes/CPW_056 | L48 |
| <c:import> | <c:import url="/goPagination.do"> | 서버 측 부분화면 포함(페이징 네비게이션) | <Pagination /> | L188 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L98 |
| 페이징 | 마크업 속성/클래스(onclick·class) | simplePagination.js / common.js | <Pagination /> + URL 쿼리 동기화 | L188 |
| 컬럼 정렬 | 마크업 속성/클래스(onclick·class) | common.js 정렬(orderNm, orderSegment/orderExpr) | DataGrid 정렬 상태 → API sort 파라미터 | L144 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L34 |

화면 스크립트 함수: `fn_view()` L193

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLwstRegist (/cplw/lwst/regist.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| 엑셀 다운로드 (/cplw/lwst/exceldown.do) | 호출 | lwstId | 파일 다운로드 | React: Blob 다운로드 |
| CplwLwstView (/cplw/lwst/view.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| Pagination (/goPagination.do) | 포함 | c:param | 서버 include(c:import) | React: <Pagination /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_01-001 | FN | 검색 조건(사건분류, 심급, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면제출일, ~, 소장접수일, ~, 원고, 원고 대리인, 피고, 피고 대리인, 소송담당자, 소송 의뢰부서)으로 소송 관리현황 목록 대상을 조회할 수 있어야 한다. | 유지 | 상 | ②, ③, ④ |
| REQ-FN-CPW_040101_01-002 | FN | '표 #1' 목록에 사건분류, 심급, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면 제출일자, 소장접수일, 원고, 원고 대리인, 피고, 피고 대리인, 소송담당자, 소송 의뢰부서 컬럼을 표시해야 한다 (정렬: 사건분류, 심급, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면 제출일자, 소장접수일, 원고, 원고 대리인, 피고, 피고 대리인, 소송담당자, 소송 의뢰부서) · 서버 페이징 지원. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_01-003 | FN | [검색] 기능을 제공해야 한다 — 목록 조회 (/cplw/lwst/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040101_01-004 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwst/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040101_01-005 | FN | [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cplw/lwst/exceldown.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_040101_01-006 | FN | 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 유지 | 상 | ④-4 |
| REQ-UI-CPW_040101_01-007 | UI | 조회 시 페이지 전체 새로고침 없이 목록 영역만 갱신하고, 검색 조건은 URL 쿼리로 유지한다. | 개선 | 상 | ④, 8.4 |
| REQ-DT-CPW_040101_01-008 | DT | 화면에서 사용하는 서버 요청 6건(/cplw/lwst/list.do, /cplw/lwst/search.do, /cplw/lwst/regist.do, /cplw/lwst/exceldown.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_01-009 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_01-010 | FN | 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 유지 | 상 | 4.4 |

### 3.2 [CPW_040101_02] 소송 관리현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_02 / 소송 관리현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwst/CplwLwstRegist.jsp (131 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLwstController.regist → /cplw/lwst/regist.do; CplwLwstController.modify → /cplw/lwst/modify.do |
| 호출 파라미터 | lwstId, requestDeptId, requestDeptBgnde, firUserId, firUserBgnde |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 사건분류, 심급, 원고, 원고 대리인, 피고, 피고 대리인, 원고 소가, 피고 소가, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면 제출일자, 소장접수일, 소송 의뢰부서, 소송담당자 | 항목 19개 · 필수 6개 | cplw/lwst/CplwLwstRegist.jsp:L12-L92 |
| 버튼 영역 | 검색, 목록, 저장, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwst/CplwLwstRegist.jsp:L79-L98 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사건분류 | lwstClCdId | 선택(콤보) | Y | - | - | ${cplwLwstVO.lwstClCdId} | 공통코드 CPW_052(소송분류) | 입력 · 표 #1 L12 |
| 2 | 심급 | instCdId | 선택(콤보) | Y | - | - | ${cplwLwstVO.instCdId} | 공통코드 CPW_053(심급) | 입력 · 표 #1 L12 |
| 3 | 원고 | acusrNm | 텍스트 | Y | - | 최대 200 byte | ${cplwLwstVO.acusrNm} | - | 입력 · 표 #1 L12 |
| 4 | 원고 대리인 | acusrAgent | 텍스트 | N | - | 최대 200 byte | ${cplwLwstVO.acusrAgent} | - | 입력 · 표 #1 L12 |
| 5 | 피고 | prsnerNm | 텍스트 | Y | - | 최대 200 byte | ${cplwLwstVO.prsnerNm} | - | 입력 · 표 #1 L12 |
| 6 | 피고 대리인 | prsnerAgent | 텍스트 | N | - | 최대 200 byte | ${cplwLwstVO.prsnerAgent} | - | 입력 · 표 #1 L12 |
| 7 | 원고 소가 | acusrStrwt | 텍스트 | N | - | 최대 30자 | ${cplwLwstVO.acusrStrwt} | - | 입력 · 표 #1 L12 |
| 8 | 피고 소가 | prsnerStrwt | 텍스트 | N | - | 최대 30자 | ${cplwLwstVO.prsnerStrwt} | - | 입력 · 표 #1 L12 |
| 9 | 진행상태 | progrsCdId | 선택(콤보) | Y | - | - | ${cplwLwstVO.progrsCdId} | 공통코드 CPW_054(진행상태) | 입력 · 표 #1 L12 |
| 10 | 소송결과 | resultCdId | 선택(콤보) | N | - | - | ${cplwLwstVO.resultCdId} | 공통코드 CPW_055(종결결과) | 입력 · 표 #1 L12 |
| 11 | 사건명 | incdntTyCd | 선택(콤보) | Y | - | - | ${cplwLwstVO.incdntTyCd} | 공통코드 CPW_051(사건유형) | 입력 · 표 #1 L12 |
| 12 | 사건년도 | incdntYear | 텍스트 | N | - | - | ${cplwLwstVO.incdntYear} | - | 입력 · 표 #1 L12 |
| 13 | 사건구분코드 | incdntCdId | 선택(콤보) | N | - | - | ${cplwLwstVO.incdntCdId} | 공통코드 CPW_057(사건번호 구분) | 입력 · 표 #1 L12 |
| 14 | 사건번호 | incdntNo | 텍스트 | N | - | - | ${cplwLwstVO.incdntNo} | - | 입력 · 표 #1 L12 |
| 15 | 관할법원 | courtCdId | 선택(콤보) | N | - | - | ${cplwLwstVO.courtCdId} | 공통코드 CPW_056(관할법원) | 입력 · 표 #1 L12 |
| 16 | 서면 제출일자 | docmntDe | 날짜 | N | - | date | ${cplwLwstVO.docmntDe} | - | 입력 · 표 #1 L12 |
| 17 | 소장접수일 | rceptDe | 날짜 | N | - | date | ${cplwLwstVO.rceptDe} | - | 입력 · 표 #1 L12 |
| 18 | 소송 의뢰부서 | requestDeptNm | 표시(조회) | - | - | - | ${cplwLwstVO.requestDeptNm} | - | 출력 · 표 #1 L12 |
| 19 | 소송 의뢰부서 | requestDeptId | 표시(조회) | - | - | - | ${cplwLwstVO.requestDeptId} | - | 출력 · 표 #1 L12 |
| 20 | 소송 의뢰부서 | requestDeptBgnde | 표시(조회) | - | - | date | ${cplwLwstVO.requestDeptBgnde} | - | 출력 · 표 #1 L12 |
| 21 | 소송담당자 | firUserNm | 표시(조회) | - | - | - | ${cplwLwstVO.firUserNm} | - | 출력 · 표 #1 L12 |
| 22 | 소송담당자 | firUserDeptNm | 표시(조회) | - | - | - | ${cplwLwstVO.firUserDeptNm} | - | 출력 · 표 #1 L12 |
| 23 | 소송담당자 | firUserId | 표시(조회) | - | - | - | ${cplwLwstVO.firUserId} | - | 출력 · 표 #1 L12 |
| 24 | 소송담당자 | firUserBgnde | 표시(조회) | - | - | date | ${cplwLwstVO.firUserBgnde} | - | 출력 · 표 #1 L12 |
| 25 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstVO.lwstId} | - | 화면 간 전달 값 · L9 |
| 26 | requestDeptId | requestDeptId | hidden | - | - | - | ${cplwLwstVO.requestDeptId} | - | 화면 간 전달 값 · L81 |
| 27 | requestDeptBgnde | requestDeptBgnde | hidden | - | - | - | ${cplwLwstVO.requestDeptBgnde} | - | 화면 간 전달 값 · L82 |
| 28 | firUserId | firUserId | hidden | - | - | - | ${cplwLwstVO.firUserId} | - | 화면 간 전달 값 · L87 |
| 29 | firUserBgnde | firUserBgnde | hidden | - | - | - | ${cplwLwstVO.firUserBgnde} | - | 화면 간 전달 값 · L88 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 검색 | click | 부서 찾기 팝업 | 팝업(window.open) | /find/dept/list.do / goFindDeptPopup | 팝업 창 열기(선택 결과 콜백) | cplw/lwst/CplwLwstRegist.jsp:L79 |
| 2 | 검색 | click | 사용자 찾기 팝업 | 팝업(window.open) | /find/user/list.do / goFindUserPopup | 팝업 창 열기(선택 결과 콜백) | cplw/lwst/CplwLwstRegist.jsp:L85 |
| 3 | 목록 | click | 목록 조회 | form submit(POST) | /cplw/lwst/list.do / goAction | 페이지 새로고침(목록 재조회) | cplw/lwst/CplwLwstRegist.jsp:L95 |
| 4 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cplw/lwst/insert.do, /cplw/lwst/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cplw/lwst/CplwLwstRegist.jsp:L97, cplw/lwst/CplwLwstRegist.jsp:L118 |
| 5 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cplw/lwst/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cplw/lwst/CplwLwstRegist.jsp:L98 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cplwLwstVO.lwstId}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstVO.lwstId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${empty cplwLwstVO.incdntYear}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstVO.incdntYear | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L55 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstVO.incdntYear}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstVO.incdntYear | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L56 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstVO.requestDeptId}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstVO.requestDeptId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L80 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstVO.firUserId}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstVO.firUserId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L86 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L96 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstVO.lwstId}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstVO.lwstId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L98 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="incdntYear" value="${syear }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L55 |
| JSTL <c:set> | <c:set var="incdntYear" value="${cplwLwstVO.incdntYear }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L56 |
| <spring:message> | 다국어 메시지 키 25건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L21 |
| <form:form> | <form:form commandName="cplwLwstVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 5건 (lwstId, requestDeptId, requestDeptBgnde, firUserId, firUserBgnde) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| 커스텀 태그 <ct:comm> | <ct:comm id="lwstClCdId" queryKey="selectCodeList" paramVal="CPW_052"> | 공통코드 CPW_052(소송분류) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_052" /> + /api/codes/CPW_052 | L22 |
| 커스텀 태그 <ct:comm> | <ct:comm id="instCdId" queryKey="selectCodeList" paramVal="CPW_053"> | 공통코드 CPW_053(심급) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_053" /> + /api/codes/CPW_053 | L24 |
| 커스텀 태그 <ct:comm> | <ct:comm id="progrsCdId" queryKey="selectCodeList" paramVal="CPW_054"> | 공통코드 CPW_054(진행상태) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_054" /> + /api/codes/CPW_054 | L46 |
| 커스텀 태그 <ct:comm> | <ct:comm id="resultCdId" queryKey="selectCodeList" paramVal="CPW_055"> | 공통코드 CPW_055(종결결과) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_055" /> + /api/codes/CPW_055 | L48 |
| 커스텀 태그 <ct:comm> | <ct:comm id="incdntTyCd" queryKey="selectCodeList" paramVal="CPW_051"> | 공통코드 CPW_051(사건유형) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_051" /> + /api/codes/CPW_051 | L52 |
| 커스텀 태그 <ct:comm> | <ct:comm id="incdntCdId" queryKey="selectCodeList" paramVal="CPW_057"> | 공통코드 CPW_057(사건번호 구분) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_057" /> + /api/codes/CPW_057 | L62 |
| 커스텀 태그 <ct:comm> | <ct:comm id="courtCdId" queryKey="selectCodeList" paramVal="CPW_056"> | 공통코드 CPW_056(관할법원) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_056" /> + /api/codes/CPW_056 | L68 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cplwLwstVO" staticJavascript="false" xhtml="true" cdata="f | Commons Validator 클라이언트 검증 스크립트 생성(cplwLwstVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L95 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L119 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L98 |
| 사용자/부서 찾기 | 마크업 속성/클래스(onclick·class) | common.js goFindUserPopup/goFindDeptPopup | <UserFindModal /> / <DeptFindModal /> + onSelect | L79 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L57 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L40 |

화면 스크립트 함수: `fn_setFindDept()` L106, `fn_setFindFirUser()` L113, `fn_save()` L118

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| FindDeptPopup (/find/dept/list.do) | 팝업 | lwstId, requestDeptId, requestDeptBgnde, firUserId, firUserBgnde | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| FindUserPopup (/find/user/list.do) | 팝업 | lwstId, requestDeptId, requestDeptBgnde, firUserId, firUserBgnde | 팝업(window.open, POST) | React: 모달 + onSelect/onClose 콜백 prop |
| CplwLwstList (/cplw/lwst/list.do) | 이동 | lwstId, requestDeptId, requestDeptBgnde, firUserId, firUserBgnde | 페이지 이동(form submit) | React: navigate(route, state) |
| 등록 처리 (/cplw/lwst/insert.do) | 처리 | lwstId, requestDeptId, requestDeptBgnde, firUserId, firUserBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cplw/lwst/update.do) | 처리 | lwstId, requestDeptId, requestDeptBgnde, firUserId, firUserBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 삭제 처리 (/cplw/lwst/delete.do) | 처리 | lwstId, requestDeptId, requestDeptBgnde, firUserId, firUserBgnde | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_02-001 | FN | 사건분류, 심급, 원고, 원고 대리인, 피고, 피고 대리인, 원고 소가, 피고 소가, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면 제출일자, 소장접수일, 소송 의뢰부서, 소송담당자 항목을 입력·수정해야 한다 (필수: 사건분류, 심급, 원고, 피고, 진행상태, 사건명). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_02-002 | FN | [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040101_02-003 | FN | [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040101_02-004 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/lwst/list.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_040101_02-005 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwst/insert.do, /cplw/lwst/update.do). | 유지 | 상 | ④-4 |
| REQ-FN-CPW_040101_02-006 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cplw/lwst/delete.do). | 유지 | 상 | ④-5 |
| REQ-UI-CPW_040101_02-007 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_040101_02-008 | DT | 화면에서 사용하는 서버 요청 6건(/cplw/lwst/regist.do, /cplw/lwst/modify.do, /cplw/lwst/list.do, /cplw/lwst/delete.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040101_02-009 | BR | 필수 항목(사건분류, 심급, 원고, 피고, 진행상태, 사건명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_040101_02-010 | SC | 버튼유형(COM_020) 권한에 따라 [검색, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.3 [CPW_040101_03] 소송 관리현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_03 / 소송 관리현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwst/CplwLwstView.jsp (169 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /cplw/lwstdscs/listAll.do, /cplw/lwstcost/listAll.do, /cplw/lwststrwt/listAll.do, /cplw/lwstincdnt/listAll.do, /cplw/lwstatchfile/listAll.do |
| 진입 경로 | CplwLwstController.view → /cplw/lwst/view.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 사건분류, 심급, 원고, 원고 대리인, 피고, 피고 대리인, 원고 소가, 피고 소가, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면 제출일자, 소장접수일, 소송 의뢰부서, 소송담당자 | 항목 19개 | cplw/lwst/CplwLwstView.jsp:L9-L75 |
| 포함 영역 | /cplw/lwstdscs/listAll.do | 부분 화면 포함(listAll) | cplw/lwst/CplwLwstView.jsp:L102 |
| 포함 영역 | /cplw/lwstcost/listAll.do | 부분 화면 포함(listAll) | cplw/lwst/CplwLwstView.jsp:L110 |
| 포함 영역 | /cplw/lwststrwt/listAll.do | 부분 화면 포함(listAll) | cplw/lwst/CplwLwstView.jsp:L118 |
| 포함 영역 | /cplw/lwstincdnt/listAll.do | 부분 화면 포함(listAll) | cplw/lwst/CplwLwstView.jsp:L126 |
| 포함 영역 | /cplw/lwstatchfile/listAll.do | 부분 화면 포함(listAll) | cplw/lwst/CplwLwstView.jsp:L134 |
| 버튼 영역 | 목록, 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwst/CplwLwstView.jsp:L78-L82 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사건분류 | lwstClCdNm | 표시(조회) | - | - | - | ${cplwLwstVO.lwstClCdNm} | - | 출력 · 표 #1 L9 |
| 2 | 심급 | instCdNm | 표시(조회) | - | - | - | ${cplwLwstVO.instCdNm} | - | 출력 · 표 #1 L9 |
| 3 | 원고 | acusrNm | 표시(조회) | - | - | 최대 200 byte | ${cplwLwstVO.acusrNm} | - | 출력 · 표 #1 L9 |
| 4 | 원고 대리인 | acusrAgent | 표시(조회) | - | - | 최대 200 byte | ${cplwLwstVO.acusrAgent} | - | 출력 · 표 #1 L9 |
| 5 | 피고 | prsnerNm | 표시(조회) | - | - | 최대 200 byte | ${cplwLwstVO.prsnerNm} | - | 출력 · 표 #1 L9 |
| 6 | 피고 대리인 | prsnerAgent | 표시(조회) | - | - | 최대 200 byte | ${cplwLwstVO.prsnerAgent} | - | 출력 · 표 #1 L9 |
| 7 | 원고 소가 | acusrStrwt | 표시(조회) | - | - | 최대 30자 | ${cplwLwstVO.acusrStrwt} | - | 출력 · 표 #1 L9 |
| 8 | 피고 소가 | prsnerStrwt | 표시(조회) | - | - | 최대 30자 | ${cplwLwstVO.prsnerStrwt} | - | 출력 · 표 #1 L9 |
| 9 | 진행상태 | progrsCdNm | 표시(조회) | - | - | - | ${cplwLwstVO.progrsCdNm} | - | 출력 · 표 #1 L9 |
| 10 | 소송결과 | resultCdNm | 표시(조회) | - | - | - | ${cplwLwstVO.resultCdNm} | - | 출력 · 표 #1 L9 |
| 11 | 사건명 | incdntTyCdNm | 표시(조회) | - | - | - | ${cplwLwstVO.incdntTyCdNm} | - | 출력 · 표 #1 L9 |
| 12 | 사건년도 | incdntYear | 표시(조회) | - | - | - | ${cplwLwstVO.incdntYear} | - | 출력 · 표 #1 L9 |
| 13 | 사건구분코드 | incdntCdNm | 표시(조회) | - | - | - | ${cplwLwstVO.incdntCdNm} | - | 출력 · 표 #1 L9 |
| 14 | 사건번호 | incdntNo | 표시(조회) | - | - | - | ${cplwLwstVO.incdntNo} | - | 출력 · 표 #1 L9 |
| 15 | 관할법원 | courtCdNm | 표시(조회) | - | - | - | ${cplwLwstVO.courtCdNm} | - | 출력 · 표 #1 L9 |
| 16 | 서면 제출일자 | docmntDe | 표시(조회) | - | - | date | ${cplwLwstVO.docmntDe} | - | 출력 · 표 #1 L9 |
| 17 | 소장접수일 | rceptDe | 표시(조회) | - | - | date | ${cplwLwstVO.rceptDe} | - | 출력 · 표 #1 L9 |
| 18 | 소송 의뢰부서 | requestDeptNm | 표시(조회) | - | - | - | ${cplwLwstVO.requestDeptNm} | - | 출력 · 표 #1 L9 |
| 19 | 소송담당자 | firUserNm | 표시(조회) | - | - | - | ${cplwLwstVO.firUserNm} | - | 출력 · 표 #1 L9 |
| 20 | 소송담당자 | firUserDeptNm | 표시(조회) | - | - | - | ${cplwLwstVO.firUserDeptNm} | - | 출력 · 표 #1 L9 |
| 21 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstVO.lwstId} | - | 화면 간 전달 값 · L6 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 목록 | click | 목록 조회 | 스크립트 처리 | /cplw/lwst/search.do / goSrchList | 화면 내 처리 | cplw/lwst/CplwLwstView.jsp:L78 |
| 2 | 신규등록 | click | 등록 화면 | form submit(POST) | /cplw/lwst/regist.do / goAction | 페이지 이동(새로고침) | cplw/lwst/CplwLwstView.jsp:L80 |
| 3 | 수정 | click | 수정 화면 | form submit(POST) | /cplw/lwst/modify.do / goAction | 페이지 이동(새로고침) | cplw/lwst/CplwLwstView.jsp:L81 |
| 4 | 삭제 | click | 삭제 처리 | confirm 후 form submit(POST) | /cplw/lwst/delete.do / goDelete | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cplw/lwst/CplwLwstView.jsp:L82 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${!empty cplwLwstVO.firUserDeptNm}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstVO.firUserDeptNm | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L73 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L79 |
| <spring:message> | 다국어 메시지 키 28건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="cplwLwstVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/cplw/lwstdscs/listAll.do"> | 서버 측 부분화면 포함(부분 화면 포함(listAll)) | <ListAll /> | L102 |
| <c:import> | <c:import url="/cplw/lwstcost/listAll.do"> | 서버 측 부분화면 포함(부분 화면 포함(listAll)) | <ListAll /> | L110 |
| <c:import> | <c:import url="/cplw/lwststrwt/listAll.do"> | 서버 측 부분화면 포함(부분 화면 포함(listAll)) | <ListAll /> | L118 |
| <c:import> | <c:import url="/cplw/lwstincdnt/listAll.do"> | 서버 측 부분화면 포함(부분 화면 포함(listAll)) | <ListAll /> | L126 |
| <c:import> | <c:import url="/cplw/lwstatchfile/listAll.do"> | 서버 측 부분화면 포함(부분 화면 포함(listAll)) | <ListAll /> | L134 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 마크업 속성/클래스(onclick·class) | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L80 |
| 알림/확인 | 마크업 속성/클래스(onclick·class) | window.alert / confirm | Toast / <ConfirmModal /> | L82 |
| 팝업 호출 | 인라인 <script> 함수 | common.js goPopupPost (window.open + POST form) | <Modal /> + 콜백 prop | L148 |
| 탭 전환 | 마크업 속성/클래스(onclick·class) | Bootstrap tab / common.js setTabChange | <Tabs /> 컴포넌트 | L90 |

화면 스크립트 함수: `fn_addItem()` L146, `fn_view()` L151

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLwstList (/cplw/lwst/search.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLwstRegist (/cplw/lwst/regist.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLwstRegist (/cplw/lwst/modify.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| 삭제 처리 (/cplw/lwst/delete.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| CplwLwstDscsList (/cplw/lwstdscs/listAll.do) | 포함 | plwstId | 서버 include(c:import) | React: <ListAll /> |
| CplwLwstCostList (/cplw/lwstcost/listAll.do) | 포함 | plwstId | 서버 include(c:import) | React: <ListAll /> |
| CplwLwstStrwtList (/cplw/lwststrwt/listAll.do) | 포함 | plwstId | 서버 include(c:import) | React: <ListAll /> |
| CplwLwstIncdntList (/cplw/lwstincdnt/listAll.do) | 포함 | plwstId | 서버 include(c:import) | React: <ListAll /> |
| CplwLwstAtchFileList (/cplw/lwstatchfile/listAll.do) | 포함 | plwstId | 서버 include(c:import) | React: <ListAll /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_03-001 | FN | 사건분류, 심급, 원고, 원고 대리인, 피고, 피고 대리인, 원고 소가, 피고 소가, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면 제출일자, 소장접수일, 소송 의뢰부서, 소송담당자 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_03-002 | FN | [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/lwst/search.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040101_03-003 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwst/regist.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040101_03-004 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwst/modify.do). | 유지 | 상 | ④-3 |
| REQ-FN-CPW_040101_03-005 | FN | [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cplw/lwst/delete.do). | 유지 | 상 | ④-4 |
| REQ-UI-CPW_040101_03-006 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_040101_03-007 | DT | 화면에서 사용하는 서버 요청 11건(/cplw/lwst/view.do, /cplw/lwst/search.do, /cplw/lwst/regist.do, /cplw/lwst/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_03-008 | SC | 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.4 [CPW_040101_04] 소송 관리현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_04 / 소송 관리현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstatchfile/CplwLwstAtchFileList.jsp (53 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLwstAtchFileController.list → /cplw/lwstatchfile/list.do; CplwLwstAtchFileController.listAll → /cplw/lwstatchfile/listAll.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(3개 컬럼) | 행 클릭: fn_view('atchfile','${r.lwstId}','${r.atchFileSn}'); | cplw/lwstatchfile/CplwLwstAtchFileList.jsp:L12-L34 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstatchfile/CplwLwstAtchFileList.jsp:L9 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 심급 | instCdNm | 출력(그리드) | - | - | - | ${list[].instCdNm} | - | 목록 표 #1 L12 |
| 2 | 판결문 | fileNm | 출력(그리드) | - | - | - | ${list[].fileNm} | - | 목록 표 #1 L12 |
| 3 | 내용 | atchFileRm | 출력(그리드) | - | - | - | ${list[].atchFileRm} | - | 목록 표 #1 L12 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addItem() | 화면 내 처리 | cplw/lwstatchfile/CplwLwstAtchFileList.jsp:L9 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_view('atchfile','${r.lwstId}','${r.atchFileSn}'); | 화면 내 처리 | cplw/lwstatchfile/CplwLwstAtchFileList.jsp:L12 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L26 |
| <spring:message> | 다국어 메시지 키 4건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L38 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L46 |

화면 스크립트 함수: `fn_ajaxAtchFileList()` L37

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 목록 조회 (/cplw/lwstatchfile/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_04-001 | FN | '표 #1' 목록에 심급, 판결문, 내용 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_04-002 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPW_040101_04-003 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_040101_04-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040101_04-005 | DT | 화면에서 사용하는 서버 요청 4건(/cplw/lwstatchfile/list.do, /cplw/lwstatchfile/listAll.do, /cplw/lwstatchfile/regist.do, /cplw/lwstatchfile/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_04-006 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.5 [CPW_040101_05] 소송 관리현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_05 / 소송 관리현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp (65 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CplwLwstAtchFileController.regist → /cplw/lwstatchfile/regist.do; CplwLwstAtchFileController.modify → /cplw/lwstatchfile/modify.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 심급, 내용, 판결문 파일첨부 | 항목 3개 · 필수 2개 | cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp:L13-L38 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp:L32 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp:L42 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 심급 | instCdId | 선택(콤보) | Y | - | - | ${cplwLwstAtchFileVO.instCdId} | 공통코드 CPW_053(심급) | 입력 · 표 #1 L13 |
| 2 | 내용 | atchFileRm | 장문(textarea) | N | - | 최대 1000자 | ${cplwLwstAtchFileVO.atchFileRm} | - | 입력 · 표 #1 L13 |
| 3 | 판결문 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L13 |
| 4 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstAtchFileVO.lwstId} | - | 화면 간 전달 값 · L10 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cplw/lwstatchfile/insert.do, /cplw/lwstatchfile/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp:L42, cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp:L50 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cplwLwstAtchFileVO.atchFileSn}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstAtchFileVO.atchFileSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L41 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 7건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L22 |
| <form:form> | <form:form commandName="cplwLwstAtchFileVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L10 |
| 커스텀 태그 <ct:comm> | <ct:comm id="instCdId" queryKey="selectCodeList" paramVal="CPW_053"> | 공통코드 CPW_053(심급) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_053" /> + /api/codes/CPW_053 | L23 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L32 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cplwLwstAtchFileVO" staticJavascript="false" xhtml="true"  | Commons Validator 클라이언트 검증 스크립트 생성(cplwLwstAtchFileVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L58 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L32 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L51 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L54 |

화면 스크립트 함수: `fn_save()` L50

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 등록 처리 (/cplw/lwstatchfile/insert.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cplw/lwstatchfile/update.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_05-001 | FN | 심급, 내용, 판결문 파일첨부 항목을 입력·수정해야 한다 (필수: 심급, 판결문 파일첨부). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_05-002 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwstatchfile/insert.do, /cplw/lwstatchfile/update.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPW_040101_05-003 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_040101_05-004 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lwstatchfile/regist.do, /cplw/lwstatchfile/modify.do, /file/fileUpload.do, /cplw/lwstatchfile/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040101_05-005 | BR | 필수 항목(심급) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_040101_05-006 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_05-007 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.6 [CPW_040101_06] 소송 관리현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_06 / 소송 관리현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstatchfile/CplwLwstAtchFileView.jsp (69 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CplwLwstAtchFileController.view → /cplw/lwstatchfile/view.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 심급, 내용, 판결문 파일첨부 | 항목 3개 | cplw/lwstatchfile/CplwLwstAtchFileView.jsp:L12-L35 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cplw/lwstatchfile/CplwLwstAtchFileView.jsp:L30 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstatchfile/CplwLwstAtchFileView.jsp:L39-L41 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 심급 | instCdNm | 표시(조회) | - | - | - | ${cplwLwstAtchFileVO.instCdNm} | - | 출력 · 표 #1 L12 |
| 2 | 내용 | atchFileRm | 장문(textarea) | - | - | 최대 1000자 | ${cplwLwstAtchFileVO.atchFileRm} | - | 출력 · 표 #1 L12 |
| 3 | 판결문 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L12 |
| 4 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstAtchFileVO.lwstId} | - | 화면 간 전달 값 · L9 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cplw/lwstatchfile/regist.do / goAction | 페이지 이동(새로고침) | cplw/lwstatchfile/CplwLwstAtchFileView.jsp:L39 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cplw/lwstatchfile/modify.do / goAction | 페이지 이동(새로고침) | cplw/lwstatchfile/CplwLwstAtchFileView.jsp:L40 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cplw/lwstatchfile/ajaxDelete.do / fn_del | 응답(JSON) 처리 후 화면 갱신 | cplw/lwstatchfile/CplwLwstAtchFileView.jsp:L41, cplw/lwstatchfile/CplwLwstAtchFileView.jsp:L59 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cplwLwstAtchFileVO.atchFileSn}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstAtchFileVO.atchFileSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstAtchFileVO.lwstId}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstAtchFileVO.lwstId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L41 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L6 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| <spring:message> | 다국어 메시지 키 8건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="cplwLwstAtchFileVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L30 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L39 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L61 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L60 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L52 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L48 |

화면 스크립트 함수: `fn_del()` L59

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLwstAtchFileRegist (/cplw/lwstatchfile/regist.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLwstAtchFileRegist (/cplw/lwstatchfile/modify.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cplw/lwstatchfile/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_06-001 | FN | 심급, 내용, 판결문 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_06-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwstatchfile/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040101_06-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwstatchfile/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040101_06-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cplw/lwstatchfile/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_040101_06-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_040101_06-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040101_06-007 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lwstatchfile/view.do, /file/fileList.do, /cplw/lwstatchfile/regist.do, /cplw/lwstatchfile/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_06-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_06-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.7 [CPW_040101_07] 소송 관리현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_07 / 소송 관리현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstcost/CplwLwstCostList.jsp (63 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | - |
| 진입 경로 | CplwLwstCostController.list → /cplw/lwstcost/list.do; CplwLwstCostController.listAll → /cplw/lwstcost/listAll.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | 행 클릭: fn_view('cost','${r.lwstId}','${r.costSn}'); | cplw/lwstcost/CplwLwstCostList.jsp:L11-L42 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstcost/CplwLwstCostList.jsp:L8 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 1심 착수금 | firInstDepst | 출력(그리드) | - | - | - | ${list[].firInstDepst} | - | 목록 표 #1 L11 |
| 2 | 1심 성공 보수금 | firInstRwmny | 출력(그리드) | - | - | - | ${list[].firInstRwmny} | - | 목록 표 #1 L11 |
| 3 | 2심 착수금 | seInstDepst | 출력(그리드) | - | - | - | ${list[].seInstDepst} | - | 목록 표 #1 L11 |
| 4 | 2심 성공 보수금 | seInstRwmny | 출력(그리드) | - | - | - | ${list[].seInstRwmny} | - | 목록 표 #1 L11 |
| 5 | 3심 착수금 | thrInstDepst | 출력(그리드) | - | - | - | ${list[].thrInstDepst} | - | 목록 표 #1 L11 |
| 6 | 3심 성공 보수금 | thrInstRwmny | 출력(그리드) | - | - | - | ${list[].thrInstRwmny} | - | 목록 표 #1 L11 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addItem() | 화면 내 처리 | cplw/lwstcost/CplwLwstCostList.jsp:L8 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_view('cost','${r.lwstId}','${r.costSn}'); | 화면 내 처리 | cplw/lwstcost/CplwLwstCostList.jsp:L11 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L6 |
| JSTL <c:if> | <c:if test="${!empty r.firInstDepst}"> | 데이터 존재 여부에 따른 표시 — !empty r.firInstDepst | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L33 |
| JSTL <c:if> | <c:if test="${!empty r.firInstRwmny}"> | 데이터 존재 여부에 따른 표시 — !empty r.firInstRwmny | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L34 |
| JSTL <c:if> | <c:if test="${!empty r.seInstDepst}"> | 데이터 존재 여부에 따른 표시 — !empty r.seInstDepst | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L35 |
| JSTL <c:if> | <c:if test="${!empty r.seInstRwmny}"> | 데이터 존재 여부에 따른 표시 — !empty r.seInstRwmny | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${!empty r.thrInstDepst}"> | 데이터 존재 여부에 따른 표시 — !empty r.thrInstDepst | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L37 |
| JSTL <c:if> | <c:if test="${!empty r.thrInstRwmny}"> | 데이터 존재 여부에 따른 표시 — !empty r.thrInstRwmny | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L38 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L31 |
| <spring:message> | 다국어 메시지 키 19건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L8 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L45 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L56 |

화면 스크립트 함수: `fn_ajaxCostList()` L44

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 목록 조회 (/cplw/lwstcost/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_07-001 | FN | '표 #1' 목록에 1심 착수금, 1심 성공 보수금, 2심 착수금, 2심 성공 보수금, 3심 착수금, 3심 성공 보수금 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_07-002 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPW_040101_07-003 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_040101_07-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040101_07-005 | DT | 화면에서 사용하는 서버 요청 4건(/cplw/lwstcost/list.do, /cplw/lwstcost/listAll.do, /cplw/lwstcost/regist.do, /cplw/lwstcost/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_07-006 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.8 [CPW_040101_08] 소송 관리현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_08 / 소송 관리현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstcost/CplwLwstCostRegist.jsp (76 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CplwLwstCostController.regist → /cplw/lwstcost/regist.do; CplwLwstCostController.modify → /cplw/lwstcost/modify.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 1심 착수금, 1심 성공 보수금, 2심 착수금, 2심 성공 보수금, 3심 착수금, 3심 성공 보수금, 파일첨부 | 항목 7개 · 필수 2개 | cplw/lwstcost/CplwLwstCostRegist.jsp:L12-L51 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cplw/lwstcost/CplwLwstCostRegist.jsp:L46 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstcost/CplwLwstCostRegist.jsp:L55 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 1심 착수금 | firInstDepst | 텍스트 | Y | - | 최대 30자 | ${cplwLwstCostVO.firInstDepst} | - | 입력 · 표 #1 L12 |
| 2 | 1심 성공 보수금 | firInstRwmny | 텍스트 | Y | - | 최대 30자 | ${cplwLwstCostVO.firInstRwmny} | - | 입력 · 표 #1 L12 |
| 3 | 2심 착수금 | seInstDepst | 텍스트 | N | - | 최대 30자 | ${cplwLwstCostVO.seInstDepst} | - | 입력 · 표 #1 L12 |
| 4 | 2심 성공 보수금 | seInstRwmny | 텍스트 | N | - | 최대 30자 | ${cplwLwstCostVO.seInstRwmny} | - | 입력 · 표 #1 L12 |
| 5 | 3심 착수금 | thrInstDepst | 텍스트 | N | - | 최대 30자 | ${cplwLwstCostVO.thrInstDepst} | - | 입력 · 표 #1 L12 |
| 6 | 3심 성공 보수금 | thrInstRwmny | 텍스트 | N | - | 최대 30자 | ${cplwLwstCostVO.thrInstRwmny} | - | 입력 · 표 #1 L12 |
| 7 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L12 |
| 8 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstCostVO.lwstId} | - | 화면 간 전달 값 · L9 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cplw/lwstcost/insert.do, /cplw/lwstcost/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cplw/lwstcost/CplwLwstCostRegist.jsp:L55, cplw/lwstcost/CplwLwstCostRegist.jsp:L63 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cplwLwstCostVO.costSn}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstCostVO.costSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L54 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 9건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="cplwLwstCostVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L46 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cplwLwstCostVO" staticJavascript="false" xhtml="true" cdat | Commons Validator 클라이언트 검증 스크립트 생성(cplwLwstCostVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L69 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L46 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L64 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L68 |
| 입력 마스킹 | 마크업 속성/클래스(onclick·class) | common.js setNum/setNumComma/setAlphaNum | 입력 마스크 유틸 / Zod 변환 | L21 |

화면 스크립트 함수: `fn_save()` L63

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 등록 처리 (/cplw/lwstcost/insert.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cplw/lwstcost/update.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_08-001 | FN | 1심 착수금, 1심 성공 보수금, 2심 착수금, 2심 성공 보수금, 3심 착수금, 3심 성공 보수금, 파일첨부 항목을 입력·수정해야 한다 (필수: 1심 착수금, 1심 성공 보수금). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_08-002 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwstcost/insert.do, /cplw/lwstcost/update.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPW_040101_08-003 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_040101_08-004 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lwstcost/regist.do, /cplw/lwstcost/modify.do, /file/fileUpload.do, /cplw/lwstcost/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040101_08-005 | BR | 필수 항목(1심 착수금, 1심 성공 보수금) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_040101_08-006 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_08-007 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.9 [CPW_040101_09] 소송 관리현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_09 / 소송 관리현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstcost/CplwLwstCostView.jsp (84 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CplwLwstCostController.view → /cplw/lwstcost/view.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 1심 착수금, 1심 성공 보수금, 2심 착수금, 2심 성공 보수금, 3심 착수금, 3심 성공 보수금, 파일첨부 | 항목 7개 | cplw/lwstcost/CplwLwstCostView.jsp:L11-L50 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cplw/lwstcost/CplwLwstCostView.jsp:L45 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstcost/CplwLwstCostView.jsp:L54-L56 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 1심 착수금 | firInstDepst | 표시(조회) | - | - | 최대 30자 | ${cplwLwstCostVO.firInstDepst} | - | 출력 · 표 #1 L11 |
| 2 | 1심 성공 보수금 | firInstRwmny | 표시(조회) | - | - | 최대 30자 | ${cplwLwstCostVO.firInstRwmny} | - | 출력 · 표 #1 L11 |
| 3 | 2심 착수금 | seInstDepst | 표시(조회) | - | - | 최대 30자 | ${cplwLwstCostVO.seInstDepst} | - | 출력 · 표 #1 L11 |
| 4 | 2심 성공 보수금 | seInstRwmny | 표시(조회) | - | - | 최대 30자 | ${cplwLwstCostVO.seInstRwmny} | - | 출력 · 표 #1 L11 |
| 5 | 3심 착수금 | thrInstDepst | 표시(조회) | - | - | 최대 30자 | ${cplwLwstCostVO.thrInstDepst} | - | 출력 · 표 #1 L11 |
| 6 | 3심 성공 보수금 | thrInstRwmny | 표시(조회) | - | - | 최대 30자 | ${cplwLwstCostVO.thrInstRwmny} | - | 출력 · 표 #1 L11 |
| 7 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L11 |
| 8 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstCostVO.lwstId} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cplw/lwstcost/regist.do / goAction | 페이지 이동(새로고침) | cplw/lwstcost/CplwLwstCostView.jsp:L54 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cplw/lwstcost/modify.do / goAction | 페이지 이동(새로고침) | cplw/lwstcost/CplwLwstCostView.jsp:L55 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cplw/lwstcost/ajaxDelete.do / fn_del | 응답(JSON) 처리 후 화면 갱신 | cplw/lwstcost/CplwLwstCostView.jsp:L56, cplw/lwstcost/CplwLwstCostView.jsp:L74 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cplwLwstCostVO.costSn}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstCostVO.costSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstCostVO.firInstRwmny}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstCostVO.firInstRwmny | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L20 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstCostVO.seInstDepst}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstCostVO.seInstDepst | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L28 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstCostVO.seInstRwmny}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstCostVO.seInstRwmny | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L32 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstCostVO.thrInstDepst}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstCostVO.thrInstDepst | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L36 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstCostVO.thrInstRwmny}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstCostVO.thrInstRwmny | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L40 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L53 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstCostVO.lwstId}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstCostVO.lwstId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L56 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L6 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| <spring:message> | 다국어 메시지 키 17건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L19 |
| <form:form> | <form:form commandName="cplwLwstCostVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L45 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L54 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L76 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L75 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L67 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L63 |

화면 스크립트 함수: `fn_del()` L74

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLwstCostRegist (/cplw/lwstcost/regist.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLwstCostRegist (/cplw/lwstcost/modify.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cplw/lwstcost/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_09-001 | FN | 1심 착수금, 1심 성공 보수금, 2심 착수금, 2심 성공 보수금, 3심 착수금, 3심 성공 보수금, 파일첨부 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_09-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwstcost/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040101_09-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwstcost/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040101_09-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cplw/lwstcost/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_040101_09-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_040101_09-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040101_09-007 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lwstcost/view.do, /file/fileList.do, /cplw/lwstcost/regist.do, /cplw/lwstcost/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_09-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_09-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.10 [CPW_040101_10] 소송 관리현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_10 / 소송 관리현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstdscs/CplwLwstDscsList.jsp (66 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLwstDscsController.list → /cplw/lwstdscs/list.do; CplwLwstDscsController.listAll → /cplw/lwstdscs/listAll.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(6개 컬럼) | 행 클릭: fn_view('dscs','${r.lwstId}','${r.dscsSn}'); | cplw/lwstdscs/CplwLwstDscsList.jsp:L12-L43 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstdscs/CplwLwstDscsList.jsp:L9 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 변론일자 | dscsDe | 출력(그리드) | - | - | - | ${dlist[].dscsDe} | - | 목록 표 #1 L12 |
| 2 | 차회기일자 | nextDscsDe | 출력(그리드) | - | - | - | ${dlist[].nextDscsDe} | - | 목록 표 #1 L12 |
| 3 | 당사주장 | istryAssr | 출력(그리드) | - | - | - | ${dlist[].istryAssr} | - | 목록 표 #1 L12 |
| 4 | 상대방주장 | partnAssr | 출력(그리드) | - | - | - | ${dlist[].partnAssr} | - | 목록 표 #1 L12 |
| 5 | 재판부입장 | jdgmtPos | 출력(그리드) | - | - | - | ${dlist[].jdgmtPos} | - | 목록 표 #1 L12 |
| 6 | 비고 | dscsRm | 출력(그리드) | - | - | - | ${dlist[].dscsRm} | - | 목록 표 #1 L12 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addItem() | 화면 내 처리 | cplw/lwstdscs/CplwLwstDscsList.jsp:L9 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_view('dscs','${r.lwstId}','${r.dscsSn}'); | 화면 내 처리 | cplw/lwstdscs/CplwLwstDscsList.jsp:L12 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:forEach> | <c:forEach items="${dlist}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L32 |
| <spring:message> | 다국어 메시지 키 7건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L47 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L58 |

화면 스크립트 함수: `fn_ajaxDscsList()` L46

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 목록 조회 (/cplw/lwstdscs/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_10-001 | FN | '표 #1' 목록에 변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_10-002 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPW_040101_10-003 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_040101_10-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040101_10-005 | DT | 화면에서 사용하는 서버 요청 4건(/cplw/lwstdscs/list.do, /cplw/lwstdscs/listAll.do, /cplw/lwstdscs/regist.do, /cplw/lwstdscs/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_10-006 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.11 [CPW_040101_11] 소송 관리현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_11 / 소송 관리현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstdscs/CplwLwstDscsRegist.jsp (82 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CplwLwstDscsController.regist → /cplw/lwstdscs/regist.do; CplwLwstDscsController.modify → /cplw/lwstdscs/modify.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장, 비고, 파일첨부 | 항목 7개 · 필수 5개 | cplw/lwstdscs/CplwLwstDscsRegist.jsp:L12-L49 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cplw/lwstdscs/CplwLwstDscsRegist.jsp:L44 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstdscs/CplwLwstDscsRegist.jsp:L53 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 변론일자 | dscsDe | 날짜 | Y | - | date | ${cplwLwstDscsVO.dscsDe} | - | 입력 · 표 #1 L12 |
| 2 | 차회기일자 | nextDscsDe | 날짜 | Y | - | date | ${cplwLwstDscsVO.nextDscsDe} | - | 입력 · 표 #1 L12 |
| 3 | 당사주장 | istryAssr | 장문(textarea) | Y | - | 최대 4000 byte | ${cplwLwstDscsVO.istryAssr} | - | 입력 · 표 #1 L12 |
| 4 | 상대방주장 | partnAssr | 장문(textarea) | Y | - | 최대 4000 byte | ${cplwLwstDscsVO.partnAssr} | - | 입력 · 표 #1 L12 |
| 5 | 재판부입장 | jdgmtPos | 장문(textarea) | Y | - | 최대 4000 byte | ${cplwLwstDscsVO.jdgmtPos} | - | 입력 · 표 #1 L12 |
| 6 | 비고 | dscsRm | 장문(textarea) | N | - | 최대 1000 byte | ${cplwLwstDscsVO.dscsRm} | - | 입력 · 표 #1 L12 |
| 7 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L12 |
| 8 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstDscsVO.lwstId} | - | 화면 간 전달 값 · L9 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cplw/lwstdscs/insert.do, /cplw/lwstdscs/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cplw/lwstdscs/CplwLwstDscsRegist.jsp:L53, cplw/lwstdscs/CplwLwstDscsRegist.jsp:L69 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cplwLwstDscsVO.dscsSn}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstDscsVO.dscsSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 9건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="cplwLwstDscsVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L44 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cplwLwstDscsVO" staticJavascript="false" xhtml="true" cdat | Commons Validator 클라이언트 검증 스크립트 생성(cplwLwstDscsVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L75 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L44 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L70 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L74 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L21 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L61 |

화면 스크립트 함수: `fn_save()` L69

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 등록 처리 (/cplw/lwstdscs/insert.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cplw/lwstdscs/update.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_11-001 | FN | 변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장, 비고, 파일첨부 항목을 입력·수정해야 한다 (필수: 변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_11-002 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwstdscs/insert.do, /cplw/lwstdscs/update.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPW_040101_11-003 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_040101_11-004 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lwstdscs/regist.do, /cplw/lwstdscs/modify.do, /file/fileUpload.do, /cplw/lwstdscs/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040101_11-005 | BR | 필수 항목(변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_040101_11-006 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_11-007 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.12 [CPW_040101_12] 소송 관리현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_12 / 소송 관리현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstdscs/CplwLwstDscsView.jsp (80 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CplwLwstDscsController.view → /cplw/lwstdscs/view.do |
| 호출 파라미터 | lwstId, dscsSn |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장, 비고, 파일첨부 | 항목 7개 | cplw/lwstdscs/CplwLwstDscsView.jsp:L9-L46 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cplw/lwstdscs/CplwLwstDscsView.jsp:L41 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstdscs/CplwLwstDscsView.jsp:L50-L52 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 변론일자 | dscsDe | 표시(조회) | - | - | date | ${cplwLwstDscsVO.dscsDe} | - | 출력 · 표 #1 L9 |
| 2 | 차회기일자 | nextDscsDe | 표시(조회) | - | - | date | ${cplwLwstDscsVO.nextDscsDe} | - | 출력 · 표 #1 L9 |
| 3 | 당사주장 | istryAssr | 장문(textarea) | - | - | 최대 4000 byte | ${cplwLwstDscsVO.istryAssr} | - | 출력 · 표 #1 L9 |
| 4 | 상대방주장 | partnAssr | 장문(textarea) | - | - | 최대 4000 byte | ${cplwLwstDscsVO.partnAssr} | - | 출력 · 표 #1 L9 |
| 5 | 재판부입장 | jdgmtPos | 장문(textarea) | - | - | 최대 4000 byte | ${cplwLwstDscsVO.jdgmtPos} | - | 출력 · 표 #1 L9 |
| 6 | 비고 | dscsRm | 장문(textarea) | - | - | 최대 1000 byte | ${cplwLwstDscsVO.dscsRm} | - | 출력 · 표 #1 L9 |
| 7 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L9 |
| 8 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstDscsVO.lwstId} | - | 화면 간 전달 값 · L6 |
| 9 | dscsSn | dscsSn | hidden | - | - | - | ${cplwLwstDscsVO.dscsSn} | - | 화면 간 전달 값 · L7 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cplw/lwstdscs/regist.do / goAction | 페이지 이동(새로고침) | cplw/lwstdscs/CplwLwstDscsView.jsp:L50 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cplw/lwstdscs/modify.do / goAction | 페이지 이동(새로고침) | cplw/lwstdscs/CplwLwstDscsView.jsp:L51 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cplw/lwstdscs/ajaxDelete.do / fn_del | 응답(JSON) 처리 후 화면 갱신 | cplw/lwstdscs/CplwLwstDscsView.jsp:L52, cplw/lwstdscs/CplwLwstDscsView.jsp:L70 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L49 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstDscsVO.lwstId}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstDscsVO.lwstId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| <spring:message> | 다국어 메시지 키 11건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L17 |
| <form:form> | <form:form commandName="cplwLwstDscsVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 2건 (lwstId, dscsSn) | 화면 간 키·상태 전달 | state / URL 파라미터 | L6 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L41 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L50 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L72 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L71 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L63 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L59 |

화면 스크립트 함수: `fn_del()` L70

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLwstDscsRegist (/cplw/lwstdscs/regist.do) | 이동 | lwstId, dscsSn | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLwstDscsRegist (/cplw/lwstdscs/modify.do) | 이동 | lwstId, dscsSn | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cplw/lwstdscs/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_12-001 | FN | 변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장, 비고, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_12-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwstdscs/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040101_12-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwstdscs/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040101_12-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cplw/lwstdscs/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_040101_12-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_040101_12-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040101_12-007 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lwstdscs/view.do, /file/fileList.do, /cplw/lwstdscs/regist.do, /cplw/lwstdscs/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_12-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_12-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.13 [CPW_040101_13] 소송 관리현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_13 / 소송 관리현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstincdnt/CplwLwstIncdntList.jsp (61 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLwstIncdntController.list → /cplw/lwstincdnt/list.do; CplwLwstIncdntController.listAll → /cplw/lwstincdnt/listAll.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | 행 클릭: fn_view('incdnt','${r.lwstId}','${r.incdntSn}'); | cplw/lwstincdnt/CplwLwstIncdntList.jsp:L12-L40 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstincdnt/CplwLwstIncdntList.jsp:L9 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사건일자 | incdntDe | 출력(그리드) | - | - | - | ${list[].incdntDe} | - | 목록 표 #1 L12 |
| 2 | 사건분류 | incdntClCdNm | 출력(그리드) | - | - | - | ${list[].incdntClCdNm} | - | 목록 표 #1 L12 |
| 3 | 진행사항 | progrsMatter | 출력(그리드) | - | - | - | ${list[].progrsMatter} | - | 목록 표 #1 L12 |
| 4 | 관련 판례 | relatePrcdnt | 출력(그리드) | - | - | - | ${list[].relatePrcdnt} | - | 목록 표 #1 L12 |
| 5 | 비고 | incdntRm | 출력(그리드) | - | - | - | ${list[].incdntRm} | - | 목록 표 #1 L12 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addItem() | 화면 내 처리 | cplw/lwstincdnt/CplwLwstIncdntList.jsp:L9 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_view('incdnt','${r.lwstId}','${r.incdntSn}'); | 화면 내 처리 | cplw/lwstincdnt/CplwLwstIncdntList.jsp:L12 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L30 |
| <spring:message> | 다국어 메시지 키 6건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L44 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L54 |

화면 스크립트 함수: `fn_ajaxIncdntList()` L43

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 목록 조회 (/cplw/lwstincdnt/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_13-001 | FN | '표 #1' 목록에 사건일자, 사건분류, 진행사항, 관련 판례, 비고 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_13-002 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPW_040101_13-003 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_040101_13-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040101_13-005 | DT | 화면에서 사용하는 서버 요청 4건(/cplw/lwstincdnt/list.do, /cplw/lwstincdnt/listAll.do, /cplw/lwstincdnt/regist.do, /cplw/lwstincdnt/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_13-006 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.14 [CPW_040101_14] 소송 관리현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_14 / 소송 관리현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstincdnt/CplwLwstIncdntRegist.jsp (76 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CplwLwstIncdntController.regist → /cplw/lwstincdnt/regist.do; CplwLwstIncdntController.modify → /cplw/lwstincdnt/modify.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 사건일자, 사건분류, 진행사항, 관련 판례, 비고, 파일첨부 | 항목 6개 · 필수 2개 | cplw/lwstincdnt/CplwLwstIncdntRegist.jsp:L12-L47 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cplw/lwstincdnt/CplwLwstIncdntRegist.jsp:L42 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstincdnt/CplwLwstIncdntRegist.jsp:L51 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사건일자 | incdntDe | 날짜 | Y | - | date | ${cplwLwstIncdntVO.incdntDe} | - | 입력 · 표 #1 L12 |
| 2 | 사건분류 | incdntClCdId | 선택(콤보) | Y | - | 최대 4000 byte | ${cplwLwstIncdntVO.incdntClCdId} | 공통코드 CPW_053(심급) | 입력 · 표 #1 L12 |
| 3 | 진행사항 | progrsMatter | 장문(textarea) | N | - | 최대 4000 byte | ${cplwLwstIncdntVO.progrsMatter} | - | 입력 · 표 #1 L12 |
| 4 | 관련 판례 | relatePrcdnt | 장문(textarea) | N | - | 최대 4000 byte | ${cplwLwstIncdntVO.relatePrcdnt} | - | 입력 · 표 #1 L12 |
| 5 | 비고 | incdntRm | 장문(textarea) | N | - | 최대 1000 byte | ${cplwLwstIncdntVO.incdntRm} | - | 입력 · 표 #1 L12 |
| 6 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L12 |
| 7 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstIncdntVO.lwstId} | - | 화면 간 전달 값 · L9 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cplw/lwstincdnt/insert.do, /cplw/lwstincdnt/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cplw/lwstincdnt/CplwLwstIncdntRegist.jsp:L51, cplw/lwstincdnt/CplwLwstIncdntRegist.jsp:L63 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cplwLwstIncdntVO.incdntSn}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstIncdntVO.incdntSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L50 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| <spring:message> | 다국어 메시지 키 8건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="cplwLwstIncdntVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| 커스텀 태그 <ct:comm> | <ct:comm id="incdntClCdId" queryKey="selectCodeList" paramVal="CPW_053"> | 공통코드 CPW_053(심급) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_053" /> + /api/codes/CPW_053 | L25 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L42 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cplwLwstIncdntVO" staticJavascript="false" xhtml="true" cd | Commons Validator 클라이언트 검증 스크립트 생성(cplwLwstIncdntVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L69 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L42 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L64 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L68 |
| 날짜 선택 | 마크업 속성/클래스(onclick·class) | zebra_datepicker / 공통 setCalendarPicker | 공통 DatePicker 컴포넌트 | L21 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L59 |

화면 스크립트 함수: `fn_save()` L63

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 등록 처리 (/cplw/lwstincdnt/insert.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cplw/lwstincdnt/update.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_14-001 | FN | 사건일자, 사건분류, 진행사항, 관련 판례, 비고, 파일첨부 항목을 입력·수정해야 한다 (필수: 사건일자, 사건분류). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_14-002 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwstincdnt/insert.do, /cplw/lwstincdnt/update.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPW_040101_14-003 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_040101_14-004 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lwstincdnt/regist.do, /cplw/lwstincdnt/modify.do, /file/fileUpload.do, /cplw/lwstincdnt/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040101_14-005 | BR | 필수 항목(사건일자, 사건분류) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_040101_14-006 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_14-007 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.15 [CPW_040101_15] 소송 관리현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_15 / 소송 관리현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwstincdnt/CplwLwstIncdntView.jsp (80 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CplwLwstIncdntController.view → /cplw/lwstincdnt/view.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 사건일자, 사건분류, 진행사항, 관련 판례, 비고, 파일첨부 | 항목 6개 | cplw/lwstincdnt/CplwLwstIncdntView.jsp:L11-L46 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cplw/lwstincdnt/CplwLwstIncdntView.jsp:L41 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwstincdnt/CplwLwstIncdntView.jsp:L50-L52 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 사건일자 | incdntDe | 표시(조회) | - | - | date | ${cplwLwstIncdntVO.incdntDe} | - | 출력 · 표 #1 L11 |
| 2 | 사건분류 | incdntClCdNm | 표시(조회) | - | - | - | ${cplwLwstIncdntVO.incdntClCdNm} | - | 출력 · 표 #1 L11 |
| 3 | 진행사항 | progrsMatter | 장문(textarea) | - | - | 최대 4000 byte | ${cplwLwstIncdntVO.progrsMatter} | - | 출력 · 표 #1 L11 |
| 4 | 관련 판례 | relatePrcdnt | 장문(textarea) | - | - | 최대 4000 byte | ${cplwLwstIncdntVO.relatePrcdnt} | - | 출력 · 표 #1 L11 |
| 5 | 비고 | incdntRm | 장문(textarea) | - | - | 최대 1000 byte | ${cplwLwstIncdntVO.incdntRm} | - | 출력 · 표 #1 L11 |
| 6 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L11 |
| 7 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstIncdntVO.lwstId} | - | 화면 간 전달 값 · L8 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cplw/lwstincdnt/regist.do / goAction | 페이지 이동(새로고침) | cplw/lwstincdnt/CplwLwstIncdntView.jsp:L50 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cplw/lwstincdnt/modify.do / goAction | 페이지 이동(새로고침) | cplw/lwstincdnt/CplwLwstIncdntView.jsp:L51 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cplw/lwstincdnt/ajaxDelete.do / fn_del | 응답(JSON) 처리 후 화면 갱신 | cplw/lwstincdnt/CplwLwstIncdntView.jsp:L52, cplw/lwstincdnt/CplwLwstIncdntView.jsp:L70 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cplwLwstIncdntVO.incdntSn}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstIncdntVO.incdntSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L49 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstIncdntVO.lwstId}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstIncdntVO.lwstId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L52 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L6 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| <spring:message> | 다국어 메시지 키 10건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L19 |
| <form:form> | <form:form commandName="cplwLwstIncdntVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L8 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L41 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L50 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L72 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L71 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L63 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L59 |

화면 스크립트 함수: `fn_del()` L70

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLwstIncdntRegist (/cplw/lwstincdnt/regist.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLwstIncdntRegist (/cplw/lwstincdnt/modify.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cplw/lwstincdnt/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_15-001 | FN | 사건일자, 사건분류, 진행사항, 관련 판례, 비고, 파일첨부 항목을 입력·수정해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_15-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwstincdnt/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040101_15-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwstincdnt/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040101_15-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cplw/lwstincdnt/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_040101_15-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_040101_15-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040101_15-007 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lwstincdnt/view.do, /file/fileList.do, /cplw/lwstincdnt/regist.do, /cplw/lwstincdnt/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_15-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_15-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

### 3.16 [CPW_040101_16] 소송 관리현황 목록

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_16 / 소송 관리현황 목록 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwststrwt/CplwLwstStrwtList.jsp (55 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp |
| 진입 경로 | CplwLwstStrwtController.list → /cplw/lwststrwt/list.do; CplwLwstStrwtController.listAll → /cplw/lwststrwt/listAll.do |
| 호출 파라미터 | - |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 목록 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 목록 영역 — 표 #1 | 그리드(5개 컬럼) | 행 클릭: fn_view('strwt','${r.lwstId}','${r.strwtSn}'); | cplw/lwststrwt/CplwLwstStrwtList.jsp:L12-L33 |
| 버튼 영역 | 추가 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwststrwt/CplwLwstStrwtList.jsp:L9 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 심급 | instCdNm | 출력(그리드) | - | - | - | ${list[].instCdNm} | - | 목록 표 #1 L12 |
| 2 | 소가 | strwtAllAmt | 출력(그리드) | - | - | - | ${list[].strwtAllAmt} | - | 목록 표 #1 L12 |
| 3 | 승소가 | strwtTrueAmt | 출력(그리드) | - | - | - | ${list[].strwtTrueAmt} | - | 목록 표 #1 L12 |
| 4 | 패소가 | strwtFalseAmt | 출력(그리드) | - | - | - | ${list[].strwtFalseAmt} | - | 목록 표 #1 L12 |
| 5 | 승소율 | strwtTrueRate | 출력(그리드) | - | - | - | ${list[].strwtTrueRate} | - | 목록 표 #1 L12 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 추가 | click | 화면 내 스크립트 처리 | 스크립트 처리 | fn_addItem() | 화면 내 처리 | cplw/lwststrwt/CplwLwstStrwtList.jsp:L9 |
| 2 | 목록 행(표 #1) | click | 행 선택 → 화면 내 처리 | 스크립트 처리 | fn_view('strwt','${r.lwstId}','${r.strwtSn}'); | 화면 내 처리 | cplw/lwststrwt/CplwLwstStrwtList.jsp:L12 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:if> | <c:if test="${!empty r.strwtAllAmt}"> | 데이터 존재 여부에 따른 표시 — !empty r.strwtAllAmt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L26 |
| JSTL <c:if> | <c:if test="${!empty r.strwtTrueAmt}"> | 데이터 존재 여부에 따른 표시 — !empty r.strwtTrueAmt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L27 |
| JSTL <c:if> | <c:if test="${!empty r.strwtFalseAmt}"> | 데이터 존재 여부에 따른 표시 — !empty r.strwtFalseAmt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L28 |
| JSTL <c:if> | <c:if test="${!empty r.strwtTrueRate}"> | 데이터 존재 여부에 따른 표시 — !empty r.strwtTrueRate | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L29 |
| JSTL <c:forEach> | <c:forEach items="${list}" var="r"> | 목록/반복 영역 렌더링 | array.map() + key (API 응답 배열) | L23 |
| <spring:message> | 다국어 메시지 키 14건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L9 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L36 |
| 동적 행 추가/삭제 | 인라인 <script> 함수 | common.js getAddRow/getRemoveRow · jQuery DOM 조작 | useFieldArray (React Hook Form) | L48 |

화면 스크립트 함수: `fn_ajaxStrwtList()` L35

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 비동기 목록 조회 (/cplw/lwststrwt/ajaxListAll.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_16-001 | FN | '표 #1' 목록에 심급, 소가, 승소가, 패소가, 승소율 컬럼을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_16-002 | FN | [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 유지 | 중 | ④-1 |
| REQ-FN-CPW_040101_16-003 | FN | 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 유지 | 상 | ④-2 |
| REQ-UI-CPW_040101_16-004 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040101_16-005 | DT | 화면에서 사용하는 서버 요청 4건(/cplw/lwststrwt/list.do, /cplw/lwststrwt/listAll.do, /cplw/lwststrwt/regist.do, /cplw/lwststrwt/ajaxListAll.do)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_16-006 | SC | 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |

### 3.17 [CPW_040101_17] 소송 관리현황 등록/수정

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_17 / 소송 관리현황 등록/수정 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwststrwt/CplwLwstStrwtRegist.jsp (125 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileUpload.do |
| 진입 경로 | CplwLwstStrwtController.regist → /cplw/lwststrwt/regist.do; CplwLwstStrwtController.modify → /cplw/lwststrwt/modify.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 등록·수정 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 심급, 소가, 승소가, 패소가, 승소율, 파일첨부 | 항목 6개 · 필수 3개 | cplw/lwststrwt/CplwLwstStrwtRegist.jsp:L12-L52 |
| 포함 영역 | /file/fileUpload.do | 첨부파일 업로드 영역 | cplw/lwststrwt/CplwLwstStrwtRegist.jsp:L47 |
| 버튼 영역 | 저장 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwststrwt/CplwLwstStrwtRegist.jsp:L56 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 심급 | instCdId | 선택(콤보) | Y | - | - | ${cplwLwstStrwtVO.instCdId} | 공통코드 CPW_053(심급) | 입력 · 표 #1 L12 |
| 2 | 소가 | strwtAllAmt | 텍스트 | Y | - | 최대 30자 | ${cplwLwstStrwtVO.strwtAllAmt} | - | 입력 · 표 #1 L12 |
| 3 | 승소가 | strwtTrueAmt | 텍스트 | Y | - | 최대 30자 | ${cplwLwstStrwtVO.strwtTrueAmt} | - | 입력 · 표 #1 L12 |
| 4 | 패소가 | strwtFalseAmt | 텍스트 | N | - | 최대 30자 | ${cplwLwstStrwtVO.strwtFalseAmt} | - | 입력 · 표 #1 L12 |
| 5 | 승소율 | strwtTrueRate | 텍스트(읽기전용) | N | - | 최대 30자 | ${cplwLwstStrwtVO.strwtTrueRate} | - | 입력 · 표 #1 L12 |
| 6 | 파일첨부 | 첨부파일 | 파일 업로드 | N | - | - | c:import 공통 파일 모듈 | - | 입력 · 표 #1 L12 |
| 7 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstStrwtVO.lwstId} | - | 화면 간 전달 값 · L9 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 저장 | click | 등록 처리, 수정 처리 | form submit(POST) | /cplw/lwststrwt/insert.do, /cplw/lwststrwt/update.do / fn_save | confirm 확인 후 저장/삭제 후 리다이렉트(PRG) | cplw/lwststrwt/CplwLwstStrwtRegist.jsp:L56, cplw/lwststrwt/CplwLwstStrwtRegist.jsp:L65 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cplwLwstStrwtVO.strwtSn}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstStrwtVO.strwtSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L8 |
| JSTL <c:if> | <c:if test="${registFlag ne 'insert'}"> | 조건부 표시 — registFlag ne 'insert' | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L26 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L55 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L8 |
| JSTL <c:set> | <c:set var="strwtAllAmt" value="${cplwLwstStrwtVO.strwtAllAmt }"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L27 |
| <spring:message> | 다국어 메시지 키 8건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="cplwLwstStrwtVO" enctype=multipart> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L6 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| 커스텀 태그 <ct:comm> | <ct:comm id="instCdId" queryKey="selectCodeList" paramVal="CPW_053"> | 공통코드 CPW_053(심급) 콤보/라디오 렌더링(서버에서 코드 조회) | <CodeSelect group="CPW_053" /> + /api/codes/CPW_053 | L21 |
| <c:import> | <c:import url="/file/fileUpload.do"> | 서버 측 부분화면 포함(첨부파일 업로드 영역) | <FileUpload /> | L47 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |
| <validator:javascript> | <validator:javascript formName="cplwLwstStrwtVO" staticJavascript="false" xhtml="true" cda | Commons Validator 클라이언트 검증 스크립트 생성(cplwLwstStrwtVO) | Zod 스키마 + 서버 @Valid | L3 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L71 |
| 첨부파일 업로드 | 마크업 속성/클래스(onclick·class) | egovMultiFile.js + 공통 FileController | <FileUpload /> (FormData 업로드 API) | L47 |
| 폼 검증 | 인라인 <script> 함수 | Commons Validator 생성 함수(validateXxx) | Zod 스키마 + RHF resolver | L66 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L70 |

화면 스크립트 함수: `fn_save()` L65, `fn_setAllStrwt()` L78, `fn_calcStrwt()` L88

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| 등록 처리 (/cplw/lwststrwt/insert.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| 수정 처리 (/cplw/lwststrwt/update.do) | 처리 | lwstId | form submit 처리 후 리다이렉트(PRG) | React: API 호출(useMutation) 후 navigate |
| FileUpload (/file/fileUpload.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileUpload /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_17-001 | FN | 심급, 소가, 승소가, 패소가, 승소율, 파일첨부 항목을 입력·수정해야 한다 (필수: 심급, 소가, 승소가). | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_17-002 | FN | [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwststrwt/insert.do, /cplw/lwststrwt/update.do). | 유지 | 상 | ④-1 |
| REQ-UI-CPW_040101_17-003 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-DT-CPW_040101_17-004 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lwststrwt/regist.do, /cplw/lwststrwt/modify.do, /file/fileUpload.do, /cplw/lwststrwt/insert.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-BR-CPW_040101_17-005 | BR | 필수 항목(심급, 소가, 승소가) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 유지 | 상 | ③, 6.2 |
| REQ-SC-CPW_040101_17-006 | SC | 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_17-007 | FN | 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 개선 | 상 | 4.4 |

### 3.18 [CPW_040101_18] 소송 관리현황 상세

**① 기본 정보**

| 항목 | 내용 |
|---|---|
| 화면 ID / 화면명 | CPW_040101_18 / 소송 관리현황 상세 |
| JSP 경로 | /WEB-INF/jsp/cplw/lwststrwt/CplwLwstStrwtView.jsp (81 lines) |
| 관련 JS/CSS | common.js · custom.js · functionClass.js · jquery-1.11.3 · bootstrap.js (IncHead 공통) |
| Include 파일 | /WEB-INF/jsp/cocm/com/Common.jsp, /file/fileList.do |
| 진입 경로 | CplwLwstStrwtController.view → /cplw/lwststrwt/view.do |
| 호출 파라미터 | lwstId |
| 화면 목적 | 관리부서 담당자가 소송 관리현황 업무의 상세 기능을 수행한다. |
| 현행 화면 캡처 | (이미지 첨부 필요) |

**② 화면 구성 (영역별)**

| 영역 | 구성 요소 | 설명 | 출처 |
|---|---|---|---|
| 입력/표시 영역 — 표 #1 | 심급, 소가, 승소가, 패소가, 승소율, 파일첨부 | 항목 6개 | cplw/lwststrwt/CplwLwstStrwtView.jsp:L12-L47 |
| 포함 영역 | /file/fileList.do | 첨부파일 목록·다운로드 | cplw/lwststrwt/CplwLwstStrwtView.jsp:L42 |
| 버튼 영역 | 신규등록, 수정, 삭제 | 권한(버튼유형)·상태 조건에 따라 노출 | cplw/lwststrwt/CplwLwstStrwtView.jsp:L51-L53 |

**③ 입력 항목 / 출력 항목**

| No | 항목명 | name/id | 타입 | 필수 | 기본값 | 길이/형식 | 데이터 출처 (EL/모델) | 코드성 여부 | 비고 |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 심급 | instCdNm | 표시(조회) | - | - | - | ${cplwLwstStrwtVO.instCdNm} | - | 출력 · 표 #1 L12 |
| 2 | 소가 | strwtAllAmt | 표시(조회) | - | - | 최대 30자 | ${cplwLwstStrwtVO.strwtAllAmt} | - | 출력 · 표 #1 L12 |
| 3 | 승소가 | strwtTrueAmt | 표시(조회) | - | - | 최대 30자 | ${cplwLwstStrwtVO.strwtTrueAmt} | - | 출력 · 표 #1 L12 |
| 4 | 패소가 | strwtFalseAmt | 표시(조회) | - | - | 최대 30자 | ${cplwLwstStrwtVO.strwtFalseAmt} | - | 출력 · 표 #1 L12 |
| 5 | 승소율 | strwtTrueRate | 표시(조회) | - | - | 최대 30자 | ${cplwLwstStrwtVO.strwtTrueRate} | - | 출력 · 표 #1 L12 |
| 6 | 파일첨부 | 첨부파일 | 파일 목록(조회) | - | - | - | c:import 공통 파일 모듈 | - | 출력 · 표 #1 L12 |
| 7 | lwstId | lwstId | hidden | - | - | - | ${cplwLwstStrwtVO.lwstId} | - | 화면 간 전달 값 · L9 |

**④ 버튼 및 이벤트**

| No | 버튼/요소 | 이벤트 | 동작 설명 | 호출 방식 | 대상 URL / 함수 | 결과 처리 | 출처 |
|---|---|---|---|---|---|---|---|
| 1 | 신규등록 | click | 등록 화면 | form submit(POST) | /cplw/lwststrwt/regist.do / goAction | 페이지 이동(새로고침) | cplw/lwststrwt/CplwLwstStrwtView.jsp:L51 |
| 2 | 수정 | click | 수정 화면 | form submit(POST) | /cplw/lwststrwt/modify.do / goAction | 페이지 이동(새로고침) | cplw/lwststrwt/CplwLwstStrwtView.jsp:L52 |
| 3 | 삭제 | click | 비동기 삭제 | Ajax POST(동기, JSON) | /cplw/lwststrwt/ajaxDelete.do / fn_del | 응답(JSON) 처리 후 화면 갱신 | cplw/lwststrwt/CplwLwstStrwtView.jsp:L53, cplw/lwststrwt/CplwLwstStrwtView.jsp:L71 |

**⑤ JSP 서버 측 로직**

| 유형 | 코드 요약 | 의미 (비즈니스 해석) | React 전환 방안 | 출처 |
|---|---|---|---|---|
| JSTL <c:if> | <c:if test="${empty cplwLwstStrwtVO.strwtSn}"> | 데이터 존재 여부에 따른 표시 — empty cplwLwstStrwtVO.strwtSn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L7 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstStrwtVO.strwtAllAmt}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstStrwtVO.strwtAllAmt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L25 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstStrwtVO.strwtTrueAmt}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstStrwtVO.strwtTrueAmt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L29 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstStrwtVO.strwtFalseAmt}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstStrwtVO.strwtFalseAmt | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L33 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstStrwtVO.strwtTrueRate}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstStrwtVO.strwtTrueRate | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L37 |
| JSTL <c:if> | <c:if test="${cplwLwstVO.calBtn}"> | 조건부 표시 — cplwLwstVO.calBtn | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L50 |
| JSTL <c:if> | <c:if test="${!empty cplwLwstStrwtVO.lwstId}"> | 데이터 존재 여부에 따른 표시 — !empty cplwLwstStrwtVO.lwstId | 조건부 렌더링(&&) · 권한/상태는 useAuth()·API 응답 필드로 판단 | L53 |
| JSTL <c:set> | <c:set var="registFlag" value="update"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L6 |
| JSTL <c:set> | <c:set var="registFlag" value="insert"> | 화면 변수 설정 | 컴포넌트 내 상수/파생 값(useMemo) | L7 |
| <spring:message> | 다국어 메시지 키 14건 (message-common.properties) | 다국어 라벨·메시지 | i18n 리소스(react-i18next)로 이관 | L20 |
| <form:form> | <form:form commandName="cplwLwstStrwtVO"> | 커맨드 객체 바인딩 폼 | React Hook Form + API 호출(DTO) | L5 |
| <form:hidden> | hidden 필드 1건 (lwstId) | 화면 간 키·상태 전달 | state / URL 파라미터 | L9 |
| <c:import> | <c:import url="/file/fileList.do"> | 서버 측 부분화면 포함(첨부파일 목록·다운로드) | <FileList /> | L42 |
| <%@ include %> | <%@include file="/WEB-INF/jsp/cocm/com/Common.jsp" %> | 정적 include (공통 taglib 선언, 공통 스크립트(keyRequired·callEmptyData 등)) | 공통 유틸(utils) · <EmptyState /> | L2 |

**⑥ 클라이언트 스크립트 (JS/jQuery)**

| 기능 | 구현 방식 | 사용 라이브러리 | React 전환 방안 | 출처 |
|---|---|---|---|---|
| 페이지 이동·폼 제출 | 인라인 <script> 함수 | common.js goAction (form submit, 로딩바, 페이징 초기화) | useNavigate() / API 호출 후 navigate | L51 |
| 서버 비동기 호출 | 인라인 <script> 함수 | common.js goAjax/goAjaxSubmit (jQuery $.ajax 동기 POST, jquery.form) | axios + TanStack Query(비동기·캐시) | L73 |
| 알림/확인 | 인라인 <script> 함수 | window.alert / confirm | Toast / <ConfirmModal /> | L72 |
| 부모창 연계(opener) | 인라인 <script> 함수 | opener.fn_xxx 콜백 / windowClose | onSelect/onClose 콜백 prop | L64 |
| 초기화 스크립트 | 인라인 <script> 함수 | jQuery $(document).ready | useEffect (마운트 시 초기화) | L60 |

화면 스크립트 함수: `fn_del()` L71

**⑦ 화면 간 연계**

| 연계 화면 | 방향 | 전달 데이터 | 방식 | 비고 |
|---|---|---|---|---|
| CplwLwstStrwtRegist (/cplw/lwststrwt/regist.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| CplwLwstStrwtRegist (/cplw/lwststrwt/modify.do) | 이동 | lwstId | 페이지 이동(form submit) | React: navigate(route, state) |
| 비동기 삭제 (/cplw/lwststrwt/ajaxDelete.do) | 호출 | JSON 파라미터 | Ajax 데이터 호출 | React: API 호출(useMutation/useQuery) |
| FileList (/file/fileList.do) | 포함 | pfileUnityId | 서버 include(c:import) | React: <FileList /> |

**⑧ DB 직접 접근 (백엔드 전환 대상)**

해당 없음 — JSP 내 JDBC·`<sql:*>`·DAO 직접 호출 미검출(5.1 탐지 기준 전수 검색). DB 접근은 Controller → Service → Mapper(MyBatis) 계층에서 수행된다.

**⑨ 도출 요구사항**

| 요구사항 ID | 구분 | 요구사항 내용 | 전환 방식 | 우선순위 | 근거 |
|---|---|---|---|---|---|
| REQ-FN-CPW_040101_18-001 | FN | 심급, 소가, 승소가, 패소가, 승소율, 파일첨부 항목을 표시해야 한다. | 유지 | 상 | ② 표 #1, ③ |
| REQ-FN-CPW_040101_18-002 | FN | [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwststrwt/regist.do). | 유지 | 상 | ④-1 |
| REQ-FN-CPW_040101_18-003 | FN | [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwststrwt/modify.do). | 유지 | 상 | ④-2 |
| REQ-FN-CPW_040101_18-004 | FN | [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cplw/lwststrwt/ajaxDelete.do). | 유지 | 상 | ④-3 |
| REQ-UI-CPW_040101_18-005 | UI | confirm()/alert()를 공통 확인 모달·Toast로 대체한다. | 개선 | 중 | ④, 6.3 |
| REQ-UI-CPW_040101_18-006 | UI | 동기 Ajax(goAjax async:false) 호출을 비동기 API 호출로 바꾸고 로딩·오류 상태를 표시한다. | 개선 | 상 | ④, ⑥ |
| REQ-DT-CPW_040101_18-007 | DT | 화면에서 사용하는 서버 요청 5건(/cplw/lwststrwt/view.do, /file/fileList.do, /cplw/lwststrwt/regist.do, /cplw/lwststrwt/modify.do 외)을 REST API로 제공한다. | 신규 | 상 | 4.1, 4.2 |
| REQ-SC-CPW_040101_18-008 | SC | 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 유지 | 상 | ④, 7.1 |
| REQ-FN-CPW_040101_18-009 | FN | 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 유지 | 상 | 4.4 |

## 4. 데이터 및 API 요구사항

### 4.1 현행 서버 요청 목록

| No | 화면 ID | 현행 URL | Method | 호출 방식 | 요청 파라미터 | 응답 형태 | 컨트롤러/서비스 | 비고 |
|---|---|---|---|---|---|---|---|---|
| 1 | CPW_040101_01 | /cplw/lwst/list.do | POST | 화면 진입(GET/POST) | srchLwstClCdId, srchInstCdId, srchProgrsCdId, srchResultCdId, srchIncdntTyCd, srchIncdntYear, srchIncdntCdId, srchIncdntNo 외 11 | ModelAndView → CplwLwstList | CplwLwstController.list (GenericController) | 목록 조회 |
| 2 | CPW_040101_01 | /cplw/lwst/search.do | POST | 화면 진입(GET/POST) | srchLwstClCdId, srchInstCdId, srchProgrsCdId, srchResultCdId, srchIncdntTyCd, srchIncdntYear, srchIncdntCdId, srchIncdntNo 외 11 | ModelAndView → CplwLwstList | CplwLwstController.list (GenericController) | 목록 조회 |
| 3 | CPW_040101_01 | /cplw/lwst/regist.do | POST | form submit(POST) | srchLwstClCdId, srchInstCdId, srchProgrsCdId, srchResultCdId, srchIncdntTyCd, srchIncdntYear, srchIncdntCdId, srchIncdntNo 외 11 | ModelAndView → CplwLwstRegist | CplwLwstController.regist (GenericController) | 등록 화면 |
| 4 | CPW_040101_01 | /cplw/lwst/exceldown.do | POST | form submit(파일 다운로드) | 검색 조건 form | 파일(xlsx) | CplwLwstController.exceldown | 엑셀 다운로드 |
| 5 | CPW_040101_01 | /goPagination.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | ComController.goPagination | 처리(goPagination) |
| 6 | CPW_040101_01 | /cplw/lwst/view.do | POST | form submit(POST) | srchLwstClCdId, srchInstCdId, srchProgrsCdId, srchResultCdId, srchIncdntTyCd, srchIncdntYear, srchIncdntCdId, srchIncdntNo 외 11 | ModelAndView → CplwLwstView | CplwLwstController.view (GenericController) | 상세 조회 |
| 7 | CPW_040101_02 | /cplw/lwst/regist.do | POST | 화면 진입(GET/POST) | lwstClCdId, instCdId, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 16 | ModelAndView → CplwLwstRegist | CplwLwstController.regist (GenericController) | 등록 화면 |
| 8 | CPW_040101_02 | /cplw/lwst/modify.do | POST | 화면 진입(GET/POST) | lwstClCdId, instCdId, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 16 | ModelAndView → CplwLwstRegist | CplwLwstController.modify (GenericController) | 수정 화면 |
| 9 | CPW_040101_02 | /cplw/lwst/list.do | POST | form submit(POST) | lwstClCdId, instCdId, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 16 | ModelAndView → CplwLwstList | CplwLwstController.list (GenericController) | 목록 조회 |
| 10 | CPW_040101_02 | /cplw/lwst/delete.do | POST | confirm 후 form submit(POST) | lwstClCdId, instCdId, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 16 | 리다이렉트(PRG) | CplwLwstController.delete (GenericController) | 삭제 처리 |
| 11 | CPW_040101_02 | /cplw/lwst/insert.do | POST | form submit(POST) | lwstClCdId, instCdId, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 16 | 리다이렉트(PRG) | CplwLwstController.insert (GenericController) | 등록 처리 |
| 12 | CPW_040101_02 | /cplw/lwst/update.do | POST | form submit(POST) | lwstClCdId, instCdId, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 16 | 리다이렉트(PRG) | CplwLwstController.update (GenericController) | 수정 처리 |
| 13 | CPW_040101_03 | /cplw/lwst/view.do | POST | 화면 진입(GET/POST) | lwstClCdNm, instCdNm, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 12 | ModelAndView → CplwLwstView | CplwLwstController.view (GenericController) | 상세 조회 |
| 14 | CPW_040101_03 | /cplw/lwst/search.do | POST | 스크립트 처리 | - | ModelAndView → CplwLwstList | CplwLwstController.list (GenericController) | 목록 조회 |
| 15 | CPW_040101_03 | /cplw/lwst/regist.do | POST | form submit(POST) | lwstClCdNm, instCdNm, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 12 | ModelAndView → CplwLwstRegist | CplwLwstController.regist (GenericController) | 등록 화면 |
| 16 | CPW_040101_03 | /cplw/lwst/modify.do | POST | form submit(POST) | lwstClCdNm, instCdNm, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 12 | ModelAndView → CplwLwstRegist | CplwLwstController.modify (GenericController) | 수정 화면 |
| 17 | CPW_040101_03 | /cplw/lwst/delete.do | POST | confirm 후 form submit(POST) | lwstClCdNm, instCdNm, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 12 | 리다이렉트(PRG) | CplwLwstController.delete (GenericController) | 삭제 처리 |
| 18 | CPW_040101_03 | /cplw/lwstdscs/listAll.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CplwLwstDscsController.listAll | 목록 조회 |
| 19 | CPW_040101_03 | /cplw/lwstcost/listAll.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CplwLwstCostController.listAll | 목록 조회 |
| 20 | CPW_040101_03 | /cplw/lwststrwt/listAll.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CplwLwstStrwtController.listAll | 목록 조회 |
| 21 | CPW_040101_03 | /cplw/lwstincdnt/listAll.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CplwLwstIncdntController.listAll | 목록 조회 |
| 22 | CPW_040101_03 | /cplw/lwstatchfile/listAll.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | CplwLwstAtchFileController.listAll | 목록 조회 |
| 23 | CPW_040101_03 | /view.do | POST | 스크립트 처리(URL 참조) | lwstClCdNm, instCdNm, acusrNm, acusrAgent, prsnerNm, prsnerAgent, acusrStrwt, prsnerStrwt 외 12 | 확인 필요 | 확인 필요(매핑 미검출) | 상세 조회 |
| 24 | CPW_040101_04 | /cplw/lwstatchfile/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLwstAtchFileList | CplwLwstAtchFileController.list (GenericController) | 목록 조회 |
| 25 | CPW_040101_04 | /cplw/lwstatchfile/listAll.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLwstAtchFileList | CplwLwstAtchFileController.listAll | 목록 조회 |
| 26 | CPW_040101_04 | /cplw/lwstatchfile/regist.do | POST | form submit(POST) | - | ModelAndView → CplwLwstAtchFileRegist | CplwLwstAtchFileController.regist | 등록 화면 |
| 27 | CPW_040101_04 | /cplw/lwstatchfile/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLwstAtchFileController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 28 | CPW_040101_05 | /cplw/lwstatchfile/regist.do | POST | 화면 진입(GET/POST) | instCdId, atchFileRm, unityId | ModelAndView → CplwLwstAtchFileRegist | CplwLwstAtchFileController.regist | 등록 화면 |
| 29 | CPW_040101_05 | /cplw/lwstatchfile/modify.do | POST | 화면 진입(GET/POST) | instCdId, atchFileRm, unityId | ModelAndView → CplwLwstAtchFileRegist | CplwLwstAtchFileController.modify | 수정 화면 |
| 30 | CPW_040101_05 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 31 | CPW_040101_05 | /cplw/lwstatchfile/insert.do | POST | form submit(POST) | instCdId, atchFileRm, unityId | 리다이렉트(PRG) | CplwLwstAtchFileController.insert (GenericController) | 등록 처리 |
| 32 | CPW_040101_05 | /cplw/lwstatchfile/update.do | POST | form submit(POST) | instCdId, atchFileRm, unityId | 리다이렉트(PRG) | CplwLwstAtchFileController.update (GenericController) | 수정 처리 |
| 33 | CPW_040101_06 | /cplw/lwstatchfile/view.do | POST | 화면 진입(GET/POST) | instCdNm, atchFileRm, unityId | ModelAndView → CplwLwstAtchFileView | CplwLwstAtchFileController.view | 상세 조회 |
| 34 | CPW_040101_06 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 35 | CPW_040101_06 | /cplw/lwstatchfile/regist.do | POST | form submit(POST) | instCdNm, atchFileRm, unityId | ModelAndView → CplwLwstAtchFileRegist | CplwLwstAtchFileController.regist | 등록 화면 |
| 36 | CPW_040101_06 | /cplw/lwstatchfile/modify.do | POST | form submit(POST) | instCdNm, atchFileRm, unityId | ModelAndView → CplwLwstAtchFileRegist | CplwLwstAtchFileController.modify | 수정 화면 |
| 37 | CPW_040101_06 | /cplw/lwstatchfile/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLwstAtchFileController.ajaxDelete (GenericController) | 비동기 삭제 |
| 38 | CPW_040101_07 | /cplw/lwstcost/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLwstCostList | CplwLwstCostController.list (GenericController) | 목록 조회 |
| 39 | CPW_040101_07 | /cplw/lwstcost/listAll.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLwstCostList | CplwLwstCostController.listAll | 목록 조회 |
| 40 | CPW_040101_07 | /cplw/lwstcost/regist.do | POST | form submit(POST) | - | ModelAndView → CplwLwstCostRegist | CplwLwstCostController.regist | 등록 화면 |
| 41 | CPW_040101_07 | /cplw/lwstcost/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLwstCostController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 42 | CPW_040101_08 | /cplw/lwstcost/regist.do | POST | 화면 진입(GET/POST) | firInstDepst, firInstRwmny, seInstDepst, seInstRwmny, thrInstDepst, thrInstRwmny, unityId | ModelAndView → CplwLwstCostRegist | CplwLwstCostController.regist | 등록 화면 |
| 43 | CPW_040101_08 | /cplw/lwstcost/modify.do | POST | 화면 진입(GET/POST) | firInstDepst, firInstRwmny, seInstDepst, seInstRwmny, thrInstDepst, thrInstRwmny, unityId | ModelAndView → CplwLwstCostRegist | CplwLwstCostController.modify | 수정 화면 |
| 44 | CPW_040101_08 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 45 | CPW_040101_08 | /cplw/lwstcost/insert.do | POST | form submit(POST) | firInstDepst, firInstRwmny, seInstDepst, seInstRwmny, thrInstDepst, thrInstRwmny, unityId | 리다이렉트(PRG) | CplwLwstCostController.insert (GenericController) | 등록 처리 |
| 46 | CPW_040101_08 | /cplw/lwstcost/update.do | POST | form submit(POST) | firInstDepst, firInstRwmny, seInstDepst, seInstRwmny, thrInstDepst, thrInstRwmny, unityId | 리다이렉트(PRG) | CplwLwstCostController.update (GenericController) | 수정 처리 |
| 47 | CPW_040101_09 | /cplw/lwstcost/view.do | POST | 화면 진입(GET/POST) | firInstDepst, firInstRwmny, seInstDepst, seInstRwmny, thrInstDepst, thrInstRwmny, unityId | ModelAndView → CplwLwstCostView | CplwLwstCostController.view | 상세 조회 |
| 48 | CPW_040101_09 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 49 | CPW_040101_09 | /cplw/lwstcost/regist.do | POST | form submit(POST) | firInstDepst, firInstRwmny, seInstDepst, seInstRwmny, thrInstDepst, thrInstRwmny, unityId | ModelAndView → CplwLwstCostRegist | CplwLwstCostController.regist | 등록 화면 |
| 50 | CPW_040101_09 | /cplw/lwstcost/modify.do | POST | form submit(POST) | firInstDepst, firInstRwmny, seInstDepst, seInstRwmny, thrInstDepst, thrInstRwmny, unityId | ModelAndView → CplwLwstCostRegist | CplwLwstCostController.modify | 수정 화면 |
| 51 | CPW_040101_09 | /cplw/lwstcost/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLwstCostController.ajaxDelete (GenericController) | 비동기 삭제 |
| 52 | CPW_040101_10 | /cplw/lwstdscs/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLwstDscsList | CplwLwstDscsController.list (GenericController) | 목록 조회 |
| 53 | CPW_040101_10 | /cplw/lwstdscs/listAll.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLwstDscsList | CplwLwstDscsController.listAll | 목록 조회 |
| 54 | CPW_040101_10 | /cplw/lwstdscs/regist.do | POST | form submit(POST) | - | ModelAndView → CplwLwstDscsRegist | CplwLwstDscsController.regist | 등록 화면 |
| 55 | CPW_040101_10 | /cplw/lwstdscs/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLwstDscsController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 56 | CPW_040101_11 | /cplw/lwstdscs/regist.do | POST | 화면 진입(GET/POST) | dscsDe, nextDscsDe, istryAssr, partnAssr, jdgmtPos, dscsRm, unityId | ModelAndView → CplwLwstDscsRegist | CplwLwstDscsController.regist | 등록 화면 |
| 57 | CPW_040101_11 | /cplw/lwstdscs/modify.do | POST | 화면 진입(GET/POST) | dscsDe, nextDscsDe, istryAssr, partnAssr, jdgmtPos, dscsRm, unityId | ModelAndView → CplwLwstDscsRegist | CplwLwstDscsController.modify | 수정 화면 |
| 58 | CPW_040101_11 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 59 | CPW_040101_11 | /cplw/lwstdscs/insert.do | POST | form submit(POST) | dscsDe, nextDscsDe, istryAssr, partnAssr, jdgmtPos, dscsRm, unityId | 리다이렉트(PRG) | CplwLwstDscsController.insert (GenericController) | 등록 처리 |
| 60 | CPW_040101_11 | /cplw/lwstdscs/update.do | POST | form submit(POST) | dscsDe, nextDscsDe, istryAssr, partnAssr, jdgmtPos, dscsRm, unityId | 리다이렉트(PRG) | CplwLwstDscsController.update (GenericController) | 수정 처리 |
| 61 | CPW_040101_12 | /cplw/lwstdscs/view.do | POST | 화면 진입(GET/POST) | dscsDe, nextDscsDe, istryAssr, partnAssr, jdgmtPos, dscsRm, unityId | ModelAndView → CplwLwstDscsView | CplwLwstDscsController.view | 상세 조회 |
| 62 | CPW_040101_12 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 63 | CPW_040101_12 | /cplw/lwstdscs/regist.do | POST | form submit(POST) | dscsDe, nextDscsDe, istryAssr, partnAssr, jdgmtPos, dscsRm, unityId | ModelAndView → CplwLwstDscsRegist | CplwLwstDscsController.regist | 등록 화면 |
| 64 | CPW_040101_12 | /cplw/lwstdscs/modify.do | POST | form submit(POST) | dscsDe, nextDscsDe, istryAssr, partnAssr, jdgmtPos, dscsRm, unityId | ModelAndView → CplwLwstDscsRegist | CplwLwstDscsController.modify | 수정 화면 |
| 65 | CPW_040101_12 | /cplw/lwstdscs/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLwstDscsController.ajaxDelete (GenericController) | 비동기 삭제 |
| 66 | CPW_040101_13 | /cplw/lwstincdnt/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLwstIncdntList | CplwLwstIncdntController.list (GenericController) | 목록 조회 |
| 67 | CPW_040101_13 | /cplw/lwstincdnt/listAll.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLwstIncdntList | CplwLwstIncdntController.listAll | 목록 조회 |
| 68 | CPW_040101_13 | /cplw/lwstincdnt/regist.do | POST | form submit(POST) | - | ModelAndView → CplwLwstIncdntRegist | CplwLwstIncdntController.regist | 등록 화면 |
| 69 | CPW_040101_13 | /cplw/lwstincdnt/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLwstIncdntController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 70 | CPW_040101_14 | /cplw/lwstincdnt/regist.do | POST | 화면 진입(GET/POST) | incdntDe, incdntClCdId, progrsMatter, relatePrcdnt, incdntRm, unityId | ModelAndView → CplwLwstIncdntRegist | CplwLwstIncdntController.regist | 등록 화면 |
| 71 | CPW_040101_14 | /cplw/lwstincdnt/modify.do | POST | 화면 진입(GET/POST) | incdntDe, incdntClCdId, progrsMatter, relatePrcdnt, incdntRm, unityId | ModelAndView → CplwLwstIncdntRegist | CplwLwstIncdntController.modify | 수정 화면 |
| 72 | CPW_040101_14 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 73 | CPW_040101_14 | /cplw/lwstincdnt/insert.do | POST | form submit(POST) | incdntDe, incdntClCdId, progrsMatter, relatePrcdnt, incdntRm, unityId | 리다이렉트(PRG) | CplwLwstIncdntController.insert (GenericController) | 등록 처리 |
| 74 | CPW_040101_14 | /cplw/lwstincdnt/update.do | POST | form submit(POST) | incdntDe, incdntClCdId, progrsMatter, relatePrcdnt, incdntRm, unityId | 리다이렉트(PRG) | CplwLwstIncdntController.update (GenericController) | 수정 처리 |
| 75 | CPW_040101_15 | /cplw/lwstincdnt/view.do | POST | 화면 진입(GET/POST) | incdntDe, incdntClCdNm, progrsMatter, relatePrcdnt, incdntRm, unityId | ModelAndView → CplwLwstIncdntView | CplwLwstIncdntController.view | 상세 조회 |
| 76 | CPW_040101_15 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 77 | CPW_040101_15 | /cplw/lwstincdnt/regist.do | POST | form submit(POST) | incdntDe, incdntClCdNm, progrsMatter, relatePrcdnt, incdntRm, unityId | ModelAndView → CplwLwstIncdntRegist | CplwLwstIncdntController.regist | 등록 화면 |
| 78 | CPW_040101_15 | /cplw/lwstincdnt/modify.do | POST | form submit(POST) | incdntDe, incdntClCdNm, progrsMatter, relatePrcdnt, incdntRm, unityId | ModelAndView → CplwLwstIncdntRegist | CplwLwstIncdntController.modify | 수정 화면 |
| 79 | CPW_040101_15 | /cplw/lwstincdnt/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLwstIncdntController.ajaxDelete (GenericController) | 비동기 삭제 |
| 80 | CPW_040101_16 | /cplw/lwststrwt/list.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLwstStrwtList | CplwLwstStrwtController.list (GenericController) | 목록 조회 |
| 81 | CPW_040101_16 | /cplw/lwststrwt/listAll.do | POST | 화면 진입(GET/POST) | - | ModelAndView → CplwLwstStrwtList | CplwLwstStrwtController.listAll | 목록 조회 |
| 82 | CPW_040101_16 | /cplw/lwststrwt/regist.do | POST | form submit(POST) | - | ModelAndView → CplwLwstStrwtRegist | CplwLwstStrwtController.regist | 등록 화면 |
| 83 | CPW_040101_16 | /cplw/lwststrwt/ajaxListAll.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLwstStrwtController.ajaxListAll (GenericController) | 비동기 목록 조회 |
| 84 | CPW_040101_17 | /cplw/lwststrwt/regist.do | POST | 화면 진입(GET/POST) | instCdId, strwtAllAmt, strwtTrueAmt, strwtFalseAmt, strwtTrueRate, unityId | ModelAndView → CplwLwstStrwtRegist | CplwLwstStrwtController.regist | 등록 화면 |
| 85 | CPW_040101_17 | /cplw/lwststrwt/modify.do | POST | 화면 진입(GET/POST) | instCdId, strwtAllAmt, strwtTrueAmt, strwtFalseAmt, strwtTrueRate, unityId | ModelAndView → CplwLwstStrwtRegist | CplwLwstStrwtController.modify | 수정 화면 |
| 86 | CPW_040101_17 | /file/fileUpload.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileUpload | 파일 업로드 |
| 87 | CPW_040101_17 | /cplw/lwststrwt/insert.do | POST | form submit(POST) | instCdId, strwtAllAmt, strwtTrueAmt, strwtFalseAmt, strwtTrueRate, unityId | 리다이렉트(PRG) | CplwLwstStrwtController.insert (GenericController) | 등록 처리 |
| 88 | CPW_040101_17 | /cplw/lwststrwt/update.do | POST | form submit(POST) | instCdId, strwtAllAmt, strwtTrueAmt, strwtFalseAmt, strwtTrueRate, unityId | 리다이렉트(PRG) | CplwLwstStrwtController.update (GenericController) | 수정 처리 |
| 89 | CPW_040101_18 | /cplw/lwststrwt/view.do | POST | 화면 진입(GET/POST) | instCdNm, strwtAllAmt, strwtTrueAmt, strwtFalseAmt, strwtTrueRate, unityId | ModelAndView → CplwLwstStrwtView | CplwLwstStrwtController.view | 상세 조회 |
| 90 | CPW_040101_18 | /file/fileList.do | GET | 서버 include(c:import) | c:param | JSP 조각(HTML) | FileController.fileList | 파일 목록 |
| 91 | CPW_040101_18 | /cplw/lwststrwt/regist.do | POST | form submit(POST) | instCdNm, strwtAllAmt, strwtTrueAmt, strwtFalseAmt, strwtTrueRate, unityId | ModelAndView → CplwLwstStrwtRegist | CplwLwstStrwtController.regist | 등록 화면 |
| 92 | CPW_040101_18 | /cplw/lwststrwt/modify.do | POST | form submit(POST) | instCdNm, strwtAllAmt, strwtTrueAmt, strwtFalseAmt, strwtTrueRate, unityId | ModelAndView → CplwLwstStrwtRegist | CplwLwstStrwtController.modify | 수정 화면 |
| 93 | CPW_040101_18 | /cplw/lwststrwt/ajaxDelete.do | POST | Ajax POST(동기, JSON) | JSON 파라미터 | JSON {resultCd, message, ...} | CplwLwstStrwtController.ajaxDelete (GenericController) | 비동기 삭제 |

### 4.2 Model Attribute → REST API 매핑

| 화면 ID | 현행 (JSP 모델 / URL) | 신규 API | Method | Request | Response (주요 필드) | 페이징 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|
| CPW_040101_01 | list | /api/cplw/lwst | GET | ?srchLwstClCdId&srchInstCdId&srchProgrsCdId&srchResultCdId&srchIncdntTyCd&srchIncdntYear&srchIncdntCdId&srchIncdntNo&srchCourtCdId&srchDocmntBgnde&srchDocmntEndde&srchRceptBgnde&srchRceptEndde&srchAcusrNm&srchAcusrAgent&srchPrsnerNm&srchPrsnerAgent&srchFirUserNm&srchRequestDeptNm&pageNo&pageSize&sort | { items: [lwstClCdNm, instCdNm, progrsCdNm, resultCdNm, incdntTyCdNm, incdntYear], total } | offset(pageNo) | 백엔드팀(미정) | 미개발 |
| CPW_040101_01 | /cplw/lwst/regist.do | /api/cplw/lwst/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_01 | /cplw/lwst/exceldown.do | /api/cplw/lwst/excel | GET | 검색 조건 쿼리 | Blob(xlsx) | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_01 | /cplw/lwst/view.do | /api/cplw/lwst/{lwstId} | GET | path: lwstId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_02 | cplwLwstVO | /api/cplw/lwst/new | GET | - | { cplwLwstVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_02 | /cplw/lwst/list.do | /api/cplw/lwst | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_02 | /cplw/lwst/delete.do | /api/cplw/lwst/{lwstId} | DELETE | path: lwstId | { resultCd, message } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_03 | cplwLwstVO | /api/cplw/lwst/{lwstId} | GET | path: lwstId | { cplwLwstVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_03 | /cplw/lwst/search.do | /api/cplw/lwst | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_03 | /cplw/lwst/regist.do | /api/cplw/lwst/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_03 | /view.do | /api/{lwstId} | GET | path: lwstId | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_04 | list | /api/cplw/lwstatchfile | GET | - | { items: [instCdNm, fileNm, atchFileRm], total } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_04 | /cplw/lwstatchfile/regist.do | /api/cplw/lwstatchfile/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_05 | cplwLwstAtchFileVO | /api/cplw/lwstatchfile/new | GET | - | { cplwLwstAtchFileVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_05 | /cplw/lwstatchfile/insert.do | /api/cplw/lwstatchfile | POST | body: CplwLwstAtchFileVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_05 | /cplw/lwstatchfile/update.do | /api/cplw/lwstatchfile/{lwstId} | PUT | body: CplwLwstAtchFileVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_06 | cplwLwstAtchFileVO | /api/cplw/lwstatchfile/{lwstId} | GET | path: lwstId | { cplwLwstAtchFileVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_06 | /cplw/lwstatchfile/regist.do | /api/cplw/lwstatchfile/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_07 | list | /api/cplw/lwstcost | GET | - | { items: [firInstDepst, firInstRwmny, seInstDepst, seInstRwmny, thrInstDepst, thrInstRwmny], total } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_07 | /cplw/lwstcost/regist.do | /api/cplw/lwstcost/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_08 | cplwLwstCostVO | /api/cplw/lwstcost/new | GET | - | { cplwLwstCostVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_08 | /cplw/lwstcost/insert.do | /api/cplw/lwstcost | POST | body: CplwLwstCostVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_08 | /cplw/lwstcost/update.do | /api/cplw/lwstcost/{lwstId} | PUT | body: CplwLwstCostVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_09 | cplwLwstCostVO | /api/cplw/lwstcost/{lwstId} | GET | path: lwstId | { cplwLwstCostVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_09 | /cplw/lwstcost/regist.do | /api/cplw/lwstcost/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_10 | dlist | /api/cplw/lwstdscs | GET | - | { items: [dscsDe, nextDscsDe, istryAssr, partnAssr, jdgmtPos, dscsRm], total } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_10 | /cplw/lwstdscs/regist.do | /api/cplw/lwstdscs/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_11 | cplwLwstDscsVO | /api/cplw/lwstdscs/new | GET | - | { cplwLwstDscsVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_11 | /cplw/lwstdscs/insert.do | /api/cplw/lwstdscs | POST | body: CplwLwstDscsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_11 | /cplw/lwstdscs/update.do | /api/cplw/lwstdscs/{lwstId} | PUT | body: CplwLwstDscsVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_12 | cplwLwstDscsVO | /api/cplw/lwstdscs/{lwstId} | GET | path: lwstId | { cplwLwstDscsVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_12 | /cplw/lwstdscs/regist.do | /api/cplw/lwstdscs/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_13 | list | /api/cplw/lwstincdnt | GET | - | { items: [incdntDe, incdntClCdNm, progrsMatter, relatePrcdnt, incdntRm], total } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_13 | /cplw/lwstincdnt/regist.do | /api/cplw/lwstincdnt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_14 | cplwLwstIncdntVO | /api/cplw/lwstincdnt/new | GET | - | { cplwLwstIncdntVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_14 | /cplw/lwstincdnt/insert.do | /api/cplw/lwstincdnt | POST | body: CplwLwstIncdntVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_14 | /cplw/lwstincdnt/update.do | /api/cplw/lwstincdnt/{lwstId} | PUT | body: CplwLwstIncdntVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_15 | cplwLwstIncdntVO | /api/cplw/lwstincdnt/{lwstId} | GET | path: lwstId | { cplwLwstIncdntVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_15 | /cplw/lwstincdnt/regist.do | /api/cplw/lwstincdnt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_16 | list | /api/cplw/lwststrwt | GET | - | { items: [instCdNm, strwtAllAmt, strwtTrueAmt, strwtFalseAmt, strwtTrueRate], total } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_16 | /cplw/lwststrwt/regist.do | /api/cplw/lwststrwt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_17 | cplwLwstStrwtVO | /api/cplw/lwststrwt/new | GET | - | { cplwLwstStrwtVO } 초기값·참조 데이터 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_17 | /cplw/lwststrwt/insert.do | /api/cplw/lwststrwt | POST | body: CplwLwstStrwtVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_17 | /cplw/lwststrwt/update.do | /api/cplw/lwststrwt/{lwstId} | PUT | body: CplwLwstStrwtVOReq (form 필드) | { resultCd, message, id } | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_18 | cplwLwstStrwtVO | /api/cplw/lwststrwt/{lwstId} | GET | path: lwstId | { cplwLwstStrwtVO } 상세 필드 | - | 백엔드팀(미정) | 미개발 |
| CPW_040101_18 | /cplw/lwststrwt/regist.do | /api/cplw/lwststrwt/new | GET | - | JSON | - | 백엔드팀(미정) | 미개발 |

### 4.3 공통 코드·참조 데이터

| 코드 그룹 | 설명 | 현행 로딩 방식 | 신규 제공 방식 | 캐싱 |
|---|---|---|---|---|
| CPW_052 | 소송분류 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_052 | React Query, 세션 동안 유지 |
| CPW_053 | 심급 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_053 | React Query, 세션 동안 유지 |
| CPW_054 | 진행상태 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_054 | React Query, 세션 동안 유지 |
| CPW_055 | 종결결과 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_055 | React Query, 세션 동안 유지 |
| CPW_051 | 사건유형 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_051 | React Query, 세션 동안 유지 |
| CPW_057 | 사건번호 구분 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_057 | React Query, 세션 동안 유지 |
| CPW_056 | 관할법원 | ct:comm 커스텀 태그(서버 렌더링, queryKey=selectCodeList) | /api/codes/CPW_056 | React Query, 세션 동안 유지 |

### 4.4 파일 업로드·다운로드

| 화면 ID | 기능 | 현행 방식 | 파일 형식/용량 제한 | 신규 방식 |
|---|---|---|---|---|
| CPW_040101_01 | 엑셀 다운로드 | form submit → GenericController.exceldown*(POI/JXLS) | xlsx, 행 제한 확인 필요 | Blob 다운로드 API |
| CPW_040101_05 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_040101_06 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_040101_08 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_040101_09 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_040101_11 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_040101_12 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_040101_14 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_040101_15 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |
| CPW_040101_17 | 첨부파일 업로드 | c:import /file/fileUpload.do → multipart form submit (egovMultiFile.js) | 확장자·용량 제한 확인 필요(fileMaxSizeException) | FormData 업로드 API |
| CPW_040101_18 | 첨부파일 목록·다운로드 | c:import /file/fileList.do → FileController 다운로드 | - | 파일 목록 API + Blob 다운로드 |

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

해당 없음 — 대상 JSP 18본 전체에서 탐지 패턴 0건. 스크립틀릿은 `<%= DateUtil.getNow() %>`(정적 리소스 캐시 버전) 등 DB와 무관한 코드만 존재한다.

### 5.3 테이블별 CRUD 매트릭스

JSP는 DB에 직접 접근하지 않으므로, 각 화면을 처리하는 Controller의 Service → Mapper XML SQL을 기준으로 집계했다(Controller 단위 집계이므로 화면별 세부 CRUD는 설계 시 확인).

화면 수가 많아 화면별 열 대신 전체 CRUD와 사용 화면 번호(화면 ID 끝 2자리)로 표기한다.

| 테이블 | 설명 | CRUD(전체) | 사용 화면 |
|---|---|---|---|
| TB_COSY_CODE | 공통 코드 | R | 01, 02, 03, 04, 05, 06 |
| TB_CPLW_LWST | 소송관리 | C, R, U, D | 01, 02, 03, 16, 17, 18 |
| TB_CPLW_LWST_ATCH_FILE | 소송 판결문 첨부파일 | C, R, U, D | 01, 02, 03, 04, 05, 06 |
| TB_CPLW_LWST_COST | 소송 비용 | C, U, D | 01, 02, 03, 07, 08, 09 |
| TB_CPLW_LWST_DSCS | 소송 변론기일 | C, U, D | 01, 02, 03, 10, 11, 12 |
| TB_CPLW_LWST_INCDNT | 소송 사건 일반내역 | C, U, D | 01, 02, 03, 13, 14, 15 |
| TB_CPLW_LWST_STRWT | 당사분담금액 | C, U, D | 01, 02, 03, 16, 17, 18 |

### 5.4 SQL 상세 분석

해당 없음 (BE 대상 없음). 현행 SQL은 아래 Mapper XML에 정의되어 있으며 API 전환 시 그대로 재사용한다.

| 화면 ID | Controller | ServiceImpl | Mapper | Mapper XML (src/main/resources/sqlmap/mappers/oracle/) |
|---|---|---|---|---|
| CPW_040101_01 | CplwLwstController | CplwLwstServiceImpl | CplwLwstMapper | cplw/lwst/CplwLwstMapper.xml |
| CPW_040101_01 | CplwLwstController | CplwLwstServiceImpl | CplwLwstAtchFileMapper | cplw/lwstatchfile/CplwLwstAtchFileMapper.xml |
| CPW_040101_01 | CplwLwstController | CplwLwstServiceImpl | CplwLwstCostMapper | cplw/lwstcost/CplwLwstCostMapper.xml |
| CPW_040101_01 | CplwLwstController | CplwLwstServiceImpl | CplwLwstDscsMapper | cplw/lwstdscs/CplwLwstDscsMapper.xml |
| CPW_040101_01 | CplwLwstController | CplwLwstServiceImpl | CplwLwstIncdntMapper | cplw/lwstincdnt/CplwLwstIncdntMapper.xml |
| CPW_040101_01 | CplwLwstController | CplwLwstServiceImpl | CplwLwstStrwtMapper | cplw/lwststrwt/CplwLwstStrwtMapper.xml |
| CPW_040101_02 | CplwLwstController | CplwLwstServiceImpl | CplwLwstMapper | cplw/lwst/CplwLwstMapper.xml |
| CPW_040101_02 | CplwLwstController | CplwLwstServiceImpl | CplwLwstAtchFileMapper | cplw/lwstatchfile/CplwLwstAtchFileMapper.xml |
| CPW_040101_02 | CplwLwstController | CplwLwstServiceImpl | CplwLwstCostMapper | cplw/lwstcost/CplwLwstCostMapper.xml |
| CPW_040101_02 | CplwLwstController | CplwLwstServiceImpl | CplwLwstDscsMapper | cplw/lwstdscs/CplwLwstDscsMapper.xml |
| CPW_040101_02 | CplwLwstController | CplwLwstServiceImpl | CplwLwstIncdntMapper | cplw/lwstincdnt/CplwLwstIncdntMapper.xml |
| CPW_040101_02 | CplwLwstController | CplwLwstServiceImpl | CplwLwstStrwtMapper | cplw/lwststrwt/CplwLwstStrwtMapper.xml |
| CPW_040101_03 | CplwLwstController | CplwLwstServiceImpl | CplwLwstMapper | cplw/lwst/CplwLwstMapper.xml |
| CPW_040101_03 | CplwLwstController | CplwLwstServiceImpl | CplwLwstAtchFileMapper | cplw/lwstatchfile/CplwLwstAtchFileMapper.xml |
| CPW_040101_03 | CplwLwstController | CplwLwstServiceImpl | CplwLwstCostMapper | cplw/lwstcost/CplwLwstCostMapper.xml |
| CPW_040101_03 | CplwLwstController | CplwLwstServiceImpl | CplwLwstDscsMapper | cplw/lwstdscs/CplwLwstDscsMapper.xml |
| CPW_040101_03 | CplwLwstController | CplwLwstServiceImpl | CplwLwstIncdntMapper | cplw/lwstincdnt/CplwLwstIncdntMapper.xml |
| CPW_040101_03 | CplwLwstController | CplwLwstServiceImpl | CplwLwstStrwtMapper | cplw/lwststrwt/CplwLwstStrwtMapper.xml |
| CPW_040101_04 | CplwLwstAtchFileController | CplwLwstAtchFileServiceImpl | CplwLwstAtchFileMapper | cplw/lwstatchfile/CplwLwstAtchFileMapper.xml |
| CPW_040101_05 | CplwLwstAtchFileController | CplwLwstAtchFileServiceImpl | CplwLwstAtchFileMapper | cplw/lwstatchfile/CplwLwstAtchFileMapper.xml |
| CPW_040101_06 | CplwLwstAtchFileController | CplwLwstAtchFileServiceImpl | CplwLwstAtchFileMapper | cplw/lwstatchfile/CplwLwstAtchFileMapper.xml |
| CPW_040101_07 | CplwLwstCostController | CplwLwstCostServiceImpl | CplwLwstCostMapper | cplw/lwstcost/CplwLwstCostMapper.xml |
| CPW_040101_08 | CplwLwstCostController | CplwLwstCostServiceImpl | CplwLwstCostMapper | cplw/lwstcost/CplwLwstCostMapper.xml |
| CPW_040101_09 | CplwLwstCostController | CplwLwstCostServiceImpl | CplwLwstCostMapper | cplw/lwstcost/CplwLwstCostMapper.xml |
| CPW_040101_10 | CplwLwstDscsController | CplwLwstDscsServiceImpl | CplwLwstDscsMapper | cplw/lwstdscs/CplwLwstDscsMapper.xml |
| CPW_040101_11 | CplwLwstDscsController | CplwLwstDscsServiceImpl | CplwLwstDscsMapper | cplw/lwstdscs/CplwLwstDscsMapper.xml |
| CPW_040101_12 | CplwLwstDscsController | CplwLwstDscsServiceImpl | CplwLwstDscsMapper | cplw/lwstdscs/CplwLwstDscsMapper.xml |
| CPW_040101_13 | CplwLwstIncdntController | CplwLwstIncdntServiceImpl | CplwLwstIncdntMapper | cplw/lwstincdnt/CplwLwstIncdntMapper.xml |
| CPW_040101_14 | CplwLwstIncdntController | CplwLwstIncdntServiceImpl | CplwLwstIncdntMapper | cplw/lwstincdnt/CplwLwstIncdntMapper.xml |
| CPW_040101_15 | CplwLwstIncdntController | CplwLwstIncdntServiceImpl | CplwLwstIncdntMapper | cplw/lwstincdnt/CplwLwstIncdntMapper.xml |
| CPW_040101_16 | CplwLwstStrwtController | CplwLwstStrwtServiceImpl | CplwLwstStrwtMapper | cplw/lwststrwt/CplwLwstStrwtMapper.xml |
| CPW_040101_17 | CplwLwstStrwtController | CplwLwstStrwtServiceImpl | CplwLwstStrwtMapper | cplw/lwststrwt/CplwLwstStrwtMapper.xml |
| CPW_040101_18 | CplwLwstStrwtController | CplwLwstStrwtServiceImpl | CplwLwstStrwtMapper | cplw/lwststrwt/CplwLwstStrwtMapper.xml |

### 5.5 백엔드 API 전환 설계

| BE ID | 신규 API | Method | 백엔드 구성 (Controller → Service → Mapper) | Request DTO | Response DTO | 트랜잭션 | 권한 | 담당 | 상태 |
|---|---|---|---|---|---|---|---|---|---|
| - | /api/cplw/lwst | GET | CplwLwstController.list → CplwLwstServiceImpl → CplwLwstMapper | ?srchLwstClCdId&srchInstCdId&srchProgrsCdId&srchResultCdId&srchIncdntTyCd&srchIncdntYear&srchIncdntCdId&srchIncdntNo&srchCourtCdId&srchDocmntBgnde&srchDocmntEndde&srchRceptBgnde&srchRceptEndde&srchAcusrNm&srchAcusrAgent&srchPrsnerNm&srchPrsnerAgent&srchFirUserNm&srchRequestDeptNm&pageNo&pageSize&sort | { items: [lwstClCdNm, instCdNm, progrsCdNm, resultCdNm, incdntTyCdNm, incdntYear], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwst/new | GET | CplwLwstController.regist → CplwLwstServiceImpl → CplwLwstMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwst/excel | GET | CplwLwstController.exceldown → CplwLwstServiceImpl → CplwLwstMapper | 검색 조건 쿼리 | Blob(xlsx) | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwst/{lwstId} | GET | CplwLwstController.view → CplwLwstServiceImpl → CplwLwstMapper | path: lwstId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwst/{lwstId} | DELETE | CplwLwstController.delete → CplwLwstServiceImpl → CplwLwstMapper | path: lwstId | { resultCd, message } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/{lwstId} | GET | 확인 필요 | path: lwstId | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstatchfile | GET | CplwLwstAtchFileController.list → CplwLwstAtchFileServiceImpl → CplwLwstAtchFileMapper | - | { items: [instCdNm, fileNm, atchFileRm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstatchfile/new | GET | CplwLwstAtchFileController.regist → CplwLwstAtchFileServiceImpl → CplwLwstAtchFileMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstatchfile | POST | CplwLwstAtchFileController.insert → CplwLwstAtchFileServiceImpl → CplwLwstAtchFileMapper | body: CplwLwstAtchFileVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstatchfile/{lwstId} | PUT | CplwLwstAtchFileController.update → CplwLwstAtchFileServiceImpl → CplwLwstAtchFileMapper | body: CplwLwstAtchFileVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstatchfile/{lwstId} | GET | CplwLwstAtchFileController.view → CplwLwstAtchFileServiceImpl → CplwLwstAtchFileMapper | path: lwstId | { cplwLwstAtchFileVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstcost | GET | CplwLwstCostController.list → CplwLwstCostServiceImpl → CplwLwstCostMapper | - | { items: [firInstDepst, firInstRwmny, seInstDepst, seInstRwmny, thrInstDepst, thrInstRwmny], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstcost/new | GET | CplwLwstCostController.regist → CplwLwstCostServiceImpl → CplwLwstCostMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstcost | POST | CplwLwstCostController.insert → CplwLwstCostServiceImpl → CplwLwstCostMapper | body: CplwLwstCostVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstcost/{lwstId} | PUT | CplwLwstCostController.update → CplwLwstCostServiceImpl → CplwLwstCostMapper | body: CplwLwstCostVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstcost/{lwstId} | GET | CplwLwstCostController.view → CplwLwstCostServiceImpl → CplwLwstCostMapper | path: lwstId | { cplwLwstCostVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstdscs | GET | CplwLwstDscsController.list → CplwLwstDscsServiceImpl → CplwLwstDscsMapper | - | { items: [dscsDe, nextDscsDe, istryAssr, partnAssr, jdgmtPos, dscsRm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstdscs/new | GET | CplwLwstDscsController.regist → CplwLwstDscsServiceImpl → CplwLwstDscsMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstdscs | POST | CplwLwstDscsController.insert → CplwLwstDscsServiceImpl → CplwLwstDscsMapper | body: CplwLwstDscsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstdscs/{lwstId} | PUT | CplwLwstDscsController.update → CplwLwstDscsServiceImpl → CplwLwstDscsMapper | body: CplwLwstDscsVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstdscs/{lwstId} | GET | CplwLwstDscsController.view → CplwLwstDscsServiceImpl → CplwLwstDscsMapper | path: lwstId | { cplwLwstDscsVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstincdnt | GET | CplwLwstIncdntController.list → CplwLwstIncdntServiceImpl → CplwLwstIncdntMapper | - | { items: [incdntDe, incdntClCdNm, progrsMatter, relatePrcdnt, incdntRm], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstincdnt/new | GET | CplwLwstIncdntController.regist → CplwLwstIncdntServiceImpl → CplwLwstIncdntMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstincdnt | POST | CplwLwstIncdntController.insert → CplwLwstIncdntServiceImpl → CplwLwstIncdntMapper | body: CplwLwstIncdntVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstincdnt/{lwstId} | PUT | CplwLwstIncdntController.update → CplwLwstIncdntServiceImpl → CplwLwstIncdntMapper | body: CplwLwstIncdntVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwstincdnt/{lwstId} | GET | CplwLwstIncdntController.view → CplwLwstIncdntServiceImpl → CplwLwstIncdntMapper | path: lwstId | { cplwLwstIncdntVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwststrwt | GET | CplwLwstStrwtController.list → CplwLwstStrwtServiceImpl → CplwLwstStrwtMapper | - | { items: [instCdNm, strwtAllAmt, strwtTrueAmt, strwtFalseAmt, strwtTrueRate], total } | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwststrwt/new | GET | CplwLwstStrwtController.regist → CplwLwstStrwtServiceImpl → CplwLwstStrwtMapper | - | JSON | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwststrwt | POST | CplwLwstStrwtController.insert → CplwLwstStrwtServiceImpl → CplwLwstStrwtMapper | body: CplwLwstStrwtVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwststrwt/{lwstId} | PUT | CplwLwstStrwtController.update → CplwLwstStrwtServiceImpl → CplwLwstStrwtMapper | body: CplwLwstStrwtVOReq (form 필드) | { resultCd, message, id } | @Transactional | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |
| - | /api/cplw/lwststrwt/{lwstId} | GET | CplwLwstStrwtController.view → CplwLwstStrwtServiceImpl → CplwLwstStrwtMapper | path: lwstId | { cplwLwstStrwtVO } 상세 필드 | readOnly | 메뉴 권한(TB_COSY_RSC) | 백엔드팀(미정) | 미개발 |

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
| BR-001 | CPW_040101_01 | 조건부 표시: cplwLwstVO.calBtn 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwst/CplwLwstList.jsp:L114 |
| BR-002 | CPW_040101_02 | 조건부 표시: cplwLwstVO.calBtn 일 때 [저장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwst/CplwLwstRegist.jsp:L97 |
| BR-003 | CPW_040101_02 | 데이터 존재 여부에 따른 표시: !empty cplwLwstVO.lwstId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwst/CplwLwstRegist.jsp:L98 |
| BR-004 | CPW_040101_03 | 조건부 표시: cplwLwstVO.calBtn 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwst/CplwLwstView.jsp:L80 |
| BR-005 | CPW_040101_03 | 조건부 표시: cplwLwstVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwst/CplwLwstView.jsp:L81 |
| BR-006 | CPW_040101_03 | 조건부 표시: cplwLwstVO.calBtn 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwst/CplwLwstView.jsp:L82 |
| BR-007 | CPW_040101_04 | 조건부 표시: cplwLwstVO.calBtn 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstatchfile/CplwLwstAtchFileList.jsp:L9 |
| BR-008 | CPW_040101_05 | 조건부 표시: cplwLwstVO.calBtn 일 때 [저장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp:L42 |
| BR-009 | CPW_040101_06 | 조건부 표시: cplwLwstVO.calBtn 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstatchfile/CplwLwstAtchFileView.jsp:L39 |
| BR-010 | CPW_040101_06 | 조건부 표시: cplwLwstVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstatchfile/CplwLwstAtchFileView.jsp:L40 |
| BR-011 | CPW_040101_06 | 데이터 존재 여부에 따른 표시: !empty cplwLwstAtchFileVO.lwstId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstatchfile/CplwLwstAtchFileView.jsp:L41 |
| BR-012 | CPW_040101_07 | 조건부 표시: cplwLwstVO.calBtn 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstcost/CplwLwstCostList.jsp:L8 |
| BR-013 | CPW_040101_08 | 조건부 표시: cplwLwstVO.calBtn 일 때 [저장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstcost/CplwLwstCostRegist.jsp:L55 |
| BR-014 | CPW_040101_09 | 조건부 표시: cplwLwstVO.calBtn 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstcost/CplwLwstCostView.jsp:L54 |
| BR-015 | CPW_040101_09 | 조건부 표시: cplwLwstVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstcost/CplwLwstCostView.jsp:L55 |
| BR-016 | CPW_040101_09 | 데이터 존재 여부에 따른 표시: !empty cplwLwstCostVO.lwstId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstcost/CplwLwstCostView.jsp:L56 |
| BR-017 | CPW_040101_10 | 조건부 표시: cplwLwstVO.calBtn 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstdscs/CplwLwstDscsList.jsp:L9 |
| BR-018 | CPW_040101_11 | 조건부 표시: cplwLwstVO.calBtn 일 때 [저장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstdscs/CplwLwstDscsRegist.jsp:L53 |
| BR-019 | CPW_040101_12 | 조건부 표시: cplwLwstVO.calBtn 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstdscs/CplwLwstDscsView.jsp:L50 |
| BR-020 | CPW_040101_12 | 조건부 표시: cplwLwstVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstdscs/CplwLwstDscsView.jsp:L51 |
| BR-021 | CPW_040101_12 | 데이터 존재 여부에 따른 표시: !empty cplwLwstDscsVO.lwstId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstdscs/CplwLwstDscsView.jsp:L52 |
| BR-022 | CPW_040101_13 | 조건부 표시: cplwLwstVO.calBtn 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstincdnt/CplwLwstIncdntList.jsp:L9 |
| BR-023 | CPW_040101_14 | 조건부 표시: cplwLwstVO.calBtn 일 때 [저장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstincdnt/CplwLwstIncdntRegist.jsp:L51 |
| BR-024 | CPW_040101_15 | 조건부 표시: cplwLwstVO.calBtn 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstincdnt/CplwLwstIncdntView.jsp:L50 |
| BR-025 | CPW_040101_15 | 조건부 표시: cplwLwstVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstincdnt/CplwLwstIncdntView.jsp:L51 |
| BR-026 | CPW_040101_15 | 데이터 존재 여부에 따른 표시: !empty cplwLwstIncdntVO.lwstId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwstincdnt/CplwLwstIncdntView.jsp:L52 |
| BR-027 | CPW_040101_16 | 조건부 표시: cplwLwstVO.calBtn 일 때 [추가] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwststrwt/CplwLwstStrwtList.jsp:L9 |
| BR-028 | CPW_040101_17 | 조건부 표시: cplwLwstVO.calBtn 일 때 [저장] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwststrwt/CplwLwstStrwtRegist.jsp:L56 |
| BR-029 | CPW_040101_18 | 조건부 표시: cplwLwstVO.calBtn 일 때 [신규등록] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwststrwt/CplwLwstStrwtView.jsp:L51 |
| BR-030 | CPW_040101_18 | 조건부 표시: cplwLwstVO.calBtn 일 때 [수정] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwststrwt/CplwLwstStrwtView.jsp:L52 |
| BR-031 | CPW_040101_18 | 데이터 존재 여부에 따른 표시: !empty cplwLwstStrwtVO.lwstId 일 때 [삭제] 버튼 노출 | JSP <c:if>(버튼 숨김) | 프론트 조건부 렌더링 + 서버 검증 | cplw/lwststrwt/CplwLwstStrwtView.jsp:L53 |

### 6.2 입력값 검증

| 항목 | 검증 규칙 | 오류 메시지 | 현행 검증 위치 | 전환 후 | 출처 |
|---|---|---|---|---|---|
| 사건분류(lwstClCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwst/CplwLwstRegist.jsp:L21 |
| 심급(instCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwst/CplwLwstRegist.jsp:L23 |
| 원고(acusrNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwst/CplwLwstRegist.jsp:L27 |
| 피고(prsnerNm) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwst/CplwLwstRegist.jsp:L33 |
| 진행상태(progrsCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwst/CplwLwstRegist.jsp:L45 |
| 사건명(incdntTyCd) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwst/CplwLwstRegist.jsp:L51 |
| 사건분류(lwstClCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwst/CplwLwst.xml |
| 심급(instCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwst/CplwLwst.xml |
| 원고(acusrNm) | 필수, 최대 200 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwst/CplwLwst.xml |
| 피고(prsnerNm) | 필수, 최대 200 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwst/CplwLwst.xml |
| 원고 대리인(acusrAgent) | 최대 200 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCplwLwstVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwst/CplwLwst.xml |
| 피고 대리인(prsnerAgent) | 최대 200 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCplwLwstVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwst/CplwLwst.xml |
| 원고 소가(acusrStrwt) | 최대 30자 | Commons Validator 기본 메시지(errors.maxlength) | Validator XML + JS(validateCplwLwstVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwst/CplwLwst.xml |
| 피고 소가(prsnerStrwt) | 최대 30자 | Commons Validator 기본 메시지(errors.maxlength) | Validator XML + JS(validateCplwLwstVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwst/CplwLwst.xml |
| 진행상태(progrsCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwst/CplwLwst.xml |
| 사건명(incdntTyCd) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwst/CplwLwst.xml |
| 심급(instCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp:L22 |
| 심급(instCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstAtchFileVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstatchfile/CplwLwstAtchFile.xml |
| 내용(atchFileRm) | 최대 1000자 | Commons Validator 기본 메시지(errors.maxlength) | Validator XML + JS(validateCplwLwstAtchFileVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstatchfile/CplwLwstAtchFile.xml |
| !validateCplwLwstAtchFileVO(document.form1)){ return; }else if(selector_temp.getFileTotal()<1 | 스크립트 검증 | 판결문 제출 필수입니다. | JS | Zod refine / 서버 검증 | cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp:L51 |
| 1심 착수금(firInstDepst) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwstcost/CplwLwstCostRegist.jsp:L20 |
| 1심 성공 보수금(firInstRwmny) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwstcost/CplwLwstCostRegist.jsp:L24 |
| 1심 착수금(firInstDepst) | 필수, 최대 30자 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstCostVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstcost/CplwLwstCost.xml |
| 1심 성공 보수금(firInstRwmny) | 필수, 최대 30자 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstCostVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstcost/CplwLwstCost.xml |
| 2심 착수금(seInstDepst) | 최대 30자 | Commons Validator 기본 메시지(errors.maxlength) | Validator XML + JS(validateCplwLwstCostVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstcost/CplwLwstCost.xml |
| 2심 성공 보수금(seInstRwmny) | 최대 30자 | Commons Validator 기본 메시지(errors.maxlength) | Validator XML + JS(validateCplwLwstCostVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstcost/CplwLwstCost.xml |
| 3심 착수금(thrInstDepst) | 최대 30자 | Commons Validator 기본 메시지(errors.maxlength) | Validator XML + JS(validateCplwLwstCostVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstcost/CplwLwstCost.xml |
| 3심 성공 보수금(thrInstRwmny) | 최대 30자 | Commons Validator 기본 메시지(errors.maxlength) | Validator XML + JS(validateCplwLwstCostVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstcost/CplwLwstCost.xml |
| 변론일자(dscsDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwstdscs/CplwLwstDscsRegist.jsp:L20 |
| 차회기일자(nextDscsDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwstdscs/CplwLwstDscsRegist.jsp:L22 |
| 당사주장(istryAssr) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwstdscs/CplwLwstDscsRegist.jsp:L26 |
| 상대방주장(partnAssr) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwstdscs/CplwLwstDscsRegist.jsp:L30 |
| 재판부입장(jdgmtPos) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwstdscs/CplwLwstDscsRegist.jsp:L34 |
| 당사주장(istryAssr) | 필수, 최대 4000 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstDscsVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstdscs/CplwLwstDscs.xml |
| 상대방주장(partnAssr) | 필수, 최대 4000 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstDscsVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstdscs/CplwLwstDscs.xml |
| 재판부입장(jdgmtPos) | 필수, 최대 4000 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstDscsVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstdscs/CplwLwstDscs.xml |
| 비고(dscsRm) | 최대 1000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCplwLwstDscsVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstdscs/CplwLwstDscs.xml |
| 변론일자(dscsDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstDscsVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstdscs/CplwLwstDscs.xml |
| 차회기일자(nextDscsDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstDscsVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstdscs/CplwLwstDscs.xml |
| 사건일자(incdntDe) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwstincdnt/CplwLwstIncdntRegist.jsp:L20 |
| 사건분류(incdntClCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwstincdnt/CplwLwstIncdntRegist.jsp:L24 |
| 사건일자(incdntDe) | 필수, date | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstIncdntVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstincdnt/CplwLwstIncdnt.xml |
| 사건분류(incdntClCdId) | 필수, 최대 4000 byte | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstIncdntVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstincdnt/CplwLwstIncdnt.xml |
| 진행사항(progrsMatter) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCplwLwstIncdntVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstincdnt/CplwLwstIncdnt.xml |
| 관련 판례(relatePrcdnt) | 최대 4000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCplwLwstIncdntVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstincdnt/CplwLwstIncdnt.xml |
| 비고(incdntRm) | 최대 1000 byte | Commons Validator 기본 메시지(errors.maxByte) | Validator XML + JS(validateCplwLwstIncdntVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwstincdnt/CplwLwstIncdnt.xml |
| 심급(instCdId) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwststrwt/CplwLwstStrwtRegist.jsp:L20 |
| 소가(strwtAllAmt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwststrwt/CplwLwstStrwtRegist.jsp:L24 |
| 승소가(strwtTrueAmt) | 필수(화면 필수 표시 th.indi) | - | JSP 표시 / JS | Zod required + 서버 검증 | cplw/lwststrwt/CplwLwstStrwtRegist.jsp:L33 |
| 심급(instCdId) | 필수 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstStrwtVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwststrwt/CplwLwstStrwt.xml |
| 소가(strwtAllAmt) | 필수, 최대 30자 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstStrwtVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwststrwt/CplwLwstStrwt.xml |
| 승소가(strwtTrueAmt) | 필수, 최대 30자 | Commons Validator 기본 메시지(errors.required) | Validator XML + JS(validateCplwLwstStrwtVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwststrwt/CplwLwstStrwt.xml |
| 패소가(strwtFalseAmt) | 최대 30자 | Commons Validator 기본 메시지(errors.maxlength) | Validator XML + JS(validateCplwLwstStrwtVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwststrwt/CplwLwstStrwt.xml |
| 승소율(strwtTrueRate) | 최대 30자 | Commons Validator 기본 메시지(errors.maxlength) | Validator XML + JS(validateCplwLwstStrwtVO) | Zod 스키마 + 서버 @Valid | validator/cplw/lwststrwt/CplwLwstStrwt.xml |

### 6.3 메시지 목록

| 메시지 ID | 유형 | 내용 | 표시 방식 (현행 → 전환) | 출처 |
|---|---|---|---|---|
| MSG-001 | 확인 | 저장하시겠습니까? | confirm() → 확인 모달 | cplw/lwst/CplwLwstRegist.jsp:L123 |
| MSG-002 | 확인 | 삭제하시겠습니까? | confirm() → 확인 모달 | cplw/lwst/CplwLwstRegist.jsp:L98 |
| MSG-003 | 알림 | 판결문 제출 필수입니다. | alert() → Toast | cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp:L54 |
| MSG-004 | 서버 | 사건분류 (cpw.lw.lwst.lwstClCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-005 | 서버 | 심급 (cpw.lw.lwst.instCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-006 | 서버 | 진행상태 (cpw.lw.lwst.progrsCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-007 | 서버 | 소송결과 (cpw.lw.lwst.resultCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-008 | 서버 | 사건명 (cpw.lw.lwst.incdntTyCd) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-009 | 서버 | 사건년도 (cpw.lw.lwst.incdntYear) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-010 | 서버 | 사건구분코드 (cpw.lw.lwst.incdntCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-011 | 서버 | 사건번호 (cpw.lw.lwst.incdntNo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-012 | 서버 | 관할법원 (cpw.lw.lwst.courtCdId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-013 | 서버 | 서면 제출일자 (cpw.lw.lwst.docmntDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-014 | 서버 | 소장접수일 (cpw.lw.lwst.rceptDe) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-015 | 서버 | 원고 (cpw.lw.lwst.acusrNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-016 | 서버 | 원고 대리인 (cpw.lw.lwst.acusrAgent) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-017 | 서버 | 원고 소가 (cpw.lw.lwst.acusrStrwt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-018 | 서버 | 피고 (cpw.lw.lwst.prsnerNm) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-019 | 서버 | 피고 대리인 (cpw.lw.lwst.prsnerAgent) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-020 | 서버 | 피고 소가 (cpw.lw.lwst.prsnerStrwt) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-021 | 서버 | 소송담당자 (cpw.lw.lwst.firUserId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-022 | 서버 | 소송 의뢰부서 (cpw.lw.lwst.requestDeptId) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-023 | 서버 | 소송현황 (cpw.lw.lwst.info) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-024 | 서버 | 판결문 정보 (cpw.lw.lwstAtchFile.atchFileInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-025 | 서버 | 판결문 등록 (cpw.lw.lwstAtchFile.atchFileRegist) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-026 | 서버 | 판결문 수정 (cpw.lw.lwstAtchFile.atchFileModify) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-027 | 서버 | 소송비용 정보 (cpw.lw.lwstCost.costInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-028 | 서버 | 소송비용 등록 (cpw.lw.lwstCost.costRegist) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-029 | 서버 | 소송비용 수정 (cpw.lw.lwstCost.costModify) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-030 | 서버 | 변론기일 등록 (cpw.lw.lwstDscs.dscsRegist) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-031 | 서버 | 변론기일 정보 (cpw.lw.lwstDscs.dscsInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-032 | 서버 | 변론기일 수정 (cpw.lw.lwstDscs.dscsModify) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-033 | 서버 | 사건일반내역 정보 (cpw.lw.lwstIncdnt.incdntInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-034 | 서버 | 사건일반내역 등록 (cpw.lw.lwstIncdnt.incdntRegist) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-035 | 서버 | 사건일반내역 수정 (cpw.lw.lwstIncdnt.incdntModify) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-036 | 서버 | 승소율 (cpw.lw.lwstStrwt.strwtInfo) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-037 | 서버 | 승소율 (cpw.lw.lwstStrwt.strwtRegist) | 응답 message → Toast | Controller/ServiceImpl getMessage |
| MSG-038 | 서버 | 승소율 (cpw.lw.lwstStrwt.strwtModify) | 응답 message → Toast | Controller/ServiceImpl getMessage |

## 7. 권한·세션·보안 요구사항

### 7.1 권한별 화면/기능 접근

권한 열은 메뉴 유형(관리부서 메뉴 CPW / 공통 화면) 기준 추정값이며, 권한그룹-메뉴 자원 매핑 데이터(운영 DB)로 확인이 필요하다.

| 화면/기능 | 집행부서 사용자(ROLE_STOPRT) | 관리부서(ROLE_MANAGE) | 시스템관리자(ROLE_ADMIN) | 현행 제어 위치 | 출처 |
|---|---|---|---|---|---|
| 소송관리 목록 (/cplw/lwst/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040101_01 |
| 소송관리 검색 (/cplw/lwst/search.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040101_02 |
| 소송관리 상세조회 (/cplw/lwst/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_040101_03 |
| 소송관리 등록화면 (/cplw/lwst/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_040101_04 |
| 소송관리 수정화면 (/cplw/lwst/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_040101_05 |
| 소송관리 입력처리 (/cplw/lwst/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_06 |
| 소송관리 수정처리 (/cplw/lwst/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_07 |
| 소송관리 삭제처리 (/cplw/lwst/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_040101_08 |
| 소송관리 엑셀다운 (/cplw/lwst/exceldown.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 엑셀다운로드(COM_020_007) | TB_COSY_RSC CPW_040101_09 |
| 소송관리_판결문 목록 (/cplw/lwstatchfile/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040101_11 |
| 소송관리_판결문 상세조회 (/cplw/lwstatchfile/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_040101_13 |
| 소송관리_판결문 등록화면 (/cplw/lwstatchfile/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_040101_14 |
| 소송관리_판결문 수정화면 (/cplw/lwstatchfile/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_040101_15 |
| 소송관리_판결문 입력처리 (/cplw/lwstatchfile/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_16 |
| 소송관리_판결문 수정처리 (/cplw/lwstatchfile/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_17 |
| 소송관리_판결문 삭제처리 (/cplw/lwstatchfile/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_040101_18 |
| 소송관리_소송비용 목록 (/cplw/lwstcost/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040101_21 |
| 소송관리_소송비용 상세조회 (/cplw/lwstcost/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_040101_23 |
| 소송관리_소송비용 등록화면 (/cplw/lwstcost/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_040101_24 |
| 소송관리_소송비용 수정화면 (/cplw/lwstcost/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_040101_25 |
| 소송관리_소송비용 입력처리 (/cplw/lwstcost/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_26 |
| 소송관리_소송비용 수정처리 (/cplw/lwstcost/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_27 |
| 소송관리_소송비용 삭제처리 (/cplw/lwstcost/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_040101_28 |
| 소송관리_변론기일 목록 (/cplw/lwstdscs/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040101_31 |
| 소송관리_변론기일 상세조회 (/cplw/lwstdscs/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_040101_33 |
| 소송관리_변론기일 등록화면 (/cplw/lwstdscs/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_040101_34 |
| 소송관리_변론기일 수정화면 (/cplw/lwstdscs/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_040101_35 |
| 소송관리_변론기일 입력처리 (/cplw/lwstdscs/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_36 |
| 소송관리_변론기일 수정처리 (/cplw/lwstdscs/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_37 |
| 소송관리_변론기일 삭제처리 (/cplw/lwstdscs/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_040101_38 |
| 소송관리_사건내역 목록 (/cplw/lwstincdnt/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040101_41 |
| 소송관리_사건내역 상세조회 (/cplw/lwstincdnt/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_040101_43 |
| 소송관리_사건내역 등록화면 (/cplw/lwstincdnt/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_040101_44 |
| 소송관리_사건내역 수정화면 (/cplw/lwstincdnt/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_040101_45 |
| 소송관리_사건내역 입력처리 (/cplw/lwstincdnt/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_46 |
| 소송관리_사건내역 수정처리 (/cplw/lwstincdnt/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_47 |
| 소송관리_사건내역 삭제처리 (/cplw/lwstincdnt/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_040101_48 |
| 소송관리_승소율 목록 (/cplw/lwststrwt/list.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 조회(COM_020_001) | TB_COSY_RSC CPW_040101_51 |
| 소송관리_승소율 상세조회 (/cplw/lwststrwt/view.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 상세조회(COM_020_002) | TB_COSY_RSC CPW_040101_53 |
| 소송관리_승소율 등록화면 (/cplw/lwststrwt/regist.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 신규등록(COM_020_003) | TB_COSY_RSC CPW_040101_54 |
| 소송관리_승소율 수정화면 (/cplw/lwststrwt/modify.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 수정(COM_020_004) | TB_COSY_RSC CPW_040101_55 |
| 소송관리_승소율 입력처리 (/cplw/lwststrwt/insert.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_56 |
| 소송관리_승소율 수정처리 (/cplw/lwststrwt/update.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 저장(COM_020_005) | TB_COSY_RSC CPW_040101_57 |
| 소송관리_승소율 삭제처리 (/cplw/lwststrwt/delete.do) | X | O | O | Spring Security URL 자원 + IncBtn 버튼유형 삭제(COM_020_006) | TB_COSY_RSC CPW_040101_58 |

### 7.2 세션·인증

| 항목 | 현행 | 전환 후 |
|---|---|---|
| 인증 방식 | Spring Security(eGovFrame egov-security) 폼 로그인 `/login.do`, 세션 쿠키(JSESSIONID) | 세션 유지 또는 JWT 전환 (확정 필요) |
| 세션에서 쓰는 값 | 서버: `EgovUserDetailsHelper.getAuthenticatedUser()`(사용자ID·부서·직급·직책 등, context-security.xml 사용자 쿼리). JSP의 `sessionScope` 직접 참조 없음 | 사용자 정보 API(/api/me) + 전역 상태(Zustand 등) |
| 세션 만료 처리 | common.js `/ajaxSessionTimeCheck.do` 확인, 권한 없음 → `/sec/ram/accessDenied.do`, 오류 → cocm/error/error.jsp(web.xml 400/401/404/500) | 401/403 응답 시 공통 인터셉터에서 로그인/권한없음 화면 처리 |

### 7.3 보안 점검

- [ ] CSRF 토큰 처리 방식 — 현행: context-security.xml에 CSRF 설정·JSP `_csrf` 토큰 미검출 → 전환: 헤더 방식(X-CSRF-TOKEN) 또는 SameSite 쿠키 정책 확정
- [ ] JSP 내 SQL의 SQL Injection 위험 제거 — JSP 내 SQL 없음(5장). Mapper XML의 `${}` 치환 사용 여부 별도 점검
- [ ] XSS: `<c:out>` 92곳, 태그 본문 EL 직접 출력 0곳 확인 → React 기본 이스케이프 사용, dangerouslySetInnerHTML 사용 금지(에디터 본문 출력은 sanitize)
- [ ] 화면에 숨겨 둔 민감정보(hidden 필드, JS 변수) 제거 — hidden 필드: lwstId, requestDeptId, requestDeptBgnde, firUserId, firUserBgnde, dscsSn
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
| CPW_040101_01 | /cplw/lwst/list.do, /cplw/lwst/search.do | /cplw/lwst | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_02 | /cplw/lwst/regist.do, /cplw/lwst/modify.do | /cplw/lwst/new , /cplw/lwst/:lwstId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_03 | /cplw/lwst/view.do | /cplw/lwst/:lwstId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_04 | /cplw/lwstatchfile/list.do, /cplw/lwstatchfile/listAll.do | /cplw/lwstatchfile | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_05 | /cplw/lwstatchfile/regist.do, /cplw/lwstatchfile/modify.do | /cplw/lwstatchfile/new , /cplw/lwstatchfile/:lwstId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_06 | /cplw/lwstatchfile/view.do | /cplw/lwstatchfile/:lwstId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_07 | /cplw/lwstcost/list.do, /cplw/lwstcost/listAll.do | /cplw/lwstcost | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_08 | /cplw/lwstcost/regist.do, /cplw/lwstcost/modify.do | /cplw/lwstcost/new , /cplw/lwstcost/:lwstId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_09 | /cplw/lwstcost/view.do | /cplw/lwstcost/:lwstId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_10 | /cplw/lwstdscs/list.do, /cplw/lwstdscs/listAll.do | /cplw/lwstdscs | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_11 | /cplw/lwstdscs/regist.do, /cplw/lwstdscs/modify.do | /cplw/lwstdscs/new , /cplw/lwstdscs/:lwstId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_12 | /cplw/lwstdscs/view.do | /cplw/lwstdscs/:lwstId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_13 | /cplw/lwstincdnt/list.do, /cplw/lwstincdnt/listAll.do | /cplw/lwstincdnt | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_14 | /cplw/lwstincdnt/regist.do, /cplw/lwstincdnt/modify.do | /cplw/lwstincdnt/new , /cplw/lwstincdnt/:lwstId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_15 | /cplw/lwstincdnt/view.do | /cplw/lwstincdnt/:lwstId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_16 | /cplw/lwststrwt/list.do, /cplw/lwststrwt/listAll.do | /cplw/lwststrwt | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_17 | /cplw/lwststrwt/regist.do, /cplw/lwststrwt/modify.do | /cplw/lwststrwt/new , /cplw/lwststrwt/:lwstId/edit | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |
| CPW_040101_18 | /cplw/lwststrwt/view.do | /cplw/lwststrwt/:lwstId | MainLayout | 관리부서(ROLE_MANAGE)·ROLE_ADMIN | 기존 URL은 redirect |

### 8.3 컴포넌트 설계

| 구분 | 컴포넌트 | 대체하는 현행 요소 | 사용 화면 | 비고 |
|---|---|---|---|---|
| 공통 | <SearchForm /> | 화면별 검색 영역(searchWrap/well) | CPW_040101_01 |  |
| 공통 | <DataGrid /> | table + jQuery DOM 조작, orderNm 정렬 | CPW_040101_01, CPW_040101_04, CPW_040101_07, CPW_040101_10, CPW_040101_13, CPW_040101_16 |  |
| 공통 | <Pagination /> | simplePagination / goPagination | CPW_040101_01 |  |
| 공통 | <AuthButton /> | IncBtn 버튼유형 권한 제어 | CPW_040101_01, CPW_040101_02, CPW_040101_03, CPW_040101_04, CPW_040101_05, CPW_040101_06, CPW_040101_07, CPW_040101_08, CPW_040101_09, CPW_040101_10, CPW_040101_11, CPW_040101_12, CPW_040101_13, CPW_040101_14, CPW_040101_15, CPW_040101_16, CPW_040101_17, CPW_040101_18 |  |
| 공통 | <CodeSelect /> | <ct:comm> 공통코드 콤보 | CPW_040101_01, CPW_040101_02, CPW_040101_05, CPW_040101_14, CPW_040101_17 |  |
| 공통 | <ConfirmModal /> | confirm()/alert() | CPW_040101_02, CPW_040101_03, CPW_040101_05, CPW_040101_06, CPW_040101_08, CPW_040101_09, CPW_040101_11, CPW_040101_12, CPW_040101_14, CPW_040101_15, CPW_040101_17, CPW_040101_18 |  |
| 공통 | <UserFindModal /> / <DeptFindModal /> | goFindUserPopup / goFindDeptPopup | CPW_040101_02 |  |
| 공통 | <FileUpload /> | c:import /file/fileUpload.do | CPW_040101_05, CPW_040101_08, CPW_040101_11, CPW_040101_14, CPW_040101_17 |  |
| 공통 | <FileList /> | c:import /file/fileList.do | CPW_040101_06, CPW_040101_09, CPW_040101_12, CPW_040101_15, CPW_040101_18 |  |
| 업무 | <CplwLwstList /> | cplw/lwst/CplwLwstList.jsp | CPW_040101_01 | 목록 |
| 업무 | <CplwLwstRegist /> | cplw/lwst/CplwLwstRegist.jsp | CPW_040101_02 | 등록·수정 |
| 업무 | <CplwLwstView /> | cplw/lwst/CplwLwstView.jsp | CPW_040101_03 | 상세 |
| 업무 | <CplwLwstAtchFileList /> | cplw/lwstatchfile/CplwLwstAtchFileList.jsp | CPW_040101_04 | 목록 |
| 업무 | <CplwLwstAtchFileRegist /> | cplw/lwstatchfile/CplwLwstAtchFileRegist.jsp | CPW_040101_05 | 등록·수정 |
| 업무 | <CplwLwstAtchFileView /> | cplw/lwstatchfile/CplwLwstAtchFileView.jsp | CPW_040101_06 | 상세 |
| 업무 | <CplwLwstCostList /> | cplw/lwstcost/CplwLwstCostList.jsp | CPW_040101_07 | 목록 |
| 업무 | <CplwLwstCostRegist /> | cplw/lwstcost/CplwLwstCostRegist.jsp | CPW_040101_08 | 등록·수정 |
| 업무 | <CplwLwstCostView /> | cplw/lwstcost/CplwLwstCostView.jsp | CPW_040101_09 | 상세 |
| 업무 | <CplwLwstDscsList /> | cplw/lwstdscs/CplwLwstDscsList.jsp | CPW_040101_10 | 목록 |
| 업무 | <CplwLwstDscsRegist /> | cplw/lwstdscs/CplwLwstDscsRegist.jsp | CPW_040101_11 | 등록·수정 |
| 업무 | <CplwLwstDscsView /> | cplw/lwstdscs/CplwLwstDscsView.jsp | CPW_040101_12 | 상세 |
| 업무 | <CplwLwstIncdntList /> | cplw/lwstincdnt/CplwLwstIncdntList.jsp | CPW_040101_13 | 목록 |
| 업무 | <CplwLwstIncdntRegist /> | cplw/lwstincdnt/CplwLwstIncdntRegist.jsp | CPW_040101_14 | 등록·수정 |
| 업무 | <CplwLwstIncdntView /> | cplw/lwstincdnt/CplwLwstIncdntView.jsp | CPW_040101_15 | 상세 |
| 업무 | <CplwLwstStrwtList /> | cplw/lwststrwt/CplwLwstStrwtList.jsp | CPW_040101_16 | 목록 |
| 업무 | <CplwLwstStrwtRegist /> | cplw/lwststrwt/CplwLwstStrwtRegist.jsp | CPW_040101_17 | 등록·수정 |
| 업무 | <CplwLwstStrwtView /> | cplw/lwststrwt/CplwLwstStrwtView.jsp | CPW_040101_18 | 상세 |

### 8.4 UX 개선 항목

| 개선 ID | 화면 ID | 현행 문제점 | 개선 내용 | 기대 효과 | 우선순위 |
|---|---|---|---|---|---|
| UX-001 | CPW_040101_01, CPW_040101_04, CPW_040101_07, CPW_040101_10, CPW_040101_13, CPW_040101_16 | 조회·저장할 때마다 form submit으로 페이지 전체 새로고침 | 비동기 조회/저장, 검색 조건 URL 쿼리 유지 | 응답 체감 개선, 뒤로가기 시 조건 유지 | 상 |
| UX-002 | CPW_040101_01, CPW_040101_04, CPW_040101_07, CPW_040101_10, CPW_040101_13, CPW_040101_16 | 결과 없음/로딩 상태를 스크립트(callEmptyData)로 처리 | 로딩·빈 상태·오류 상태 컴포넌트 표준화 | 상태 인지 향상 | 중 |
| UX-003 | CPW_040101_04, CPW_040101_06, CPW_040101_07, CPW_040101_09, CPW_040101_10, CPW_040101_12, CPW_040101_13, CPW_040101_15, CPW_040101_16, CPW_040101_18 | 동기 Ajax(async:false)로 화면이 멈춤 | 비동기 호출 + 로딩 인디케이터 | 응답 중 UI 멈춤 제거 | 상 |
| UX-004 | CPW_040101_02, CPW_040101_03, CPW_040101_05, CPW_040101_06, CPW_040101_08, CPW_040101_09, CPW_040101_11, CPW_040101_12, CPW_040101_14, CPW_040101_15, CPW_040101_17, CPW_040101_18 | 브라우저 기본 confirm/alert 사용 | 공통 확인 모달·Toast로 표준화 | 일관된 메시지 UX | 중 |
| UX-005 | CPW_040101_02, CPW_040101_05, CPW_040101_08, CPW_040101_11, CPW_040101_14, CPW_040101_17 | 저장 시점에만 검증(alert) | 필드 단위 실시간 검증 메시지(RHF + Zod) | 입력 오류 즉시 인지 | 중 |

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
| RSK-005 | 첨부파일 업로드/다운로드 호환(기존 파일 경로·권한) | 중 | 중 | 파일 API 공통화, 기존 첨부 데이터 다운로드 검증 |  |

### 10.2 미결 사항

| No | 내용 | 관련 화면 | 확인 대상자 | 기한 | 상태 | 결정 내용 |
|---|---|---|---|---|---|---|
| 1 | 전환 방식·우선순위(본 문서 제안값) 확정 | CPW_040101_01, CPW_040101_02, CPW_040101_03, CPW_040101_04, CPW_040101_05, CPW_040101_06 외 | 현업·PM |  | 미결 |  |
| 2 | 신규 REST API 명세(경로·DTO) 확정 | 4.2, 5.5 | 백엔드팀 |  | 미결 |  |
| 3 | 인증 방식(세션 유지/JWT) 및 CSRF 처리 방식 결정 | 7.2, 7.3 | 아키텍트 |  | 미결 |  |
| 4 | 현행 화면 캡처 첨부 | 3장 ① | 작성자 |  | 미결 |  |

### 10.3 테스트·검수 기준

| 화면 ID | 테스트 시나리오 | 기대 결과 | 현행 결과와 비교 | 결과 |
|---|---|---|---|---|
| CPW_040101_01 | REQ-FN-CPW_040101_01-001 — 검색 조건(사건분류, 심급, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면제출일, ~, 소장접수일, ~, 원고, 원고 대리인, 피고, 피고 대리 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_01 | REQ-FN-CPW_040101_01-002 — '표 #1' 목록에 사건분류, 심급, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면 제출일자, 소장접수일, 원고, 원고 대리인, 피고, 피고 대 | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_01 | REQ-FN-CPW_040101_01-003 — [검색] 기능을 제공해야 한다 — 목록 조회 (/cplw/lwst/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_01 | REQ-FN-CPW_040101_01-004 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwst/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_01 | REQ-FN-CPW_040101_01-005 — [엑셀다운] 기능을 제공해야 한다 — 엑셀 다운로드 (/cplw/lwst/exceldown.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_01 | REQ-FN-CPW_040101_01-006 — 목록 행 선택 시 '상세 조회' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_01 | REQ-SC-CPW_040101_01-009 — 버튼유형(COM_020) 권한에 따라 [검색, 신규등록, 엑셀다운] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_01 | REQ-FN-CPW_040101_01-010 — 현재 검색 조건으로 엑셀 파일을 다운로드할 수 있어야 한다 (Blob 다운로드 API). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_02 | REQ-FN-CPW_040101_02-001 — 사건분류, 심급, 원고, 원고 대리인, 피고, 피고 대리인, 원고 소가, 피고 소가, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면 제출일자,  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_02 | REQ-FN-CPW_040101_02-002 — [검색] 기능을 제공해야 한다 — 부서 찾기 팝업 (/find/dept/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_02 | REQ-FN-CPW_040101_02-003 — [검색] 기능을 제공해야 한다 — 사용자 찾기 팝업 (/find/user/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_02 | REQ-FN-CPW_040101_02-004 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/lwst/list.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_02 | REQ-FN-CPW_040101_02-005 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwst/insert.do, /cplw/lwst/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_02 | REQ-FN-CPW_040101_02-006 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cplw/lwst/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_02 | REQ-BR-CPW_040101_02-009 — 필수 항목(사건분류, 심급, 원고, 피고, 진행상태, 사건명) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_02 | REQ-SC-CPW_040101_02-010 — 버튼유형(COM_020) 권한에 따라 [검색, 목록, 저장, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_03 | REQ-FN-CPW_040101_03-001 — 사건분류, 심급, 원고, 원고 대리인, 피고, 피고 대리인, 원고 소가, 피고 소가, 진행상태, 소송결과, 사건명, 사건년도, 사건구분코드, 사건번호, 관할법원, 서면 제출일자,  | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_03 | REQ-FN-CPW_040101_03-002 — [목록] 기능을 제공해야 한다 — 목록 조회 (/cplw/lwst/search.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_03 | REQ-FN-CPW_040101_03-003 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwst/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_03 | REQ-FN-CPW_040101_03-004 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwst/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_03 | REQ-FN-CPW_040101_03-005 — [삭제] 기능을 제공해야 한다 — 삭제 처리 (/cplw/lwst/delete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_03 | REQ-SC-CPW_040101_03-008 — 버튼유형(COM_020) 권한에 따라 [목록, 신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_04 | REQ-FN-CPW_040101_04-001 — '표 #1' 목록에 심급, 판결문, 내용 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_04 | REQ-FN-CPW_040101_04-002 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_04 | REQ-FN-CPW_040101_04-003 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_04 | REQ-SC-CPW_040101_04-006 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_05 | REQ-FN-CPW_040101_05-001 — 심급, 내용, 판결문 파일첨부 항목을 입력·수정해야 한다 (필수: 심급, 판결문 파일첨부). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_05 | REQ-FN-CPW_040101_05-002 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwstatchfile/insert.do, /cplw/lwstatchfile/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_05 | REQ-BR-CPW_040101_05-005 — 필수 항목(심급) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_05 | REQ-SC-CPW_040101_05-006 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_05 | REQ-FN-CPW_040101_05-007 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_06 | REQ-FN-CPW_040101_06-001 — 심급, 내용, 판결문 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_06 | REQ-FN-CPW_040101_06-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwstatchfile/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_06 | REQ-FN-CPW_040101_06-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwstatchfile/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_06 | REQ-FN-CPW_040101_06-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cplw/lwstatchfile/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_06 | REQ-SC-CPW_040101_06-008 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_06 | REQ-FN-CPW_040101_06-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_07 | REQ-FN-CPW_040101_07-001 — '표 #1' 목록에 1심 착수금, 1심 성공 보수금, 2심 착수금, 2심 성공 보수금, 3심 착수금, 3심 성공 보수금 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_07 | REQ-FN-CPW_040101_07-002 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_07 | REQ-FN-CPW_040101_07-003 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_07 | REQ-SC-CPW_040101_07-006 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_08 | REQ-FN-CPW_040101_08-001 — 1심 착수금, 1심 성공 보수금, 2심 착수금, 2심 성공 보수금, 3심 착수금, 3심 성공 보수금, 파일첨부 항목을 입력·수정해야 한다 (필수: 1심 착수금, 1심 성공 보수금) | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_08 | REQ-FN-CPW_040101_08-002 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwstcost/insert.do, /cplw/lwstcost/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_08 | REQ-BR-CPW_040101_08-005 — 필수 항목(1심 착수금, 1심 성공 보수금) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_08 | REQ-SC-CPW_040101_08-006 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_08 | REQ-FN-CPW_040101_08-007 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_09 | REQ-FN-CPW_040101_09-001 — 1심 착수금, 1심 성공 보수금, 2심 착수금, 2심 성공 보수금, 3심 착수금, 3심 성공 보수금, 파일첨부 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_09 | REQ-FN-CPW_040101_09-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwstcost/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_09 | REQ-FN-CPW_040101_09-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwstcost/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_09 | REQ-FN-CPW_040101_09-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cplw/lwstcost/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_09 | REQ-SC-CPW_040101_09-008 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_09 | REQ-FN-CPW_040101_09-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_10 | REQ-FN-CPW_040101_10-001 — '표 #1' 목록에 변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_10 | REQ-FN-CPW_040101_10-002 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_10 | REQ-FN-CPW_040101_10-003 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_10 | REQ-SC-CPW_040101_10-006 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_11 | REQ-FN-CPW_040101_11-001 — 변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장, 비고, 파일첨부 항목을 입력·수정해야 한다 (필수: 변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_11 | REQ-FN-CPW_040101_11-002 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwstdscs/insert.do, /cplw/lwstdscs/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_11 | REQ-BR-CPW_040101_11-005 — 필수 항목(변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_11 | REQ-SC-CPW_040101_11-006 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_11 | REQ-FN-CPW_040101_11-007 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_12 | REQ-FN-CPW_040101_12-001 — 변론일자, 차회기일자, 당사주장, 상대방주장, 재판부입장, 비고, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_12 | REQ-FN-CPW_040101_12-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwstdscs/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_12 | REQ-FN-CPW_040101_12-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwstdscs/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_12 | REQ-FN-CPW_040101_12-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cplw/lwstdscs/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_12 | REQ-SC-CPW_040101_12-008 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_12 | REQ-FN-CPW_040101_12-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_13 | REQ-FN-CPW_040101_13-001 — '표 #1' 목록에 사건일자, 사건분류, 진행사항, 관련 판례, 비고 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_13 | REQ-FN-CPW_040101_13-002 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_13 | REQ-FN-CPW_040101_13-003 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_13 | REQ-SC-CPW_040101_13-006 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_14 | REQ-FN-CPW_040101_14-001 — 사건일자, 사건분류, 진행사항, 관련 판례, 비고, 파일첨부 항목을 입력·수정해야 한다 (필수: 사건일자, 사건분류). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_14 | REQ-FN-CPW_040101_14-002 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwstincdnt/insert.do, /cplw/lwstincdnt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_14 | REQ-BR-CPW_040101_14-005 — 필수 항목(사건일자, 사건분류) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_14 | REQ-SC-CPW_040101_14-006 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_14 | REQ-FN-CPW_040101_14-007 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_15 | REQ-FN-CPW_040101_15-001 — 사건일자, 사건분류, 진행사항, 관련 판례, 비고, 파일첨부 항목을 입력·수정해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_15 | REQ-FN-CPW_040101_15-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwstincdnt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_15 | REQ-FN-CPW_040101_15-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwstincdnt/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_15 | REQ-FN-CPW_040101_15-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cplw/lwstincdnt/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_15 | REQ-SC-CPW_040101_15-008 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_15 | REQ-FN-CPW_040101_15-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_16 | REQ-FN-CPW_040101_16-001 — '표 #1' 목록에 심급, 소가, 승소가, 패소가, 승소율 컬럼을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_16 | REQ-FN-CPW_040101_16-002 — [추가] 기능을 제공해야 한다 — 화면 내 스크립트 처리. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_16 | REQ-FN-CPW_040101_16-003 — 목록 행 선택 시 '화면 내 처리' 기능을 수행해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_16 | REQ-SC-CPW_040101_16-006 — 버튼유형(COM_020) 권한에 따라 [추가] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_17 | REQ-FN-CPW_040101_17-001 — 심급, 소가, 승소가, 패소가, 승소율, 파일첨부 항목을 입력·수정해야 한다 (필수: 심급, 소가, 승소가). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_17 | REQ-FN-CPW_040101_17-002 — [저장] 기능을 제공해야 한다 — 등록 처리, 수정 처리 (/cplw/lwststrwt/insert.do, /cplw/lwststrwt/update.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_17 | REQ-BR-CPW_040101_17-005 — 필수 항목(심급, 소가, 승소가) 입력 검증을 프론트(Zod)와 서버(@Valid) 양쪽에서 수행한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_17 | REQ-SC-CPW_040101_17-006 — 버튼유형(COM_020) 권한에 따라 [저장] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_17 | REQ-FN-CPW_040101_17-007 — 첨부파일 업로드/삭제를 공통 FileUpload 컴포넌트와 파일 API로 처리한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_18 | REQ-FN-CPW_040101_18-001 — 심급, 소가, 승소가, 패소가, 승소율, 파일첨부 항목을 표시해야 한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_18 | REQ-FN-CPW_040101_18-002 — [신규등록] 기능을 제공해야 한다 — 등록 화면 (/cplw/lwststrwt/regist.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_18 | REQ-FN-CPW_040101_18-003 — [수정] 기능을 제공해야 한다 — 수정 화면 (/cplw/lwststrwt/modify.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_18 | REQ-FN-CPW_040101_18-004 — [삭제] 기능을 제공해야 한다 — 비동기 삭제 (/cplw/lwststrwt/ajaxDelete.do). | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_18 | REQ-SC-CPW_040101_18-008 — 버튼유형(COM_020) 권한에 따라 [신규등록, 수정, 삭제] 버튼 노출을 제어하고(useAuth), 해당 API에서도 권한을 검증한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |
| CPW_040101_18 | REQ-FN-CPW_040101_18-009 — 첨부파일 목록 조회·다운로드를 공통 FileList 컴포넌트와 파일 API로 제공한다. | 현행과 같은 동작·데이터 결과 | 동일 여부 |  |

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
