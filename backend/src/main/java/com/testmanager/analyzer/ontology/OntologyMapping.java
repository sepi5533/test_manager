package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.List;

/**
 * Mapping contract (docs/ontology 08, 3장) as SQL over the analysis tables. Binds: :sys system code, :db code of its DB, :be / :fe the RUN pair, :owner the
 * default schema of the target DB. An entity query returns K (key), N (name), P (properties JSON); a relation query returns SK, TK
 * (keys of the ends), Q (qualifier), C (confidence), ST (assertion status), P. Rows with the same key are merged by the loader.
 */
final class OntologyMapping {

    /** count: a query whose result must equal the number of entities (one row, one entity); null when rows are merged or split. */
    record EntityMap(String cls, String sql, String count) {
    }

    record RelationMap(String name, String sourceType, String evidence, String sql) {
    }

    private OntologyMapping() {
    }

    /** Qualifier of implementsMethod as declared in the source; '-' is a pair guessed from the signature. */
    static final String OVERRIDE = "OVERRIDE";
    /** Qualifier of a verifiesFlow found over a former key; the analysis itself does not see it. */
    static final String ALIAS = "ALIAS";
    private static final String NO_INHERITANCE = "NOT EXISTS (SELECT 1 FROM TB_TYPE_REL i WHERE i.RUN_ID = :be)";

    // ------------------------------------------------------------------ keys (docs/ontology 03, 4장)

    private static String key(String prefix, String expr) {
        return "'" + prefix + ":' || :sys || ':' || " + expr;
    }

    private static String global(String prefix, String expr) {
        return "'" + prefix + ":*:' || " + expr;
    }

    private static final String METHOD = key("method", "m.METHOD_KEY");
    static final String FLOW = key("flow", "f.FLOW_KEY");
    private static final String SQL = key("sql", "s.SQL_KEY");
    private static final String SCREEN = key("screen", "s.SCREEN_KEY");
    private static final String ELEMENT = key("element", "s.SCREEN_KEY || '|' || e.ELEMENT_KEY");
    static final String CHANGESET = key("changeset", "TO_CHAR(c.BASE_RUN_ID) || '-' || TO_CHAR(c.RUN_ID)");
    static final String CHANGE = key("change",
            "TO_CHAR(c.BASE_RUN_ID) || '-' || TO_CHAR(c.RUN_ID) || '|' || c.DOMAIN || '|' || c.OBJ_TYPE || '|' || c.CHANGE_TYPE || '|' || c.OBJ_KEY");
    private static final String FINDING = key("finding",
            "TO_CHAR(i.BASE_RUN_ID) || '-' || TO_CHAR(i.RUN_ID) || '|' || i.DOMAIN || '|' || i.OBJ_TYPE || '|' || i.OBJ_KEY");

    private static final String RULE = key("rule", "f.FLOW_KEY || '|' || b.PARAM_PATH || '|' || b.OP || '|' || b.RULE_VALUE");
    private static final String CODE = key("code", "b.CODE_GROUP || '|' || b.RULE_VALUE");
    /** Rules of the RUN with their flow; the marks of flows with too many conditions are gaps. */
    private static final String RULES = "TB_BUSINESS_RULE b JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = b.FLOW_ID WHERE b.RUN_ID = :be AND b.RULE_KIND <> 'LIMIT'";
    /** Inputs that only order or page a list (docs/ontology 02): tested once for a common part, not in every flow. */
    private static final String LIST_OPTION = "CASE WHEN REGEXP_LIKE(b.PARAM_PATH, '(^|[.])(sort|order|direction|page|searchtype$|size$|rows$|limit$|offset$)[A-Za-z]*$', 'i') THEN 'true' ELSE 'false' END";

    /** Methods that start a process, one row per URL: METHOD_ID, METHOD_KEY, ENTRY_KEY, ENTRY_NAME, URL. */
    private static final String ENTRIES = """
            (SELECT m.METHOD_ID, m.METHOD_KEY, m.ENTRY_TYPE, m.HTTP_METHOD, u.URL,
                    'entry:' || :sys || ':' || CASE WHEN u.URL IS NULL THEN m.ENTRY_TYPE || ' ' || m.METHOD_KEY
                                                    ELSE NVL(m.HTTP_METHOD, 'ANY') || ' ' || u.URL END AS ENTRY_KEY,
                    CASE WHEN u.URL IS NULL THEN m.ENTRY_TYPE || ' ' || m.METHOD_NAME ELSE NVL(m.HTTP_METHOD, 'ANY') || ' ' || u.URL END AS ENTRY_NAME
               FROM TB_SRC_METHOD m
              CROSS APPLY (SELECT TRIM(REGEXP_SUBSTR(CASE WHEN m.ENTRY_TYPE = 'REST' THEN m.URL_PATH END, '[^,]+', 1, LEVEL)) AS URL FROM DUAL
                          CONNECT BY LEVEL <= NVL(REGEXP_COUNT(CASE WHEN m.ENTRY_TYPE = 'REST' THEN m.URL_PATH END, ','), 0) + 1) u
              WHERE m.RUN_ID = :be AND m.ENTRY_TYPE IS NOT NULL)""";

    /** Table names as the SQL writes them: RAW_NAME, OWNER, TABLE_NAME, TABLE_KEY, IN_DICT. */
    private static final String TABLES = """
            (SELECT n.RAW_NAME, n.BARE AS TABLE_NAME, NVL(n.OWNER, NVL(d.OWNER_NAME, :owner)) AS OWNER, NVL2(d.TABLE_NAME, 'Y', 'N') AS IN_DICT,
                    'table:' || :db || ':' || NVL(n.OWNER, NVL(d.OWNER_NAME, :owner)) || '.' || n.BARE AS TABLE_KEY,
                    'column:' || :db || ':' || NVL(n.OWNER, NVL(d.OWNER_NAME, :owner)) || '.' || n.BARE || '.' AS COLUMN_PREFIX
               FROM (SELECT t AS RAW_NAME, REGEXP_SUBSTR(t, '[^.]+$') AS BARE, REGEXP_SUBSTR(t, '^([^.]+)\\.', 1, 1, NULL, 1) AS OWNER
                       FROM (SELECT TABLE_NAME AS t FROM TB_SQL_TABLE_USE WHERE RUN_ID = :be
                             UNION SELECT TABLE_NAME FROM TB_SQL_COLUMN_USE WHERE RUN_ID = :be AND TABLE_NAME <> '?')) n
               LEFT JOIN (SELECT TABLE_NAME, MIN(OWNER_NAME) AS OWNER_NAME FROM TB_DB_COLUMN_META WHERE PROJECT_CODE = :sys GROUP BY TABLE_NAME) d
                 ON d.TABLE_NAME = n.BARE)""";

    /** Types of the project: with fields, with methods, or used by a member (an enum). A changed type nothing uses is not among them. */
    private static final String TYPES = """
            (SELECT TYPE_FQN AS T FROM TB_TYPE_FIELD WHERE RUN_ID = :be
             UNION SELECT CLASS_FQN FROM TB_SRC_METHOD WHERE RUN_ID = :be
             UNION SELECT TARGET_TYPE FROM TB_MEMBER_REF WHERE RUN_ID = :be)""";

    /** Changes and findings of both RUNs of the pair; differences that come from the analyzer itself are left out. */
    private static final String CHANGES = "(SELECT * FROM TB_CHG_ITEM WHERE RUN_ID IN (:be, :fe) AND CHANGE_ORIGIN = 'SOURCE')";
    private static final String FINDINGS = "(SELECT * FROM TB_IMPACT_ITEM WHERE RUN_ID IN (:be, :fe) AND BASE_RUN_ID IS NOT NULL)";

    /** Where a screen call (a, its event v) starts: a call through a shared wrapper sits on the wrapper's line, so it is the handler on the screen. */
    private static final String CALL_FILE = "CASE WHEN a.CALL_TYPE = 'WRAPPER' AND v.HANDLER_FILE IS NOT NULL THEN v.HANDLER_FILE ELSE a.FILE_PATH END";
    private static final String CALL_LINE = "CASE WHEN a.CALL_TYPE = 'WRAPPER' AND v.HANDLER_FILE IS NOT NULL THEN v.HANDLER_LINE ELSE a.LINE_NO END";

    /**
     * What the analyzer could not tell (docs/ontology 06, 7장): GAP_TYPE, TK target key, DISC, N, P. An unresolved call counts only when a
     * method of the project has its name and number of arguments; any other one cannot hide a call to the project. The reason
     * of a screen call tells an address the analyzer could not read (URL_UNREAD, or URL_PARTIAL when no backend address begins like it) from one the backend lacks (URL_MISSING).
     */
    private static final String GAPS = """
            (SELECT 'CALL_UNRESOLVED' AS GAP_TYPE, %s AS TK, c.CALLEE_NAME || '/' || c.ARG_COUNT AS DISC, c.CALLEE_NAME || '/' || c.ARG_COUNT AS N,
                    JSON_OBJECT('gapType' VALUE 'CALL_UNRESOLVED', 'reason' VALUE SUBSTR(MIN(c.UNRESOLVED_REASON), 1, 300), 'line' VALUE MIN(c.LINE_NO),
                                'count' VALUE COUNT(*) ABSENT ON NULL) AS P
               FROM TB_METHOD_CALL c JOIN TB_SRC_METHOD m ON m.METHOD_ID = c.CALLER_METHOD_ID
              WHERE c.RUN_ID = :be AND c.RESOLVE_STATUS = 'UNRESOLVED'
                AND EXISTS (SELECT 1 FROM TB_SRC_METHOD x WHERE x.RUN_ID = :be AND x.METHOD_NAME = c.CALLEE_NAME AND x.PARAM_COUNT = c.ARG_COUNT)
              GROUP BY m.METHOD_KEY, c.CALLEE_NAME, c.ARG_COUNT
             UNION ALL
             SELECT g.GAP_TYPE, g.TK, '-', g.N, JSON_OBJECT('gapType' VALUE g.GAP_TYPE, 'reason' VALUE g.REASON, 'columns' VALUE g.COLS ABSENT ON NULL)
               FROM (SELECT CASE WHEN s.HAS_DOLLAR_YN = 'Y' THEN 'SQL_DYNAMIC' ELSE 'SQL_PARSE' END AS GAP_TYPE, %s AS TK, s.SQL_KEY AS N,
                            CASE WHEN t.SQL_STMT_ID IS NULL THEN '테이블을 알 수 없음' ELSE '소속 테이블을 알 수 없는 컬럼이 있음' END AS REASON,
                            u.COLS
                       FROM TB_SQL_STMT s
                       LEFT JOIN (SELECT DISTINCT SQL_STMT_ID FROM TB_SQL_TABLE_USE WHERE RUN_ID = :be) t ON t.SQL_STMT_ID = s.SQL_STMT_ID
                       LEFT JOIN (SELECT SQL_STMT_ID, LISTAGG(DISTINCT COLUMN_NAME, ' ' ON OVERFLOW TRUNCATE '...') WITHIN GROUP (ORDER BY COLUMN_NAME) AS COLS
                                    FROM (SELECT SQL_STMT_ID, SUBSTR(COLUMN_NAME, 1, 60) AS COLUMN_NAME, DENSE_RANK() OVER (PARTITION BY SQL_STMT_ID ORDER BY COLUMN_NAME) AS NO
                                            FROM TB_SQL_COLUMN_USE WHERE RUN_ID = :be AND RESOLVE_STATUS = 'AMBIGUOUS') WHERE NO <= 30
                                   GROUP BY SQL_STMT_ID) u ON u.SQL_STMT_ID = s.SQL_STMT_ID
                      WHERE s.RUN_ID = :be AND (u.SQL_STMT_ID IS NOT NULL OR t.SQL_STMT_ID IS NULL AND s.HAS_DOLLAR_YN = 'Y')) g
             UNION ALL
             SELECT 'API_UNMATCHED', %s, NVL(s.HTTP_METHOD, 'ANY') || ' ' || s.URL_NORM, NVL(s.HTTP_METHOD, 'ANY') || ' ' || s.URL_NORM,
                    JSON_OBJECT('gapType' VALUE 'API_UNMATCHED', 'reason' VALUE MIN(s.REASON), 'filePath' VALUE MIN(s.F) KEEP (DENSE_RANK FIRST ORDER BY s.NO),
                                'line' VALUE MIN(s.L) KEEP (DENSE_RANK FIRST ORDER BY s.NO), 'count' VALUE COUNT(*),
                                'places' VALUE CASE WHEN MAX(s.NO) > 1 THEN SUBSTR(LISTAGG(DISTINCT CASE WHEN s.NO <= 5 THEN s.F || ':' || s.L END, ' ' ON OVERFLOW TRUNCATE '...')
                                                                                   WITHIN GROUP (ORDER BY CASE WHEN s.NO <= 5 THEN s.F || ':' || s.L END), 1, 1000) END ABSENT ON NULL)
               FROM (SELECT c.*, DENSE_RANK() OVER (PARTITION BY c.SCREEN_KEY, c.HTTP_METHOD, c.URL_NORM ORDER BY c.F, c.L) AS NO
                       FROM (SELECT n.SCREEN_KEY, a.HTTP_METHOD, a.URL_NORM,
                                    CASE WHEN a.URL_NORM IS NULL THEN 'URL_UNREAD'
                                         WHEN a.MATCH_STATUS = 'UNRESOLVED' OR REGEXP_LIKE(a.URL_NORM, '[^/]\\{\\*\\}/') OR u.SEG IS NULL THEN 'URL_PARTIAL'
                                         ELSE 'URL_MISSING' END AS REASON,
                                    %s AS F,
                                    %s AS L
                               FROM TB_FE_API_CALL a JOIN TB_FE_SCREEN n ON n.SCREEN_ID = a.SCREEN_ID
                               LEFT JOIN TB_FE_EVENT v ON v.EVENT_ID = a.EVENT_ID
                               LEFT JOIN (SELECT DISTINCT REGEXP_SUBSTR(URL_PATH, '^/[^/]+') AS SEG FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :be) u ON u.SEG = REGEXP_SUBSTR(a.URL_NORM, '^/[^/]+')
                              WHERE a.RUN_ID = :fe AND a.MATCH_STATUS IN ('UNRESOLVED', 'NO_HANDLER')) c) s
              GROUP BY s.SCREEN_KEY, s.HTTP_METHOD, s.URL_NORM
             UNION ALL
             SELECT 'FLOW_TRUNCATED', %s, '-', NVL(f.HTTP_METHOD, f.ENTRY_TYPE) || ' ' || f.URL_PATH,
                    JSON_OBJECT('gapType' VALUE 'FLOW_TRUNCATED', 'reason' VALUE '흐름이 단계 제한에서 잘림 (' || f.STEP_COUNT || '단계)' ABSENT ON NULL)
               FROM TB_ANALYSIS_FLOW f WHERE f.RUN_ID = :be AND f.TRUNCATED_YN = 'Y'
             UNION ALL
             SELECT 'RULE_LIMIT', %s, '-', NVL(f.HTTP_METHOD, f.ENTRY_TYPE) || ' ' || f.URL_PATH, JSON_OBJECT('gapType' VALUE 'RULE_LIMIT', 'reason' VALUE '조건이 많아 업무 규칙을 일부만 읽음')
               FROM TB_BUSINESS_RULE b JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = b.FLOW_ID WHERE b.RUN_ID = :be AND b.RULE_KIND = 'LIMIT'
             UNION ALL
             SELECT 'DB_META_MISSING', t.TABLE_KEY, '-', t.TABLE_NAME,
                    JSON_OBJECT('gapType' VALUE 'DB_META_MISSING', 'reason' VALUE '대상 DB 딕셔너리에 없는 테이블')
               FROM %s t WHERE t.IN_DICT = 'N')""".formatted(METHOD, SQL, SCREEN, CALL_FILE, CALL_LINE, FLOW, FLOW, TABLES);

    private static final String GAP = key("gap", "g.GAP_TYPE || '|' || g.TK || '|' || g.DISC");

    private static String yn(String name, String col) {
        return "'" + name + "' VALUE DECODE(" + col + ", 'Y', 'true', 'N', 'false') FORMAT JSON";
    }

    // ------------------------------------------------------------------ entities

    static List<EntityMap> entities() {
        List<EntityMap> l = new ArrayList<>();
        l.add(new EntityMap("System", "SELECT 'system:' || x.SYSTEM_CODE AS K, x.SYSTEM_NAME AS N, JSON_OBJECT('type' VALUE x.SYSTEM_TYPE, 'status' VALUE x.STATUS ABSENT ON NULL) AS P"
                + " FROM TB_SYS_SYSTEM x WHERE x.SYSTEM_CODE = :sys", null));
        l.add(new EntityMap("Module", "SELECT " + key("module", "x.MODULE_CODE") + " AS K, x.MODULE_NAME AS N, JSON_OBJECT(" + yn("inScope", "x.IN_SCOPE_YN")
                + " ABSENT ON NULL) AS P FROM TB_SYS_MODULE x WHERE x.SYSTEM_CODE = :sys", "SELECT COUNT(*) FROM TB_SYS_MODULE WHERE SYSTEM_CODE = :sys"));
        l.add(new EntityMap("Menu", "SELECT " + key("menu", "x.MENU_ID") + " AS K, x.MENU_NAME AS N, JSON_OBJECT('entryUrl' VALUE x.ENTRY_URL_NORM, 'path' VALUE "
                + "x.MENU_GROUP_NAME || NVL2(x.MID_MENU_NAME, ' > ' || x.MID_MENU_NAME, NULL), " + yn("used", "x.USE_YN") + " ABSENT ON NULL) AS P FROM TB_FE_MENU x WHERE x.RUN_ID = :fe",
                "SELECT COUNT(*) FROM TB_FE_MENU WHERE RUN_ID = :fe"));
        l.add(new EntityMap("Screen", "SELECT " + SCREEN + " AS K, s.SCREEN_NAME AS N, JSON_OBJECT('tech' VALUE s.TECH_TYPE, 'type' VALUE s.SCREEN_TYPE, 'route' VALUE s.ROUTE_PATH, "
                + yn("common", "s.COMMON_YN") + ", 'filePath' VALUE s.FILE_PATH, 'contentHash' VALUE TRIM(s.CONTENT_HASH) ABSENT ON NULL) AS P FROM TB_FE_SCREEN s WHERE s.RUN_ID = :fe",
                "SELECT COUNT(*) FROM TB_FE_SCREEN WHERE RUN_ID = :fe"));
        // only the elements that call an API, give a parameter, or were changed or affected; one loaded before stays as long as the screen has it
        l.add(new EntityMap("UiElement", "SELECT " + ELEMENT + " AS K, NVL(e.LABEL_TEXT, e.DISPLAY_TEXT) AS N, JSON_OBJECT('type' VALUE e.ELEMENT_TYPE, " + yn("required", "e.REQUIRED_YN")
                + ", 'maxLength' VALUE e.MAX_LENGTH, 'testId' VALUE e.TEST_ID, 'line' VALUE e.LINE_NO ABSENT ON NULL) AS P FROM TB_FE_ELEMENT e JOIN TB_FE_SCREEN s ON s.SCREEN_ID = e.SCREEN_ID WHERE e.RUN_ID = :fe"
                + " AND e.ELEMENT_ID IN (SELECT v.ELEMENT_ID FROM TB_FE_EVENT v JOIN TB_FE_API_CALL a ON a.EVENT_ID = v.EVENT_ID WHERE a.RUN_ID = :fe"
                + " UNION SELECT b.ELEMENT_ID FROM TB_FE_PARAM_BINDING b WHERE b.RUN_ID = :fe"
                + " UNION SELECT c.OBJ_ID FROM TB_CHG_ITEM c WHERE c.RUN_ID = :fe AND c.OBJ_TYPE = 'ELEMENT'"
                + " UNION SELECT i.OBJ_ID FROM TB_IMPACT_ITEM i WHERE i.RUN_ID IN (:be, :fe) AND i.OBJ_TYPE = 'ELEMENT'"
                + " UNION SELECT x.ELEMENT_ID FROM TB_FE_ELEMENT x JOIN TB_FE_SCREEN y ON y.SCREEN_ID = x.SCREEN_ID JOIN ONT_ENTITY o ON o.KEY_HASH = STANDARD_HASH(" + key("element", "y.SCREEN_KEY || '|' || x.ELEMENT_KEY")
                + ", 'SHA256') WHERE x.RUN_ID = :fe)", null));
        l.add(new EntityMap("EntryPoint", "SELECT x.ENTRY_KEY AS K, x.ENTRY_NAME AS N, JSON_OBJECT('type' VALUE DECODE(x.ENTRY_TYPE, 'REST', 'Api', INITCAP(x.ENTRY_TYPE)), "
                + "'httpMethod' VALUE x.HTTP_METHOD, 'url' VALUE x.URL ABSENT ON NULL) AS P FROM " + ENTRIES + " x", null));
        l.add(new EntityMap("Method", "SELECT " + METHOD + " AS K, REGEXP_SUBSTR(m.CLASS_FQN, '[^.]+$') || '.' || m.METHOD_NAME AS N, JSON_OBJECT('stereotype' VALUE m.STEREOTYPE, "
                + yn("abstract", "m.ABSTRACT_YN") + ", 'entry' VALUE CASE WHEN m.ENTRY_TYPE IS NOT NULL THEN TRIM(NVL(m.HTTP_METHOD, m.ENTRY_TYPE) || ' ' || m.URL_PATH) END, "
                + "'argCount' VALUE m.PARAM_COUNT, 'method' VALUE m.METHOD_NAME, 'filePath' VALUE m.FILE_PATH, 'line' VALUE m.BEGIN_LINE, 'bodyHash' VALUE TRIM(m.BODY_HASH) ABSENT ON NULL) AS P"
                + " FROM TB_SRC_METHOD m WHERE m.RUN_ID = :be", "SELECT COUNT(*) FROM TB_SRC_METHOD WHERE RUN_ID = :be"));
        l.add(new EntityMap("JavaType", "SELECT " + key("type", "x.T") + " AS K, REGEXP_SUBSTR(x.T, '[^.]+$') AS N, JSON_OBJECT('kind' VALUE k.CLASS_KIND, 'filePath' VALUE k.FILE_PATH ABSENT ON NULL) AS P FROM "
                + TYPES + " x LEFT JOIN (SELECT CLASS_FQN, MIN(CLASS_KIND) AS CLASS_KIND, MIN(FILE_PATH) AS FILE_PATH FROM TB_SRC_METHOD WHERE RUN_ID = :be GROUP BY CLASS_FQN) k ON k.CLASS_FQN = x.T WHERE x.T IS NOT NULL", null));
        l.add(new EntityMap("SqlStatement", "SELECT " + SQL + " AS K, REGEXP_SUBSTR(s.SQL_KEY, '[^.]+\\.[^.]+$') AS N, JSON_OBJECT('stmtType' VALUE s.STMT_TYPE, " + yn("dynamic", "s.DYNAMIC_YN") + ", "
                + yn("dollar", "s.HAS_DOLLAR_YN") + ", 'filePath' VALUE s.FILE_PATH, 'line' VALUE s.BEGIN_LINE, 'normHash' VALUE TRIM(s.NORM_HASH) ABSENT ON NULL) AS P FROM TB_SQL_STMT s WHERE s.RUN_ID = :be",
                "SELECT COUNT(*) FROM TB_SQL_STMT WHERE RUN_ID = :be"));
        l.add(new EntityMap("DbTable", "SELECT x.TABLE_KEY AS K, x.TABLE_NAME AS N, JSON_OBJECT('owner' VALUE x.OWNER, " + yn("inDictionary", "x.IN_DICT") + ", 'rawName' VALUE x.RAW_NAME ABSENT ON NULL) AS P FROM "
                + TABLES + " x", null));
        l.add(new EntityMap("DbColumn", "SELECT t.COLUMN_PREFIX || c.COLUMN_NAME AS K, t.TABLE_NAME || '.' || c.COLUMN_NAME AS N, JSON_OBJECT('dataType' VALUE c.DATA_TYPE, 'length' VALUE c.DATA_LENGTH, "
                + yn("nullable", "c.NULLABLE") + ", 'pkPosition' VALUE c.PK_POSITION, 'comment' VALUE SUBSTR(c.COMMENTS, 1, 300), 'inDictionary' VALUE 'true' FORMAT JSON ABSENT ON NULL) AS P FROM " + TABLES
                + " t JOIN TB_DB_COLUMN_META c ON c.PROJECT_CODE = :sys AND c.TABLE_NAME = t.TABLE_NAME AND c.OWNER_NAME = t.OWNER"
                + " UNION ALL SELECT DISTINCT t.COLUMN_PREFIX || u.COLUMN_NAME, t.TABLE_NAME || '.' || u.COLUMN_NAME, '{\"inDictionary\":false}' FROM TB_SQL_COLUMN_USE u JOIN " + TABLES
                + " t ON t.RAW_NAME = u.TABLE_NAME WHERE u.RUN_ID = :be AND u.COLUMN_NAME <> '*' AND NOT EXISTS (SELECT 1 FROM TB_DB_COLUMN_META c WHERE c.PROJECT_CODE = :sys"
                + " AND c.TABLE_NAME = t.TABLE_NAME AND c.OWNER_NAME = t.OWNER AND c.COLUMN_NAME = u.COLUMN_NAME)", null));
        l.add(new EntityMap("TransactionFlow", "SELECT " + FLOW + " AS K, NVL(u.FLOW_TITLE, TRIM(NVL(f.HTTP_METHOD, f.ENTRY_TYPE) || ' ' || f.URL_PATH)) AS N, JSON_OBJECT('stepCount' VALUE f.STEP_COUNT, "
                + "'maxDepth' VALUE f.MAX_DEPTH, " + yn("truncated", "f.TRUNCATED_YN") + ", 'flowKeyHash' VALUE TRIM(f.FLOW_KEY_HASH), 'confirmedVersion' VALUE u.VERSION_NO, 'impactProposed' VALUE q.IMPACT_PROPOSED, 'impactReason' VALUE q.IMPACT_REASON ABSENT ON NULL) AS P"
                + " FROM TB_ANALYSIS_FLOW f LEFT JOIN TB_FLOW_RISK q ON q.FLOW_ID = f.FLOW_ID"
                + " LEFT JOIN (SELECT FLOW_KEY_HASH, MAX(VERSION_NO) AS VERSION_NO, MAX(FLOW_TITLE) KEEP (DENSE_RANK LAST ORDER BY VERSION_NO) AS FLOW_TITLE FROM TB_USER_FLOW"
                + " WHERE PROJECT_CODE = :sys AND STATUS = 'CONFIRMED' GROUP BY FLOW_KEY_HASH) u ON u.FLOW_KEY_HASH = f.FLOW_KEY_HASH WHERE f.RUN_ID = :be",
                "SELECT COUNT(*) FROM TB_ANALYSIS_FLOW WHERE RUN_ID = :be"));
        l.add(new EntityMap("BizDomain", "SELECT " + key("biz", "x.BIZ_CODE") + " AS K, MIN(x.BIZ_NAME) AS N, NULL AS P FROM TB_TEST_BIZ_CODE x WHERE x.PROJECT_CODE = :sys AND x.USE_YN = 'Y' GROUP BY x.BIZ_CODE", null));
        l.add(new EntityMap("Requirement", "SELECT " + key("requirement", "x.REQ_ID") + " AS K, x.REQ_NAME AS N, JSON_OBJECT('bizArea' VALUE x.BIZ_AREA, 'priority' VALUE x.PRIORITY ABSENT ON NULL) AS P"
                + " FROM TB_TEST_REQUIREMENT x WHERE x.PROJECT_CODE = :sys", "SELECT COUNT(*) FROM TB_TEST_REQUIREMENT WHERE PROJECT_CODE = :sys"));
        l.add(new EntityMap("BusinessRule", "SELECT " + RULE + " AS K, b.PARAM_PATH || ' ' || b.OP || ' ' || b.RULE_VALUE AS N, JSON_OBJECT('kind' VALUE b.RULE_KIND, 'path' VALUE b.PARAM_PATH, 'op' VALUE b.OP, 'value' VALUE b.RULE_VALUE, "
                + "'listOption' VALUE " + LIST_OPTION + " FORMAT JSON, 'filePath' VALUE b.FILE_PATH, 'line' VALUE b.LINE_NO ABSENT ON NULL) AS P FROM " + RULES,
                "SELECT COUNT(*) FROM TB_BUSINESS_RULE WHERE RUN_ID = :be AND RULE_KIND <> 'LIMIT'"));
        l.add(new EntityMap("CodeValue", "SELECT " + CODE + " AS K, b.PARAM_PATH || ' ' || b.RULE_VALUE AS N, JSON_OBJECT('group' VALUE b.CODE_GROUP, 'path' VALUE b.PARAM_PATH, 'value' VALUE b.RULE_VALUE, "
                + "'listOption' VALUE " + LIST_OPTION + " FORMAT JSON ABSENT ON NULL) AS P FROM " + RULES + " AND b.CODE_GROUP IS NOT NULL", null));
        l.add(new EntityMap("TestTechnique", String.join(" UNION ALL ", TestTechniques.NAMES.entrySet().stream().map(t -> "SELECT " + key("technique", "'" + t.getKey() + "'") + " AS K, '" + t.getValue()
                + "' AS N, JSON_OBJECT('category' VALUE '명세 기반', 'standard' VALUE 'ISO/IEC/IEEE 29119-4') AS P FROM DUAL").toList()), null));
        l.add(new EntityMap("ChangeSet", "SELECT " + CHANGESET + " AS K, 'RUN ' || c.BASE_RUN_ID || ' → ' || c.RUN_ID AS N, JSON_OBJECT('baseRunId' VALUE c.BASE_RUN_ID, 'runId' VALUE c.RUN_ID, "
                + yn("toolDiff", "c.TOOL_DIFF_YN") + " ABSENT ON NULL) AS P FROM TB_CHG_RUN c WHERE c.RUN_ID IN (:be, :fe) AND c.STATUS = 'DONE' AND c.BASE_RUN_ID IS NOT NULL", null));
        l.add(new EntityMap("ChangeItem", "SELECT " + CHANGE + " AS K, c.OBJ_NAME AS N, JSON_OBJECT('chgId' VALUE c.CHG_ID, 'domain' VALUE c.DOMAIN, 'objType' VALUE c.OBJ_TYPE, 'changeType' VALUE c.CHANGE_TYPE, "
                + "'objKey' VALUE c.OBJ_KEY, 'beforeKey' VALUE JSON_VALUE(c.DETAIL_JSON, '$.beforeKey' RETURNING VARCHAR2(2000)), 'filePath' VALUE c.FILE_PATH, 'line' VALUE c.LINE_FROM, 'detail' VALUE SUBSTR(c.DETAIL, 1, 200) ABSENT ON NULL) AS P"
                + " FROM " + CHANGES + " c", null));
        l.add(new EntityMap("ImpactFinding", "SELECT " + FINDING + " AS K, i.OBJ_NAME AS N, JSON_OBJECT('domain' VALUE i.DOMAIN, 'objType' VALUE i.OBJ_TYPE, 'level' VALUE i.IMPACT_LEVEL, 'confidence' VALUE i.CONFIDENCE, "
                + "'distance' VALUE i.DISTANCE, 'rule' VALUE i.RULE_CODE, 'ruleId' VALUE i.RULE_ID, 'ruleVersion' VALUE i.RULE_VERSION, 'reason' VALUE SUBSTR(i.REASON, 1, 300), 'path' VALUE SUBSTR(i.PATH_TEXT, 1, 500), 'causeCount' VALUE i.CAUSE_COUNT, "
                + "'review' VALUE i.REVIEW_STATUS ABSENT ON NULL) AS P FROM " + FINDINGS + " i", null));
        l.add(new EntityMap("TestScenario", "SELECT " + global("scenario", "x.SCENARIO_ID") + " AS K, x.SCENARIO_NAME AS N, JSON_OBJECT('status' VALUE x.STATUS, " + yn("stale", "x.STALE_YN")
                + ", 'specVersion' VALUE x.SPEC_VERSION, 'riskLevel' VALUE JSON_VALUE(x.HEADER_JSON, '$.riskLevel') ABSENT ON NULL) AS P FROM TEST_SCENARIO_MASTER x WHERE x.PROJECT_CODE = :sys", "SELECT COUNT(*) FROM TEST_SCENARIO_MASTER WHERE PROJECT_CODE = :sys"));
        l.add(new EntityMap("TestCase", "SELECT " + global("testcase", "x.TC_ID") + " AS K, x.TC_NAME AS N, JSON_OBJECT('tcType' VALUE x.TC_TYPE, 'priority' VALUE x.PRIORITY, 'status' VALUE x.STATUS, "
                + "'channel' VALUE x.EXEC_CHANNEL, 'source' VALUE x.SOURCE ABSENT ON NULL) AS P FROM TEST_CASE_SPEC x JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = x.SCENARIO_ID WHERE s.PROJECT_CODE = :sys",
                "SELECT COUNT(*) FROM TEST_CASE_SPEC x JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = x.SCENARIO_ID WHERE s.PROJECT_CODE = :sys"));
        l.add(new EntityMap("TestResult", "SELECT " + global("result", "x.RESULT_ID") + " AS K, x.EXEC_STATUS || ' ' || TO_CHAR(x.EXEC_DATE, 'YYYY-MM-DD') AS N, JSON_OBJECT('status' VALUE x.EXEC_STATUS, "
                + "'executedAt' VALUE x.EXEC_DATE, 'mode' VALUE x.EXEC_MODE, 'kind' VALUE x.RESULT_KIND, " + yn("valid", "x.VALID_YN") + " ABSENT ON NULL) AS P FROM TEST_EXEC_RESULT x WHERE x.PROJECT_CODE = :sys"
                + " AND (x.RESULT_KIND = 'OFFICIAL' OR x.RESULT_ID IN (SELECT RESULT_ID FROM TB_TEST_DEFECT_RESULT))", null));
        l.add(new EntityMap("Defect", "SELECT " + global("defect", "x.DEFECT_ID") + " AS K, x.DEFECT_TITLE AS N, JSON_OBJECT('severity' VALUE x.SEVERITY, 'status' VALUE x.STATUS, 'category' VALUE x.DEFECT_CATEGORY ABSENT ON NULL) AS P"
                + " FROM TEST_DEFECT_MGMT x WHERE x.PROJECT_CODE = :sys", "SELECT COUNT(*) FROM TEST_DEFECT_MGMT WHERE PROJECT_CODE = :sys"));
        l.add(new EntityMap("KnowledgeGap", "SELECT " + GAP + " AS K, g.N, g.P FROM " + GAPS + " g", null));
        return l;
    }

    // ------------------------------------------------------------------ relations

    static List<RelationMap> relations() {
        List<RelationMap> l = new ArrayList<>();
        l.add(rel("hasModule", "HUMAN", "TB_SYS_MODULE", "'system:' || x.SYSTEM_CODE", key("module", "x.MODULE_CODE"), "FROM TB_SYS_MODULE x WHERE x.SYSTEM_CODE = :sys"));
        l.add(rel("hasSubMenu", "AST", "TB_FE_MENU", key("menu", "x.PARENT_MENU_ID"), key("menu", "x.MENU_ID"),
                "FROM TB_FE_MENU x JOIN TB_FE_MENU p ON p.RUN_ID = x.RUN_ID AND p.MENU_ID = x.PARENT_MENU_ID WHERE x.RUN_ID = :fe"));
        l.add(new RelationMap("reachesScreen", "AST", "TB_FE_MENU_SCREEN", select(key("menu", "x.MENU_ID"), SCREEN, "'-'", "NVL(x.CONFIDENCE, 'MEDIUM')", "'ASSERTED'",
                "JSON_OBJECT('reachType' VALUE x.REACH_TYPE, 'depth' VALUE x.DEPTH ABSENT ON NULL)") + "FROM TB_FE_MENU_SCREEN x JOIN TB_FE_SCREEN s ON s.SCREEN_ID = x.SCREEN_ID"
                + " JOIN TB_FE_MENU m ON m.RUN_ID = x.RUN_ID AND m.MENU_ID = x.MENU_ID WHERE x.RUN_ID = :fe"));
        for (String[] r : new String[][] {{"includesScreen", "IN"}, {"navigatesTo", "NOT IN"}}) {
            l.add(new RelationMap(r[0], "AST", "TB_FE_SCREEN_REL", select(SCREEN, key("screen", "t.SCREEN_KEY"), "x.REL_TYPE", "NVL(x.CONFIDENCE, 'MEDIUM')", "'ASSERTED'", "NULL")
                    + "FROM TB_FE_SCREEN_REL x JOIN TB_FE_SCREEN s ON s.SCREEN_ID = x.FROM_SCREEN_ID JOIN TB_FE_SCREEN t ON t.SCREEN_ID = x.TO_SCREEN_ID"
                    + " WHERE x.RUN_ID = :fe AND x.REL_TYPE " + r[1] + " ('INCLUDE', 'MODAL', 'CHILD_ROUTE')"));
        }
        l.add(rel("hasElement", "AST", "TB_FE_ELEMENT", SCREEN, "e.ENTITY_KEY",
                "FROM ONT_STG_ENTITY e JOIN TB_FE_SCREEN s ON s.RUN_ID = :fe AND e.ENTITY_KEY LIKE 'element:' || :sys || ':%' AND SUBSTR(e.ENTITY_KEY, 1, INSTR(e.ENTITY_KEY, '|') - 1)"
                        + " = 'element:' || :sys || ':' || s.SCREEN_KEY WHERE e.CLASS_NAME = 'UiElement'"));
        l.add(new RelationMap("callsApi", "AST", "TB_FE_API_CALL", apiCalls(SCREEN, "")));
        l.add(new RelationMap("triggersApi", "AST", "TB_FE_API_CALL", apiCalls(ELEMENT, "JOIN TB_FE_ELEMENT e ON e.ELEMENT_ID = v.ELEMENT_ID ")));
        l.add(rel("invokesHandler", "AST", "TB_SRC_METHOD", "m.ENTRY_KEY", METHOD, "FROM " + ENTRIES + " m"));
        l.add(new RelationMap("callsMethod", "AST", "TB_METHOD_CALL", select(key("method", "r.METHOD_KEY"), key("method", "x.CALLEE"), "'-'", "x.C", "x.ST",
                "JSON_OBJECT('count' VALUE COUNT(*) OVER (PARTITION BY x.CALLER, x.CALLEE), 'line' VALUE x.LINE_NO ABSENT ON NULL)") + """
                FROM (SELECT c.CALLER_METHOD_ID AS CALLER, e.METHOD_KEY AS CALLEE, c.LINE_NO, 'ASSERTED' AS ST, DECODE(c.RESOLVE_STATUS, 'RESOLVED', 'HIGH', 'MEDIUM') AS C
                        FROM TB_METHOD_CALL c JOIN TB_SRC_METHOD e ON e.METHOD_ID = c.CALLEE_METHOD_ID WHERE c.RUN_ID = :be AND c.RESOLVE_STATUS <> 'AMBIGUOUS'
                      UNION ALL
                      SELECT c.CALLER_METHOD_ID, j.K, c.LINE_NO, 'CANDIDATE', 'LOW' FROM TB_METHOD_CALL c
                       CROSS APPLY JSON_TABLE(c.CANDIDATES_JSON, '$[*]' COLUMNS (K VARCHAR2(4000) PATH '$')) j
                       WHERE c.RUN_ID = :be AND c.CANDIDATES_JSON IS NOT NULL AND (c.RESOLVE_STATUS = 'AMBIGUOUS' OR c.CALLEE_METHOD_ID IS NULL)
                         AND EXISTS (SELECT 1 FROM TB_SRC_METHOD k WHERE k.RUN_ID = :be AND k.METHOD_KEY = j.K)
                         AND NOT EXISTS (SELECT 1 FROM TB_METHOD_OVERRIDE o JOIN TB_SRC_METHOD k ON k.METHOD_ID = o.METHOD_ID
                                          WHERE o.RUN_ID = :be AND o.SUPER_METHOD_ID = c.CALLEE_METHOD_ID AND k.METHOD_KEY = j.K)
                      UNION ALL
                      SELECT c.CALLER_METHOD_ID, e.METHOD_KEY, c.LINE_NO, 'ASSERTED', 'MEDIUM' FROM TB_METHOD_CALL c JOIN TB_SRC_METHOD e ON e.METHOD_ID = c.CALLEE_METHOD_ID
                       WHERE c.RUN_ID = :be AND c.RESOLVE_STATUS = 'AMBIGUOUS' AND EXISTS (SELECT 1 FROM TB_TYPE_REL i WHERE i.RUN_ID = :be)
                      UNION ALL
                      SELECT c.CALLER_METHOD_ID, e.METHOD_KEY, c.LINE_NO, 'CANDIDATE', 'LOW' FROM TB_METHOD_CALL c JOIN TB_SRC_METHOD e ON e.METHOD_ID = c.CALLEE_METHOD_ID
                       WHERE c.RUN_ID = :be AND c.RESOLVE_STATUS = 'AMBIGUOUS' AND c.CANDIDATES_JSON IS NULL) x
                JOIN TB_SRC_METHOD r ON r.METHOD_ID = x.CALLER"""));
        l.add(new RelationMap("implementsMethod", "AST", "TB_METHOD_OVERRIDE", select(METHOD, key("method", "a.METHOD_KEY"), "'" + OVERRIDE + "'", "'MEDIUM'", "'ASSERTED'",
                "JSON_OBJECT('implementations' VALUE COUNT(*) OVER (PARTITION BY x.SUPER_METHOD_ID), 'match' VALUE x.MATCH_RULE)")
                + "FROM TB_METHOD_OVERRIDE x JOIN TB_SRC_METHOD m ON m.METHOD_ID = x.METHOD_ID JOIN TB_SRC_METHOD a ON a.METHOD_ID = x.SUPER_METHOD_ID WHERE x.RUN_ID = :be"));
        // a RUN without inheritance facts. INF-IMP-04: same signature as an abstract method; no-argument methods are too common to pair by the signature alone
        l.add(new RelationMap("implementsMethod", "RULE_INFERENCE", "INF-IMP-04", select(key("method", "c.METHOD_KEY"), key("method", "a.METHOD_KEY"), "'-'",
                "CASE WHEN c.IMPLS = 1 THEN 'MEDIUM' ELSE 'LOW' END", "'DERIVED'", "JSON_OBJECT('implementations' VALUE c.IMPLS)") + """
                FROM (SELECT METHOD_KEY, SUBSTR(METHOD_KEY, INSTR(METHOD_KEY, '#') + 1) AS SIG, COUNT(*) OVER (PARTITION BY SUBSTR(METHOD_KEY, INSTR(METHOD_KEY, '#') + 1)) AS IMPLS
                        FROM TB_SRC_METHOD WHERE RUN_ID = :be AND NVL(ABSTRACT_YN, 'N') <> 'Y') c
                JOIN (SELECT METHOD_KEY, SUBSTR(METHOD_KEY, INSTR(METHOD_KEY, '#') + 1) AS SIG FROM TB_SRC_METHOD WHERE RUN_ID = :be AND ABSTRACT_YN = 'Y') a ON a.SIG = c.SIG
                WHERE c.SIG NOT LIKE '%()' AND INSTR(c.METHOD_KEY, '#') > 0""" + " AND " + NO_INHERITANCE));
        l.add(new RelationMap("usesType", "AST", "TB_MEMBER_REF, TB_METHOD_PARAM, TB_METHOD_CALL", select(METHOD, key("type", "x.T"),
                "x.KIND || '|' || SUBSTR(x.MEMBER, 1, 400) || '|' || x.ARGC", "'HIGH'", "'ASSERTED'", "JSON_OBJECT('kind' VALUE x.KIND, 'member' VALUE x.MEMBER, 'argCount' VALUE x.ARGC ABSENT ON NULL)")
                + "FROM (SELECT METHOD_ID, TARGET_TYPE AS T, REF_KIND AS KIND, MEMBER_NAME AS MEMBER, ARG_COUNT AS ARGC FROM TB_MEMBER_REF WHERE RUN_ID = :be"
                + " UNION ALL SELECT CALLER_METHOD_ID, SCOPE_TYPE, 'CALL', CALLEE_NAME, ARG_COUNT FROM TB_METHOD_CALL WHERE RUN_ID = :be AND CALLEE_METHOD_ID IS NULL AND SCOPE_TYPE IS NOT NULL"
                + " UNION ALL SELECT METHOD_ID, PARAM_TYPE_FQN, 'PARAM', NULL, NULL FROM TB_METHOD_PARAM WHERE RUN_ID = :be) x JOIN TB_SRC_METHOD m ON m.METHOD_ID = x.METHOD_ID JOIN " + TYPES + " t ON t.T = x.T"));
        l.add(new RelationMap("executesSql", "MYBATIS", "TB_METHOD_SQL_MAP", select(METHOD, SQL, "'-'", "NVL(x.CONFIDENCE, 'HIGH')", "'ASSERTED'", "JSON_OBJECT('rule' VALUE x.MAP_RULE ABSENT ON NULL)")
                + "FROM TB_METHOD_SQL_MAP x JOIN TB_SRC_METHOD m ON m.METHOD_ID = x.METHOD_ID JOIN TB_SQL_STMT s ON s.SQL_STMT_ID = x.SQL_STMT_ID WHERE x.RUN_ID = :be"));
        for (String[] r : new String[][] {{"readsTable", "READ"}, {"writesTable", "WRITE"}}) {
            l.add(new RelationMap(r[0], "SQL_PARSER", "TB_SQL_TABLE_USE", select(SQL, "t.TABLE_KEY", "'-'", "DECODE(x.EXTRACT_RULE, 'JSQLPARSER', 'HIGH', 'MEDIUM')", "'ASSERTED'", "NULL")
                    + "FROM TB_SQL_TABLE_USE x JOIN TB_SQL_STMT s ON s.SQL_STMT_ID = x.SQL_STMT_ID JOIN " + TABLES + " t ON t.RAW_NAME = x.TABLE_NAME WHERE x.RUN_ID = :be AND x.ACCESS_TYPE = '" + r[1] + "'"));
        }
        for (String[] r : new String[][] {{"readsColumn", "READ"}, {"writesColumn", "WRITE"}}) {
            l.add(new RelationMap(r[0], "SQL_PARSER", "TB_SQL_COLUMN_USE", select(SQL, "t.COLUMN_PREFIX || x.COLUMN_NAME", "x.USE_KIND", "'HIGH'", "'ASSERTED'",
                    "JSON_OBJECT('resolve' VALUE x.RESOLVE_STATUS, 'value' VALUE x.VALUE_KIND ABSENT ON NULL)") + "FROM TB_SQL_COLUMN_USE x JOIN TB_SQL_STMT s ON s.SQL_STMT_ID = x.SQL_STMT_ID JOIN " + TABLES
                    + " t ON t.RAW_NAME = x.TABLE_NAME WHERE x.RUN_ID = :be AND x.COLUMN_NAME <> '*' AND x.ACCESS_TYPE = '" + r[1] + "'"));
        }
        l.add(rel("hasColumn", "DB_META", "TB_DB_COLUMN_META, TB_SQL_COLUMN_USE", "'table:' || SUBSTR(e.ENTITY_KEY, 8, INSTR(e.ENTITY_KEY, '.', -1) - 8)", "e.ENTITY_KEY",
                "FROM ONT_STG_ENTITY e WHERE e.CLASS_NAME = 'DbColumn'"));
        l.add(rel("startsAt", "AST", "TB_ANALYSIS_FLOW", FLOW, "m.ENTRY_KEY", "FROM TB_ANALYSIS_FLOW f JOIN " + ENTRIES + " m ON m.METHOD_ID = f.ENTRY_METHOD_ID WHERE f.RUN_ID = :be"));
        l.add(new RelationMap("includesMethod", "AST", "RAW_METHOD_MATRIX", select(FLOW, METHOD, "'-'", "'HIGH'", "'ASSERTED'", "JSON_OBJECT('count' VALUE x.CNT, 'minDepth' VALUE x.DEPTH)")
                + "FROM (SELECT FLOW_ID, METHOD_ID, COUNT(*) AS CNT, MIN(CALL_DEPTH) AS DEPTH FROM RAW_METHOD_MATRIX WHERE RUN_ID = :be AND METHOD_ID IS NOT NULL GROUP BY FLOW_ID, METHOD_ID) x"
                + " JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = x.FLOW_ID JOIN TB_SRC_METHOD m ON m.METHOD_ID = x.METHOD_ID"));
        l.add(new RelationMap("includesSql", "AST", "RAW_METHOD_MATRIX", select(FLOW, SQL, "'-'", "'HIGH'", "'ASSERTED'", "JSON_OBJECT('count' VALUE x.CNT)")
                + "FROM (SELECT FLOW_ID, SQL_STMT_ID, COUNT(*) AS CNT FROM RAW_METHOD_MATRIX WHERE RUN_ID = :be AND SQL_STMT_ID IS NOT NULL GROUP BY FLOW_ID, SQL_STMT_ID) x"
                + " JOIN TB_ANALYSIS_FLOW f ON f.FLOW_ID = x.FLOW_ID JOIN TB_SQL_STMT s ON s.SQL_STMT_ID = x.SQL_STMT_ID"));
        l.add(rel("ownsFlow", "TEST_ASSET", "TEST_SCENARIO_MASTER", key("biz", "x.BIZ_CODE"), FLOW,
                "FROM TEST_SCENARIO_MASTER x JOIN TB_ANALYSIS_FLOW f ON f.RUN_ID = :be AND f.FLOW_KEY_HASH = x.FLOW_KEY_HASH WHERE x.PROJECT_CODE = :sys AND x.STATUS <> 'RETIRED'"
                        + " AND EXISTS (SELECT 1 FROM TB_TEST_BIZ_CODE b WHERE b.PROJECT_CODE = :sys AND b.USE_YN = 'Y' AND b.BIZ_CODE = x.BIZ_CODE)"));
        // business rules: read from the source text by patterns, so less sure than what the parser says
        l.add(new RelationMap("governsFlow", "AST", "TB_BUSINESS_RULE", select(RULE, FLOW, "'-'", "'MEDIUM'", "'ASSERTED'", "NULL") + "FROM " + RULES));
        l.add(new RelationMap("comparesCode", "AST", "TB_BUSINESS_RULE", select(RULE, CODE, "'-'", "'MEDIUM'", "'ASSERTED'", "JSON_OBJECT('op' VALUE b.OP)") + "FROM " + RULES + " AND b.CODE_GROUP IS NOT NULL"));
        // the only column of the flow's SQL with the name of the input: a guess for a person to confirm
        l.add(new RelationMap("allowsCode", "RULE_INFERENCE", "TB_BUSINESS_RULE", select("t.COLUMN_PREFIX || b.COLUMN_NAME", CODE, "'-'", "'LOW'", "'CANDIDATE'", "NULL")
                + "FROM TB_BUSINESS_RULE b JOIN " + TABLES + " t ON t.RAW_NAME = b.TABLE_NAME WHERE b.RUN_ID = :be AND b.CODE_GROUP IS NOT NULL AND b.COLUMN_NAME IS NOT NULL"));
        // changes and findings
        l.add(rel("containsChange", "AST", "TB_CHG_ITEM", CHANGESET, CHANGE, "FROM " + CHANGES + " c"));
        for (String t : List.of("method|METHOD", "sql|SQL", "screen|SCREEN", "screen|ROUTE", "menu|MENU")) {
            String[] p = t.split("\\|");
            l.add(rel("changesEntity", "AST", "TB_CHG_ITEM", CHANGE, key(p[0], "c.OBJ_KEY"), "FROM " + CHANGES + " c WHERE c.OBJ_TYPE = '" + p[1] + "'"));
        }
        // the key of an element change is made to compare RUNs; the element itself is found by its ID (a removed one is in the base RUN)
        l.add(rel("changesEntity", "AST", "TB_CHG_ITEM", CHANGE, ELEMENT,
                "FROM " + CHANGES + " c JOIN TB_FE_ELEMENT e ON e.ELEMENT_ID = c.OBJ_ID JOIN TB_FE_SCREEN s ON s.SCREEN_ID = e.SCREEN_ID WHERE c.OBJ_TYPE = 'ELEMENT'"));
        l.add(rel("changesEntity", "AST", "TB_CHG_ITEM", CHANGE, "m.ENTRY_KEY", "FROM " + CHANGES + " c JOIN " + ENTRIES + " m ON m.METHOD_KEY = c.OBJ_KEY WHERE c.OBJ_TYPE = 'ENTRY'"));
        l.add(new RelationMap("changesEntity", "AST", "TB_CHG_ITEM", select(CHANGE, key("type", "REGEXP_SUBSTR(c.OBJ_KEY, '[^|]+', 1, 2)"), "'-'", "'HIGH'", "'ASSERTED'",
                "JSON_OBJECT('memberKind' VALUE REGEXP_SUBSTR(c.OBJ_KEY, '[^|]+', 1, 1), 'member' VALUE REGEXP_SUBSTR(c.OBJ_KEY, '[^|]+', 1, 3) ABSENT ON NULL)") + "FROM " + CHANGES + " c WHERE c.OBJ_TYPE = 'MEMBER'"));
        l.add(rel("changesEntity", "AST", "TB_CHG_ITEM", CHANGE, key("type", "m.CLASS_FQN"),
                "FROM " + CHANGES + " c JOIN (SELECT DISTINCT CLASS_FQN, FILE_PATH FROM TB_SRC_METHOD WHERE RUN_ID = :be) m ON m.FILE_PATH = c.FILE_PATH WHERE c.OBJ_TYPE = 'CLASS'"));
        l.add(rel("changesEntity", "AST", "TB_CHG_ITEM", CHANGE, feCall("c.OBJ_KEY"), "FROM " + CHANGES + " c " + feCallJoin("c") + " WHERE c.OBJ_TYPE = 'FE_CALL'"));
        l.add(new RelationMap("causesImpact", "RULE_INFERENCE", "TB_IMPACT_CAUSE", select(CHANGE, FINDING, "'-'", "'HIGH'", "'ASSERTED'",
                "JSON_OBJECT('main' VALUE CASE WHEN z.CHG_ID = i.CAUSE_CHG_ID THEN 'true' ELSE 'false' END FORMAT JSON)") + "FROM " + FINDINGS + " i JOIN (SELECT IMPACT_ID, CHG_ID FROM TB_IMPACT_CAUSE"
                + " UNION SELECT IMPACT_ID, CAUSE_CHG_ID FROM TB_IMPACT_ITEM WHERE RUN_ID IN (:be, :fe)) z ON z.IMPACT_ID = i.IMPACT_ID JOIN TB_CHG_ITEM c ON c.CHG_ID = z.CHG_ID"));
        for (String t : List.of("method|METHOD", "sql|SQL", "screen|SCREEN", "menu|MENU")) {
            String[] p = t.split("\\|");
            l.add(rel("affectsEntity", "RULE_INFERENCE", "TB_IMPACT_ITEM", FINDING, key(p[0], "i.OBJ_KEY"), "FROM " + FINDINGS + " i WHERE i.OBJ_TYPE = '" + p[1] + "'"));
        }
        l.add(rel("affectsEntity", "RULE_INFERENCE", "TB_IMPACT_ITEM", FINDING, ELEMENT,
                "FROM " + FINDINGS + " i JOIN TB_FE_ELEMENT e ON e.ELEMENT_ID = i.OBJ_ID JOIN TB_FE_SCREEN s ON s.SCREEN_ID = e.SCREEN_ID WHERE i.OBJ_TYPE = 'ELEMENT'"));
        l.add(rel("affectsEntity", "RULE_INFERENCE", "TB_IMPACT_ITEM", FINDING, "m.ENTRY_KEY", "FROM " + FINDINGS + " i JOIN " + ENTRIES + " m ON m.METHOD_KEY = i.OBJ_KEY WHERE i.OBJ_TYPE = 'ENTRY'"));
        l.add(rel("affectsEntity", "RULE_INFERENCE", "TB_IMPACT_ITEM", FINDING, key("flow", "i.OBJ_KEY"), "FROM " + FINDINGS + " i WHERE i.OBJ_TYPE = 'ENTRY'"));
        l.add(rel("affectsEntity", "RULE_INFERENCE", "TB_IMPACT_ITEM", FINDING, "t.TABLE_KEY", "FROM " + FINDINGS + " i JOIN " + TABLES + " t ON 'TABLE:' || t.RAW_NAME = i.OBJ_KEY WHERE i.OBJ_TYPE = 'TABLE'"));
        l.add(rel("affectsEntity", "RULE_INFERENCE", "TB_IMPACT_ITEM", FINDING, feCall("i.OBJ_KEY"), "FROM " + FINDINGS + " i " + feCallJoin("i") + " WHERE i.OBJ_TYPE = 'FE_CALL'"));
        l.add(rel("affectsEntity", "RULE_INFERENCE", "TB_IMPACT_ITEM", FINDING, global("scenario", "SUBSTR(i.OBJ_KEY, 10)"), "FROM " + FINDINGS + " i WHERE i.OBJ_TYPE = 'SCENARIO'"));
        l.add(rel("affectsEntity", "RULE_INFERENCE", "TB_IMPACT_ITEM", FINDING, global("testcase", "SUBSTR(i.OBJ_KEY, 4)"), "FROM " + FINDINGS + " i WHERE i.OBJ_TYPE = 'TC'"));
        // test assets
        l.add(rel("verifiesFlow", "TEST_ASSET", "TEST_SCENARIO_MASTER", global("scenario", "x.SCENARIO_ID"), FLOW,
                "FROM TEST_SCENARIO_MASTER x JOIN TB_ANALYSIS_FLOW f ON f.RUN_ID = :be AND f.FLOW_KEY_HASH = x.FLOW_KEY_HASH WHERE x.PROJECT_CODE = :sys"));
        // the scenario still names the flow by the entry method's former key (03, 5장): the same flow, though the scenario must be brought up to date
        l.add(new RelationMap("verifiesFlow", "TEST_ASSET", "ONT_ENTITY_ALIAS", select(global("scenario", "x.SCENARIO_ID"), "e.ENTITY_KEY", "'" + ALIAS + "'", "'HIGH'", "'DERIVED'", "NULL")
                + "FROM TEST_SCENARIO_MASTER x JOIN ONT_ENTITY_ALIAS a ON LOWER(RAWTOHEX(STANDARD_HASH(SUBSTR(a.ALIAS_KEY, INSTR(a.ALIAS_KEY, ':', 1, 2) + 1), 'SHA256'))) = TRIM(x.FLOW_KEY_HASH)"
                + " JOIN ONT_ENTITY o ON o.ENTITY_ID = a.ENTITY_ID AND o.SYSTEM_CODE = :sys AND o.CLASS_NAME = 'TransactionFlow' JOIN ONT_STG_ENTITY e ON e.KEY_HASH = o.KEY_HASH"
                + " WHERE x.PROJECT_CODE = :sys AND NOT EXISTS (SELECT 1 FROM TB_ANALYSIS_FLOW f WHERE f.RUN_ID = :be AND f.FLOW_KEY_HASH = x.FLOW_KEY_HASH)"));
        // an ID the generator did not put there was typed by a person; one matched by its pattern is a candidate
        l.add(new RelationMap("coversRequirement", "TEST_ASSET", "TEST_SCENARIO_MASTER", select(global("scenario", "x.SCENARIO_ID"), key("requirement", "x.REQ_ID"), "'-'", "DECODE(x.MATCHED, 'Y', 'LOW', 'HIGH')",
                "DECODE(x.MATCHED, 'Y', 'CANDIDATE', 'ASSERTED')", "JSON_OBJECT('match' VALUE DECODE(x.MATCHED, 'Y', 'PATTERN', 'PERSON'))") + "FROM (SELECT s.SCENARIO_ID, q.REQ_ID,"
                + " CASE WHEN NOT JSON_EXISTS(s.ORIGIN_JSON, '$.header.reqId') OR INSTR(', ' || JSON_VALUE(s.ORIGIN_JSON, '$.header.reqId' RETURNING VARCHAR2(4000)) || ',', ', ' || q.REQ_ID || ',') > 0 THEN 'Y' ELSE 'N' END AS MATCHED"
                + " FROM TEST_SCENARIO_MASTER s JOIN TB_TEST_REQUIREMENT q ON q.PROJECT_CODE = s.PROJECT_CODE"
                + " AND INSTR(',' || REPLACE(JSON_VALUE(s.HEADER_JSON, '$.reqId' RETURNING VARCHAR2(4000)), ' ') || ',', ',' || REPLACE(q.REQ_ID, ' ') || ',') > 0 WHERE s.PROJECT_CODE = :sys) x"));
        l.add(new RelationMap("requiresTechnique", "RULE_INFERENCE", "TB_RULE_TECHNIQUE", select(RULE, key("technique", "x.TECHNIQUE"), "'-'", "DECODE(x.TECHNIQUE, 'ST', 'MEDIUM', 'HIGH')", "'DERIVED'",
                "JSON_OBJECT('ruleId' VALUE x.RULE_ID, 'reason' VALUE x.REASON)") + "FROM TB_RULE_TECHNIQUE x JOIN " + RULES.replace("TB_BUSINESS_RULE b JOIN", "TB_BUSINESS_RULE b ON b.RUN_ID = x.RUN_ID AND b.RULE_SEQ = x.RULE_SEQ JOIN")));
        // which technique a generated case came from shows in its key (TcKeys); a person says whether it holds, and says it of the cases people wrote
        l.add(new RelationMap("appliesTechnique", "TEST_ASSET", "TEST_CASE_SPEC", select(global("testcase", "x.TC_ID"), key("technique", "x.T"), "SUBSTR(x.PATH, 1, 400)", "'MEDIUM'", "'CANDIDATE'", "NULL")
                + "FROM (SELECT c.TC_ID, CASE WHEN REGEXP_LIKE(c.TC_KEY, '^(B:|E:.*:RANGE$)') THEN 'BVA' ELSE 'EP' END AS T, CASE WHEN c.TC_KEY LIKE 'A:%' THEN REGEXP_SUBSTR(c.TC_KEY, '^A:([^=<>!]+)', 1, 1, NULL, 1)"
                + " ELSE REGEXP_SUBSTR(c.TC_KEY, '^[EB]:(.+):[^:]*$', 1, 1, NULL, 1) END AS PATH FROM TEST_CASE_SPEC c JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID"
                + " WHERE s.PROJECT_CODE = :sys AND REGEXP_LIKE(c.TC_KEY, '^[AEB]:')) x WHERE x.PATH IS NOT NULL"));
        l.add(new RelationMap("assessesRisk", "RULE_INFERENCE", "TB_FLOW_RISK", select(CHANGESET, FLOW, "'-'", "'MEDIUM'", "'DERIVED'", "JSON_OBJECT('impact' VALUE r.IMPACT_LEVEL, 'impactBy' VALUE r.IMPACT_BY,"
                + " 'impactReason' VALUE r.IMPACT_REASON, 'likelihood' VALUE r.LIKELIHOOD, 'risk' VALUE r.FINAL_RISK, 'defects' VALUE r.DEFECT_CNT, 'changes' VALUE r.CHANGE_CNT, 'branches' VALUE r.BRANCH_CNT,"
                + " 'gaps' VALUE r.GAP_CNT, 'complexity' VALUE r.COMPLEXITY_SCORE, 'policies' VALUE r.POLICY_VERSIONS FORMAT JSON ABSENT ON NULL)")
                + "FROM TB_CHG_RUN c JOIN (SELECT DISTINCT RUN_ID, OBJ_KEY FROM TB_IMPACT_ITEM WHERE RUN_ID IN (:be, :fe) AND OBJ_TYPE = 'ENTRY') i ON i.RUN_ID = c.RUN_ID JOIN TB_ANALYSIS_FLOW f ON f.RUN_ID = :be AND f.FLOW_KEY = i.OBJ_KEY"
                + " JOIN TB_FLOW_RISK r ON r.FLOW_ID = f.FLOW_ID WHERE c.STATUS = 'DONE' AND c.BASE_RUN_ID IS NOT NULL"));
        l.add(new RelationMap("exercisesRule", "TEST_ASSET", "TB_BUSINESS_RULE_TC", select(global("testcase", "x.TC_ID"), RULE, "x.RESULT", "'MEDIUM'", "'DERIVED'", "NULL")
                + "FROM TB_BUSINESS_RULE_TC x JOIN " + RULES.replace("TB_BUSINESS_RULE b JOIN", "TB_BUSINESS_RULE b ON b.RUN_ID = x.RUN_ID AND b.RULE_SEQ = x.RULE_SEQ JOIN")));
        l.add(rel("hasTestCase", "TEST_ASSET", "TEST_CASE_SPEC", global("scenario", "s.SCENARIO_ID"), global("testcase", "x.TC_ID"),
                "FROM TEST_CASE_SPEC x JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = x.SCENARIO_ID WHERE s.PROJECT_CODE = :sys"));
        l.add(rel("checksTable", "TEST_ASSET", "TEST_DATA_AND_QUERY", global("testcase", "x.TC_ID"), "t.TABLE_KEY",
                "FROM TEST_DATA_AND_QUERY x JOIN TEST_CASE_SPEC c ON c.TC_ID = x.TC_ID JOIN TEST_SCENARIO_MASTER s ON s.SCENARIO_ID = c.SCENARIO_ID JOIN " + TABLES
                        + " t ON t.TABLE_NAME = REGEXP_SUBSTR(UPPER(x.TARGET_TABLE), '[^.]+$') WHERE s.PROJECT_CODE = :sys"));
        l.add(rel("startsFromScreen", "TEST_ASSET", "TEST_CASE_SPEC", global("testcase", "x.TC_ID"), SCREEN,
                "FROM TEST_CASE_SPEC x JOIN TEST_SCENARIO_MASTER c ON c.SCENARIO_ID = x.SCENARIO_ID JOIN TB_FE_SCREEN s ON s.RUN_ID = :fe AND s.SCREEN_KEY = x.START_SCREEN_KEY WHERE c.PROJECT_CODE = :sys"));
        l.add(rel("executesCase", "TEST_ASSET", "TEST_EXEC_RESULT", "e.ENTITY_KEY", global("testcase", "x.TC_ID"),
                "FROM ONT_STG_ENTITY e JOIN TEST_EXEC_RESULT x ON e.ENTITY_KEY = " + global("result", "x.RESULT_ID") + " JOIN TEST_CASE_SPEC c ON c.TC_ID = x.TC_ID WHERE e.CLASS_NAME = 'TestResult'"));
        for (String[] r : new String[][] {{"revealsDefect", "<>"}, {"retestsDefect", "="}}) {
            l.add(rel(r[0], "TEST_ASSET", "TB_TEST_DEFECT_RESULT", global("result", "x.RESULT_ID"), global("defect", "x.DEFECT_ID"),
                    "FROM TB_TEST_DEFECT_RESULT x JOIN TEST_DEFECT_MGMT d ON d.DEFECT_ID = x.DEFECT_ID JOIN TEST_EXEC_RESULT t ON t.RESULT_ID = x.RESULT_ID WHERE d.PROJECT_CODE = :sys AND t.PROJECT_CODE = :sys AND x.RELATION " + r[1] + " 'RETEST'"));
        }
        l.add(rel("limitsAnalysisOf", "AST", "KnowledgeGap", GAP, "g.TK", "FROM " + GAPS + " g"));
        return l;
    }

    private static RelationMap rel(String name, String sourceType, String evidence, String sk, String tk, String from) {
        return new RelationMap(name, sourceType, evidence, select(sk, tk, "'-'", "'HIGH'", "'ASSERTED'", "NULL") + from);
    }

    private static String select(String sk, String tk, String q, String c, String st, String p) {
        return "SELECT " + sk + " AS SK, " + tk + " AS TK, " + q + " AS Q, " + c + " AS C, " + st + " AS ST, " + p + " AS P ";
    }

    /**
     * Screen calls with the entry points they reach: the URL of the handler that fits the call (all its URLs when none does), and every
     * candidate of an ambiguous call as a candidate relation.
     */
    private static String apiCalls(String from, String join) {
        return select("x.SK", "x.ENTRY_KEY", "'-'", "x.C", "x.ST", "JSON_OBJECT('filePath' VALUE x.F, 'line' VALUE x.L, 'rule' VALUE x.MATCH_RULE ABSENT ON NULL)")
                + "FROM (SELECT " + from + " AS SK, m.ENTRY_KEY, " + CALL_FILE + " AS F, " + CALL_LINE + " AS L, a.MATCH_RULE, t.C, t.ST,"
                + " CASE WHEN REGEXP_REPLACE(m.URL, '\\{[^}]*\\}', '{*}') = REGEXP_REPLACE(a.URL_NORM, '\\{[^}]*\\}', '{*}') THEN 1 ELSE 0 END AS FITS,"
                + " MAX(CASE WHEN REGEXP_REPLACE(m.URL, '\\{[^}]*\\}', '{*}') = REGEXP_REPLACE(a.URL_NORM, '\\{[^}]*\\}', '{*}') THEN 1 ELSE 0 END) OVER (PARTITION BY a.CALL_ID, m.METHOD_ID) AS ANY_FIT"
                + " FROM TB_FE_API_CALL a JOIN TB_FE_SCREEN s ON s.SCREEN_ID = a.SCREEN_ID LEFT JOIN TB_FE_EVENT v ON v.EVENT_ID = a.EVENT_ID " + join
                + "JOIN (SELECT CALL_ID, TARGET_METHOD_ID AS METHOD_ID, NVL(CONFIDENCE, 'MEDIUM') AS C, 'ASSERTED' AS ST FROM TB_FE_API_CALL WHERE RUN_ID = :fe AND MATCH_STATUS = 'MATCHED' AND TARGET_METHOD_ID IS NOT NULL"
                + " UNION ALL SELECT c.CALL_ID, j.ID, 'LOW', 'CANDIDATE' FROM TB_FE_API_CALL c CROSS APPLY JSON_TABLE(c.CANDIDATES_JSON, '$[*]' COLUMNS (ID NUMBER PATH '$.methodId')) j"
                + " WHERE c.RUN_ID = :fe AND c.MATCH_STATUS = 'AMBIGUOUS') t ON t.CALL_ID = a.CALL_ID JOIN " + ENTRIES + " m ON m.METHOD_ID = t.METHOD_ID WHERE a.RUN_ID = :fe) x"
                + " WHERE x.FITS = 1 OR x.ANY_FIT = 0";
    }

    /** A screen call is no entity: the element that makes it, or its screen. */
    private static String feCall(String objKey) {
        return "NVL2(e.ELEMENT_ID, " + ELEMENT + ", " + key("screen", "SUBSTR(" + objKey + ", 1, INSTR(" + objKey + ", '|') - 1)") + ")";
    }

    private static String feCallJoin(String a) {
        return "LEFT JOIN TB_FE_API_CALL l ON l.CALL_ID = " + a + ".OBJ_ID AND l.RUN_ID = :fe LEFT JOIN TB_FE_EVENT v ON v.EVENT_ID = l.EVENT_ID"
                + " LEFT JOIN TB_FE_ELEMENT e ON e.ELEMENT_ID = v.ELEMENT_ID LEFT JOIN TB_FE_SCREEN s ON s.SCREEN_ID = e.SCREEN_ID";
    }
}
