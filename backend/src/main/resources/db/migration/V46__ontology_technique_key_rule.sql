-- 테스트 설계 기법의 키에 시스템 코드를 넣는다. 개체는 한 시스템에 속하는데 키(technique:*:BVA)를 모든 시스템이 함께 써서, 두 번째 시스템의 적재가 항상 실패했다
-- 이미 적재한 개체는 ID를 그대로 두고 키만 바꾼다: 이력과 관계가 이어진다
UPDATE ONT_DECISION d SET d.TARGET_KEY_HASH = (SELECT STANDARD_HASH('technique:' || e.SYSTEM_CODE || SUBSTR(e.ENTITY_KEY, INSTR(e.ENTITY_KEY, ':', 1, 2)), 'SHA256')
                                                 FROM ONT_ENTITY e WHERE e.KEY_HASH = d.TARGET_KEY_HASH)
 WHERE d.TARGET_KEY_HASH IN (SELECT KEY_HASH FROM ONT_ENTITY WHERE CLASS_NAME = 'TestTechnique' AND ENTITY_KEY LIKE 'technique:*:%');
UPDATE ONT_DECISION SET RELATION_HASH = STANDARD_HASH(RAWTOHEX(SOURCE_KEY_HASH) || '|' || REL_NAME || '|' || RAWTOHEX(TARGET_KEY_HASH) || '|' || QUALIFIER, 'SHA256')
 WHERE RELATION_HASH <> STANDARD_HASH(RAWTOHEX(SOURCE_KEY_HASH) || '|' || REL_NAME || '|' || RAWTOHEX(TARGET_KEY_HASH) || '|' || QUALIFIER, 'SHA256');
UPDATE ONT_ENTITY SET ENTITY_KEY = 'technique:' || SYSTEM_CODE || SUBSTR(ENTITY_KEY, INSTR(ENTITY_KEY, ':', 1, 2)),
       KEY_HASH = STANDARD_HASH('technique:' || SYSTEM_CODE || SUBSTR(ENTITY_KEY, INSTR(ENTITY_KEY, ':', 1, 2)), 'SHA256')
 WHERE CLASS_NAME = 'TestTechnique' AND ENTITY_KEY LIKE 'technique:*:%';

-- V43에서 구현했지만 등록하지 않은 규칙 (scripts/check.sh의 정의 검사로 확인)
INSERT INTO ONT_RULE_VERSION (RULE_ID, VERSION, LAYER, DEFINITION_JSON, STATUS, CHANGE_REASON, PROPOSED_BY, ACTIVATED_AT) VALUES ('INF-TC-13', '1.0.0', 'INF', '{"name":"업무 규칙의 조건을 만족하는 입력을 가진 TC가 없음","domain":"TESTCASE","implementedBy":"OntologyTraceService"}', 'ACTIVE', '구현된 규칙 등록', 'migration', SYSTIMESTAMP);
COMMIT;
