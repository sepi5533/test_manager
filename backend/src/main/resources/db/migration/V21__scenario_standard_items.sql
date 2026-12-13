-- Standard header items of the test standard guide (chapter 3·4), review / approval, data preparation,
-- verification scope and the requirement list used by the traceability matrix.
--
-- HEADER_JSON (scenario): reqId, bizAreaName, menuPath, screenPath, testType, riskLevel, extSystems,
--   precondition, remark, coreTables, sideTables, businessSteps — generated from the flow facts; a value the
--   person changed is kept on regeneration (ORIGIN_JSON.header holds the generated values).
-- HEADER_JSON (case): reqId, testCategory, extSystems.
-- DATA_PREP_JSON (case): how the executor prepares the target data before the steps run
--   ({mode: PICK_EXISTING | PICK_PROCESSED | NONE, table, sql, map:{inputPath: column}, note}).

ALTER TABLE TEST_SCENARIO_MASTER ADD (
    HEADER_JSON         JSON,
    REVIEW_STATUS       VARCHAR2(10)        DEFAULT 'NONE' NOT NULL,
    REVIEW_REQ_BY       VARCHAR2(100 CHAR),
    REVIEW_REQ_AT       TIMESTAMP,
    REVIEWER_ID         VARCHAR2(100 CHAR),
    REVIEWED_AT         TIMESTAMP,
    REVIEW_COMMENT      VARCHAR2(2000 CHAR),
    CONSTRAINT CK_TS_REVIEW CHECK (REVIEW_STATUS IN ('NONE', 'REQUESTED', 'APPROVED', 'REJECTED'))
);
COMMENT ON COLUMN TEST_SCENARIO_MASTER.HEADER_JSON IS '표준 머리 항목 (요구사항 ID·업무 영역·메뉴·테스트 유형·위험도·연계 시스템·사전 조건·비고·검증 범위)';
COMMENT ON COLUMN TEST_SCENARIO_MASTER.REVIEW_STATUS IS '검토 상태 NONE/REQUESTED/APPROVED/REJECTED (작성 → 검토 → 승인)';

ALTER TABLE TEST_CASE_SPEC ADD (
    HEADER_JSON         JSON,
    DATA_PREP_JSON      JSON
);
COMMENT ON COLUMN TEST_CASE_SPEC.HEADER_JSON IS 'TC 머리 항목 (요구사항 ID·테스트 분류·연계 시스템)';
COMMENT ON COLUMN TEST_CASE_SPEC.DATA_PREP_JSON IS '실행 전 대상 데이터 준비 (기존 행 선택 SQL과 입력 경로 매핑)';

-- side-effect verification (common attachment, approval ...) is recorded as WARN / SKIP, never fails the TC
ALTER TABLE TB_TEST_EXEC_QUERY DROP CONSTRAINT CK_TXQ_STATUS;
ALTER TABLE TB_TEST_EXEC_QUERY ADD CONSTRAINT CK_TXQ_STATUS CHECK (STATUS IN ('PASS', 'FAIL', 'BLOCK', 'WARN', 'SKIP'));

-- requirement list (CSV upload) for the requirement ID item and the traceability matrix
CREATE TABLE TB_TEST_REQUIREMENT (
    PROJECT_CODE        VARCHAR2(50 CHAR)   NOT NULL,
    REQ_ID              VARCHAR2(100 CHAR)  NOT NULL,
    REQ_NAME            VARCHAR2(500 CHAR)  NOT NULL,
    BIZ_AREA            VARCHAR2(200 CHAR),
    REQ_DESC            VARCHAR2(4000 CHAR),
    PRIORITY            VARCHAR2(10),
    MATCH_PATTERN       VARCHAR2(1000 CHAR),
    SOURCE_REF          VARCHAR2(500 CHAR),
    REG_ID              VARCHAR2(100 CHAR)  NOT NULL,
    REG_DT              TIMESTAMP           DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT PK_TEST_REQUIREMENT PRIMARY KEY (PROJECT_CODE, REQ_ID)
);
COMMENT ON TABLE TB_TEST_REQUIREMENT IS '요구사항 목록 (CSV 등록). 시나리오 HEADER_JSON.reqId 와 추적성 매트릭스의 기준';
COMMENT ON COLUMN TB_TEST_REQUIREMENT.MATCH_PATTERN IS '자동 연결 규칙: URL·메뉴 ID·시나리오명에 포함되는 문자열 (| 로 여러 개)';
