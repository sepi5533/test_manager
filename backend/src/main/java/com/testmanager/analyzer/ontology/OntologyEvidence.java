package com.testmanager.analyzer.ontology;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

/**
 * Evidence of the relations (docs/ontology 06, 6장): where in the sources a relation was seen, the hash of what was read, and the rule version
 * when a rule made it. One row when first observed and one each time it changes; a line that only moved is not a change, unless the relation has a place of its own (a screen call).
 */
final class OntologyEvidence {

    static final String MISSING = "SELECT COUNT(*) FROM ONT_STG_LINK s JOIN ONT_RELATION r ON r.SOURCE_ID = s.SOURCE_ID AND r.REL_NAME = s.REL_NAME AND r.TARGET_ID = s.TARGET_ID AND r.QUALIFIER = s.QUALIFIER"
            + " WHERE NOT EXISTS (SELECT 1 FROM ONT_EVIDENCE e WHERE e.RELATION_ID = r.RELATION_ID)";

    private OntologyEvidence() {
    }

    /** For the relations just loaded (ONT_STG_LINK; :sys, :snap, :be, :fe): the number of rows written. */
    static int record(NamedParameterJdbcTemplate jdbc, MapSqlParameterSource p) {
        jdbc.update("DELETE FROM ONT_EVIDENCE WHERE SNAPSHOT_ID = :snap", p); // the same pair loaded again
        return jdbc.update("""
                INSERT INTO ONT_EVIDENCE (RELATION_ID, SNAPSHOT_ID, RUN_ID, SOURCE_TYPE, SOURCE_NAME, FILE_PATH, LINE_NO, CONTENT_HASH, RULE_ID, RULE_VERSION)
                WITH x AS (SELECT /*+ MATERIALIZE */ e.ENTITY_ID, e.CLASS_NAME, e.KEY_HASH, j.FILE_PATH, j.LINE_NO, COALESCE(j.BODY, j.NORM, j.CONTENT) AS HASH, j.RULE_ID, j.RULE_VERSION, j.GAP_TYPE,
                                  CASE WHEN e.CLASS_NAME = 'UiElement' THEN STANDARD_HASH('screen' || SUBSTR(e.ENTITY_KEY, 8, INSTR(e.ENTITY_KEY, '|') - 8), 'SHA256') END AS SCREEN_HASH,
                                  CASE WHEN e.CLASS_NAME IN ('ChangeSet', 'ChangeItem', 'ImpactFinding') THEN TO_NUMBER(REGEXP_SUBSTR(e.ENTITY_KEY, '^[a-z]+:[^:]*:[0-9]+-([0-9]+)', 1, 1, NULL, 1)) END AS RUN_ID
                             FROM ONT_ENTITY e OUTER APPLY JSON_TABLE(e.PROPS_JSON, '$' COLUMNS (FILE_PATH VARCHAR2(1000 CHAR) PATH '$.filePath', LINE_NO NUMBER PATH '$.line', BODY VARCHAR2(64) PATH '$.bodyHash',
                                  NORM VARCHAR2(64) PATH '$.normHash', CONTENT VARCHAR2(64) PATH '$.contentHash', RULE_ID VARCHAR2(20) PATH '$.ruleId', RULE_VERSION VARCHAR2(20) PATH '$.ruleVersion',
                                  GAP_TYPE VARCHAR2(30) PATH '$.gapType')) j
                            WHERE e.SYSTEM_CODE = :sys),
                     y AS (SELECT /*+ MATERIALIZE */ x.ENTITY_ID, x.CLASS_NAME, NVL(x.FILE_PATH, s.FILE_PATH) AS FILE_PATH, x.LINE_NO, NVL(x.HASH, s.HASH) AS HASH, x.RULE_ID, x.RULE_VERSION, x.GAP_TYPE, x.RUN_ID
                             FROM x LEFT JOIN x s ON s.KEY_HASH = x.SCREEN_HASH),
                     n AS (SELECT r.RELATION_ID, l.SOURCE_TYPE, l.EVIDENCE AS SOURCE_NAME, COALESCE(JSON_VALUE(l.PROPS_JSON, '$.filePath' RETURNING VARCHAR2(1000 CHAR)), a.FILE_PATH, b.FILE_PATH) AS FILE_PATH, NVL2(a.FILE_PATH, a.HASH, b.HASH) AS HASH,
                                  NVL(JSON_VALUE(l.PROPS_JSON, '$.line' RETURNING NUMBER), NVL2(a.FILE_PATH, a.LINE_NO, b.LINE_NO)) AS LINE_NO, NVL2(JSON_VALUE(l.PROPS_JSON, '$.filePath'), 1, 0) AS PLACED,
                                  CASE WHEN l.SOURCE_TYPE = 'TEST_ASSET' OR l.REL_NAME = 'hasModule' THEN NULL WHEN a.RUN_ID IS NOT NULL THEN a.RUN_ID
                                       WHEN a.CLASS_NAME IN ('Menu', 'Screen', 'UiElement') OR a.GAP_TYPE = 'API_UNMATCHED' THEN :fe ELSE :be END AS RUN_ID,
                                  CASE WHEN l.EVIDENCE LIKE 'INF-%' THEN l.EVIDENCE ELSE NVL(a.RULE_ID, b.RULE_ID) END AS RULE_ID,
                                  CASE WHEN l.EVIDENCE LIKE 'INF-%' THEN v.VERSION ELSE NVL(a.RULE_VERSION, b.RULE_VERSION) END AS RULE_VERSION
                             FROM ONT_STG_LINK l JOIN ONT_RELATION r ON r.SOURCE_ID = l.SOURCE_ID AND r.REL_NAME = l.REL_NAME AND r.TARGET_ID = l.TARGET_ID AND r.QUALIFIER = l.QUALIFIER
                             JOIN y a ON a.ENTITY_ID = l.SOURCE_ID JOIN y b ON b.ENTITY_ID = l.TARGET_ID LEFT JOIN ONT_RULE_VERSION v ON v.RULE_ID = l.EVIDENCE AND v.STATUS = 'ACTIVE'),
                     o AS (SELECT * FROM (SELECT e.*, ROW_NUMBER() OVER (PARTITION BY e.RELATION_ID ORDER BY e.SNAPSHOT_ID DESC) AS NO FROM ONT_EVIDENCE e) WHERE NO = 1)
                SELECT n.RELATION_ID, :snap, n.RUN_ID, n.SOURCE_TYPE, n.SOURCE_NAME, n.FILE_PATH, n.LINE_NO, n.HASH, n.RULE_ID, n.RULE_VERSION
                  FROM n LEFT JOIN o ON o.RELATION_ID = n.RELATION_ID
                 WHERE o.RELATION_ID IS NULL OR o.SOURCE_TYPE <> n.SOURCE_TYPE OR o.SOURCE_NAME <> n.SOURCE_NAME OR DECODE(o.FILE_PATH, n.FILE_PATH, 0, 1) = 1 OR DECODE(o.CONTENT_HASH, n.HASH, 0, 1) = 1 OR n.PLACED = 1 AND DECODE(o.LINE_NO, n.LINE_NO, 0, 1) = 1
                    OR DECODE(o.RULE_ID, n.RULE_ID, 0, 1) = 1 OR DECODE(o.RULE_VERSION, n.RULE_VERSION, 0, 1) = 1""", p);
    }
}
