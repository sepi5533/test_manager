package com.testmanager.analyzer.common;

/** Error codes of the design document (6.3). */
public enum ErrorCode {
    SRC_001("SRC-001", "저장소 접근/체크아웃 실패"),
    SRC_002("SRC-002", "인코딩 판별 실패(MS949 대체 디코딩)"),
    SRC_003("SRC-003", "의존 JAR 로딩 실패"),
    PARSE_001("PARSE-001", "Java 문법 오류"),
    PARSE_002("PARSE-002", "심볼 해석 실패"),
    PARSE_003("PARSE-003", "구현체 다수(모호)"),
    PARSE_004("PARSE-004", "중복 METHOD_KEY"),
    FLOW_001("FLOW-001", "순환/깊이/단계 상한"),
    SQL_001("SQL-001", "매퍼 XML 오류"),
    SQL_002("SQL-002", "SQL 파싱 실패"),
    SQL_003("SQL-003", "include 누락/순환"),
    SQL_004("SQL-004", "중복 SQL_KEY"),
    STD_SQL_001("STD-SQL-001", "DA 표준 위반: SELECT * 사용"),
    DB_001("DB-001", "Oracle 연결/제약 위반"),
    DB_002("DB-002", "저장 공간 부족"),
    API_001("API-001", "요청 검증 실패"),
    API_002("API-002", "동일 대상 RUN 중복 요청"),
    API_003("API-003", "분석 작업 큐 포화"),
    API_004("API-004", "대상 없음"),
    RUN_001("RUN-001", "RUN 중단(서버 재시작 등)"),
    // frontend screen analyzer (frontend_screen_analyzer_design 부록 A)
    FE_001("FE-001", "JSP·TSX 파싱 실패"),
    FE_002("FE-002", "include·import 대상 파일 없음"),
    FE_003("FE-003", "화면 유형 판정 불가"),
    FE_010("FE-010", "호출 URL 미해석"),
    FE_011("FE-011", "처리 Controller 없음(미구현 후보)"),
    FE_012("FE-012", "처리 Controller 후보 다수"),
    FE_020("FE-020", "공통 래퍼 함수 후보 발견"),
    FE_030("FE-030", "Controller 반환 뷰 미해석"),
    FE_031("FE-031", "지원하지 않는 핸들러 매핑 방식"),
    FE_040("FE-040", "식별 속성 없는 입력·버튼 요소"),
    FE_050("FE-050", "React 추출 실행기 오류"),
    FE_060("FE-060", "확정 결정의 대상이 이번 RUN에 없음"),
    // code analysis agent (step2_code_analysis_agent_design_plan 12.1)
    AI_001("AI-001", "sLLM 연결 실패/시간 초과"),
    AI_002("AI-002", "JSON Schema 불일치·출력 잘림"),
    AI_003("AI-003", "그라운딩 토큰 예산 초과"),
    AI_004("AI-004", "근거 ID 없음·무효"),
    AI_005("AI-005", "그라운딩에 없는 식별자 언급(환각 의심)"),
    AI_006("AI-006", "sLLM 엔진 요청 오류·모델 없음·설정 오류"),
    // human-in-the-loop process editor (step3_human_loop_design_plan 12.1)
    HITL_001("HITL-001", "확정 검증 실패"),
    HITL_002("HITL-002", "편집 잠금 없음 또는 다른 사용자가 보유"),
    HITL_003("HITL-003", "동시 저장 충돌(LOCK_VERSION 불일치)"),
    HITL_004("HITL-004", "기준 RAW 변경(재기준화 필요)"),
    HITL_005("HITL-005", "경고 미확인"),
    HITL_006("HITL-006", "임시저장본이 이미 있음"),
    HITL_007("HITL-007", "확정본 변경 시도"),
    HITL_008("HITL-008", "대상 RUN 미완료 또는 흐름 없음"),
    // test generation agent (step4_gen_agent_design_plan 16.1)
    TGEN_001("TGEN-001", "명세 검증 실패"),
    TGEN_002("TGEN-002", "대상 확정 흐름·시나리오·TC 없음"),
    TGEN_003("TGEN-003", "동시 편집 충돌(LOCK_VERSION 불일치)"),
    TGEN_004("TGEN-004", "SQL 안전 검사 위반"),
    TGEN_005("TGEN-005", "경고 미확인"),
    TGEN_006("TGEN-006", "다른 생성 작업 실행 중"),
    TGEN_007("TGEN-007", "상태 위반"),
    TGEN_008("TGEN-008", "업무명 코드 규칙 형식 오류"),
    TGEN_009("TGEN-009", "LLM 사용 불가 + 규칙 모드 금지"),
    WORK_001("WORK-001", "대상 DB 미설정"),
    WORK_002("WORK-002", "탐색 경로가 허용 범위 밖"),
    WORK_003("WORK-003", "대상 DB SQL 실행 실패"),
    EXEC_001("EXEC-001", "실행 대상 TC 없음"),
    EXEC_002("EXEC-002", "테스트 환경 사용 불가"),
    EXEC_003("EXEC-003", "실행 작업 상태 위반"),
    EXEC_004("EXEC-004", "증빙 파일 오류"),
    DEF_001("DEF-001", "결함 상태 전이 불가"),
    DEF_002("DEF-002", "결함 필수 입력 누락"),
    DEF_005("DEF-005", "결함 동시 수정 충돌"),
    ONT_001("ONT-001", "온톨로지 확정·승인 기능 꺼짐"),
    ONT_002("ONT-002", "온톨로지 액션의 실행 전 조건 불충족"),
    ONT_003("ONT-003", "본인 요청의 자기 승인 불가");

    private final String code;
    private final String description;

    ErrorCode(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String code() {
        return code;
    }

    public String description() {
        return description;
    }
}
