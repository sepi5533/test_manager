-- 재실행 순위와 전체 회귀 권고를 시나리오 위험도 대신 최종 리스크로 판단한다 (설계 07 D7-5, 확정 2026-12-27)
-- 비교하는 값이 코드에 있어 이전 버전으로 되돌릴 수 없다. 그래서 BASE_VERSION을 비워 둔다
UPDATE ONT_RULE_VERSION SET STATUS = 'RETIRED' WHERE RULE_ID IN ('POL-REG-01', 'POL-REG-02') AND STATUS = 'ACTIVE';
INSERT INTO ONT_RULE_VERSION (RULE_ID, VERSION, LAYER, DEFINITION_JSON, STATUS, CHANGE_REASON, PROPOSED_BY, ACTIVATED_AT) VALUES ('POL-REG-01', '2.0.0', 'POL', '{"name":"재실행 순위: 영향 등급, 최종 리스크, 미종료 결함 또는 최근 공식 결과 FAIL, 신뢰도, TC 우선순위, 최근 90일 실패 수","domain":"REGRESSION","implementedBy":"OntologyQueryService CQ-07"}', 'ACTIVE', '최종 리스크로 전환 (D7-5)', 'migration', SYSTIMESTAMP);
INSERT INTO ONT_RULE_VERSION (RULE_ID, VERSION, LAYER, DEFINITION_JSON, STATUS, CHANGE_REASON, PROPOSED_BY, ACTIVATED_AT) VALUES ('POL-REG-02', '2.0.0', 'POL', '{"name":"전체 회귀 권고: 대량 변경, 바뀐 메서드가 허브, 최종 리스크 H 흐름의 판단 불가 중 하나","domain":"REGRESSION","implementedBy":"OntologyQueryService.regression"}', 'ACTIVE', '최종 리스크로 전환 (D7-5)', 'migration', SYSTIMESTAMP);
COMMENT ON COLUMN ONT_RETEST_ITEM.RISK_LEVEL IS '최종 리스크 (산정하지 않은 회차와 V48 이전 목록은 시나리오 위험도)';
COMMIT;
