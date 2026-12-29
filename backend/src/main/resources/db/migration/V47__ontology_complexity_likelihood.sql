-- 발생 가능성을 기능 복잡도 점수로 정한다 (설계 07 POL-RSK-02 2.0.0, 리스크기준표_검증거래목록.xlsx의 기능 복잡도 가중치)
-- 지난 회차의 행은 새 열이 NULL로 남고, 그 회차를 다시 산정할 때 채운다
ALTER TABLE TB_FLOW_RISK ADD (
    METHOD_CNT       NUMBER(9),
    SQL_COMPLEXITY   NUMBER(9),
    SQL_CNT          NUMBER(9),
    WRITE_TABLE_CNT  NUMBER(9),
    COMPLEXITY_SCORE NUMBER(4,1)
);
ALTER TABLE TB_FLOW_RISK ADD CONSTRAINT CK_FLOW_RISK_SCORE CHECK (COMPLEXITY_SCORE BETWEEN 0 AND 100);
COMMENT ON COLUMN TB_FLOW_RISK.METHOD_CNT IS '이 흐름의 메서드 수 (여러 흐름이 함께 쓰는 것 제외)';
COMMENT ON COLUMN TB_FLOW_RISK.SQL_COMPLEXITY IS '가장 복잡한 SQL 하나의 조인, 서브쿼리, 조건(CASE), 함수 수의 합';
COMMENT ON COLUMN TB_FLOW_RISK.SQL_CNT IS '이 흐름이 실행하는 SQL 수 (여러 흐름이 함께 쓰는 것 제외)';
COMMENT ON COLUMN TB_FLOW_RISK.WRITE_TABLE_CNT IS '그 SQL이 등록·수정·삭제하는 테이블 수';
COMMENT ON COLUMN TB_FLOW_RISK.COMPLEXITY_SCORE IS '기능 복잡도 점수 0~100 (POL-RSK-02, NULL이면 1.0.0 기준으로 산정한 행)';
COMMENT ON COLUMN TB_FLOW_RISK.LIKELIHOOD IS '발생 가능성 (H 높음 / M 보통 / L 낮음, POL-RSK-02)';

-- 1.0.0은 신호의 개수를 세는 방식이라 지금 코드로 되돌릴 수 없다. 그래서 BASE_VERSION을 비워 둔다
UPDATE ONT_RULE_VERSION SET STATUS = 'RETIRED' WHERE RULE_ID = 'POL-RSK-02' AND STATUS = 'ACTIVE';
INSERT INTO ONT_RULE_VERSION (RULE_ID, VERSION, LAYER, DEFINITION_JSON, STATUS, CHANGE_REASON, PROPOSED_BY, ACTIVATED_AT) VALUES ('POL-RSK-02', '2.0.0', 'POL', '{"name":"발생 가능성 기준: 미종료 결함이나 최근 공식 결과 FAIL이 있으면 높음, 없으면 기능 복잡도 점수","domain":"RISK","implementedBy":"FlowRisk, SqlComplexity","business":true,"sharedFlows":20,"high":60,"medium":30,"items":{"branches":{"from":[10,20,40],"weight":25},"methods":{"from":[10,16,25],"weight":15},"sqlComplexity":{"from":[10,16,25],"weight":15},"sqls":{"from":[2,5,10],"weight":15},"writeTables":{"from":[1,2,4],"weight":20},"gaps":{"from":[1,2,3],"weight":10}}}', 'ACTIVE', '거래 27건 평가 뒤 발생 가능성을 기능 복잡도로 정함 (2026-12-29)', 'migration', SYSTIMESTAMP);
COMMIT;
