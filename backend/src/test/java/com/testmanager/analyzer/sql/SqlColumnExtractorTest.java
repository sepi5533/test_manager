package com.testmanager.analyzer.sql;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

class SqlColumnExtractorTest {

    private static final Map<String, Set<String>> DICT = dict("TB_ORDER:ORDER_ID,USER_ID,STATUS_CD,AMT", "TB_USER:USER_ID,USER_NM,DEPT_ID",
            "TB_DEPT:DEPT_ID,DEPT_NM");

    private static Map<String, Set<String>> dict(String... tables) {
        Map<String, Set<String>> d = new LinkedHashMap<>();
        for (String s : tables) {
            d.put(s.split(":")[0], new LinkedHashSet<>(List.of(s.split(":")[1].split(","))));
        }
        return d;
    }

    /** TABLE.COLUMN access kind [value] resolve */
    private static List<String> of(String sql, Map<String, Set<String>> dict) {
        return SqlColumnExtractor.of(SqlNormalizer.normalize(sql), dict).uses().stream().map(u -> u.table() + "." + u.column() + " "
                + (u.access().equals("WRITE") ? "W " + u.useKind() + " " + u.valueKind() : "R " + u.useKind()) + " " + u.resolve()).toList();
    }

    @Test
    void joinWithUnqualifiedNames() {
        String sql = "SELECT ORDER_ID, USER_NM AS NM, O.AMT * 2 DBL FROM TB_ORDER O LEFT JOIN TB_USER U ON O.USER_ID = U.USER_ID WHERE STATUS_CD = '01' ORDER BY NM";
        assertThat(of(sql, DICT)).containsExactlyInAnyOrder("TB_ORDER.ORDER_ID R SELECT META", "TB_USER.USER_NM R SELECT META",
                "TB_ORDER.AMT R SELECT QUALIFIED", "TB_ORDER.USER_ID R JOIN QUALIFIED", "TB_USER.USER_ID R JOIN QUALIFIED",
                "TB_ORDER.STATUS_CD R WHERE META");
        // without a dictionary only the qualified names are certain
        assertThat(of(sql, Map.of())).contains("TB_ORDER.AMT R SELECT QUALIFIED", "?.STATUS_CD R WHERE AMBIGUOUS", "?.USER_NM R SELECT AMBIGUOUS");
        assertThat(of("SELECT A, B FROM TB_X WHERE C = ?", Map.of())).containsExactlyInAnyOrder("TB_X.A R SELECT SINGLE_TABLE",
                "TB_X.B R SELECT SINGLE_TABLE", "TB_X.C R WHERE SINGLE_TABLE");
    }

    @Test
    void subqueriesSeeTheOuterTables() {
        assertThat(of("SELECT (SELECT DEPT_NM FROM TB_DEPT WHERE DEPT_ID = U.DEPT_ID AND USER_NM = 'x') D FROM TB_USER U", DICT))
                .containsExactlyInAnyOrder("TB_DEPT.DEPT_NM R SELECT SINGLE_TABLE", "TB_DEPT.DEPT_ID R WHERE SINGLE_TABLE",
                        "TB_USER.DEPT_ID R WHERE QUALIFIED", "TB_USER.USER_NM R WHERE SINGLE_TABLE");
        assertThat(of("SELECT USER_ID FROM TB_USER U WHERE EXISTS (SELECT * FROM TB_ORDER WHERE USER_ID = U.USER_ID)", DICT))
                .containsExactlyInAnyOrder("TB_USER.USER_ID R SELECT SINGLE_TABLE", "TB_ORDER.USER_ID R WHERE SINGLE_TABLE",
                        "TB_USER.USER_ID R WHERE QUALIFIED");
    }

    @Test
    void columnsOfViewsAreReadInTheView() {
        assertThat(of("SELECT Q.NM, CNT FROM (SELECT USER_NM NM, COUNT(*) CNT FROM TB_USER GROUP BY USER_NM) Q WHERE Q.CNT > 1", DICT))
                .containsExactlyInAnyOrder("TB_USER.USER_NM R SELECT SINGLE_TABLE", "TB_USER.USER_NM R GROUP SINGLE_TABLE");
        assertThat(of("WITH W AS (SELECT USER_ID, DEPT_ID FROM TB_USER) SELECT W.USER_ID, DEPT_NM FROM W JOIN TB_DEPT D ON D.DEPT_ID = W.DEPT_ID", DICT))
                .containsExactlyInAnyOrder("TB_USER.USER_ID R SELECT SINGLE_TABLE", "TB_USER.DEPT_ID R SELECT SINGLE_TABLE",
                        "TB_DEPT.DEPT_NM R SELECT META", "TB_DEPT.DEPT_ID R JOIN QUALIFIED");
        assertThat(of("SELECT USER_ID FROM TB_USER UNION ALL SELECT USER_ID FROM TB_ORDER ORDER BY USER_ID", DICT))
                .contains("TB_USER.USER_ID R SELECT SINGLE_TABLE", "TB_ORDER.USER_ID R SELECT SINGLE_TABLE");
    }

    @Test
    void branchesOfAChooseAreReadOneByOne() {
        assertThat(of("SELECT O.* FROM (SELECT USER_ID ID, USER_NM NM FROM TB_USER U WHERE U.DEPT_ID = 1 ORDER BY NM SELECT DEPT_ID ID, U.DEPT_NM NM FROM TB_DEPT U) O WHERE O.NM = ?", DICT))
                .containsExactlyInAnyOrder("TB_USER.USER_ID R SELECT SINGLE_TABLE", "TB_USER.USER_NM R SELECT SINGLE_TABLE", "TB_USER.DEPT_ID R WHERE QUALIFIED",
                        "TB_DEPT.DEPT_ID R SELECT SINGLE_TABLE", "TB_DEPT.DEPT_NM R SELECT QUALIFIED");
        assertThat(SqlColumnExtractor.of("SELECT USER_ID FROM TB_USER ORDER BY USER_NM DESCASC", DICT).unmatched()).containsExactly("DESCASC");
    }

    @Test
    void starIsExpandedByTheDictionary() {
        assertThat(of("SELECT D.*, U.USER_NM FROM TB_DEPT D, TB_USER U", DICT)).containsExactlyInAnyOrder("TB_DEPT.DEPT_ID R SELECT META",
                "TB_DEPT.DEPT_NM R SELECT META", "TB_USER.USER_NM R SELECT QUALIFIED");
        assertThat(of("SELECT * FROM TB_X", DICT)).containsExactly("TB_X.* R SELECT AMBIGUOUS");
        assertThat(of("SELECT COUNT(*) FROM TB_X", DICT)).isEmpty();
    }

    @Test
    void writes() {
        assertThat(of("INSERT INTO TB_DEPT (DEPT_ID, DEPT_NM) VALUES (#{id}, 'x')", DICT)).containsExactly(
                "TB_DEPT.DEPT_ID W INSERT BIND SINGLE_TABLE", "TB_DEPT.DEPT_NM W INSERT LITERAL SINGLE_TABLE");
        assertThat(of("INSERT INTO TB_DEPT (DEPT_ID, DEPT_NM) SELECT USER_ID, #{nm} FROM TB_USER", DICT)).containsExactlyInAnyOrder(
                "TB_DEPT.DEPT_ID W INSERT EXPR SINGLE_TABLE", "TB_DEPT.DEPT_NM W INSERT BIND SINGLE_TABLE", "TB_USER.USER_ID R SELECT SINGLE_TABLE");
        assertThat(of("UPDATE TB_ORDER O SET O.STATUS_CD = #{s}, AMT = AMT + 1, (USER_ID) = (SELECT MAX(USER_ID) FROM TB_USER) WHERE ORDER_ID = #{id}", DICT))
                .containsExactlyInAnyOrder("TB_ORDER.STATUS_CD W SET BIND SINGLE_TABLE", "TB_ORDER.AMT W SET EXPR SINGLE_TABLE",
                        "TB_ORDER.AMT R SET SINGLE_TABLE", "TB_ORDER.USER_ID W SET EXPR SINGLE_TABLE", "TB_USER.USER_ID R SELECT SINGLE_TABLE",
                        "TB_ORDER.ORDER_ID R WHERE SINGLE_TABLE");
        assertThat(of("DELETE FROM TB_ORDER WHERE ORDER_ID = #{id}", DICT)).containsExactly("TB_ORDER.ORDER_ID R WHERE SINGLE_TABLE");
        // two branches of a dynamic SET without a comma
        assertThat(of("UPDATE TB_ORDER SET STATUS_CD = #{a} AMT = #{b} WHERE ORDER_ID = #{id}", DICT)).contains(
                "TB_ORDER.STATUS_CD W SET EXPR SINGLE_TABLE", "TB_ORDER.AMT W SET BIND SINGLE_TABLE");
    }

    @Test
    void mergeAndBlock() {
        assertThat(of("MERGE INTO TB_DEPT D USING (SELECT DEPT_ID FROM TB_USER) S ON (D.DEPT_ID = S.DEPT_ID) WHEN MATCHED THEN UPDATE SET DEPT_NM = #{n} "
                + "WHEN NOT MATCHED THEN INSERT (DEPT_ID, DEPT_NM) VALUES (S.DEPT_ID, #{n})", DICT)).containsExactlyInAnyOrder(
                "TB_USER.DEPT_ID R SELECT SINGLE_TABLE", "TB_DEPT.DEPT_ID R JOIN QUALIFIED", "TB_DEPT.DEPT_NM W SET BIND SINGLE_TABLE",
                "TB_DEPT.DEPT_ID W INSERT EXPR SINGLE_TABLE", "TB_DEPT.DEPT_NM W INSERT BIND SINGLE_TABLE");
        assertThat(of("BEGIN UPDATE TB_DEPT SET DEPT_NM = 'a;b'; IF 1 = 1 THEN DELETE FROM TB_USER WHERE USER_ID = #{id}; END IF; END;", DICT))
                .containsExactlyInAnyOrder("TB_DEPT.DEPT_NM W SET LITERAL SINGLE_TABLE", "TB_USER.USER_ID R WHERE SINGLE_TABLE");
    }

    @Test
    void wordsThatAreNoColumns() {
        assertThat(of("SELECT EXTRACT(YEAR FROM SYSDATE) Y, CAST(AMT AS NUMBER) N, PKG.F(ORDER_ID) V, ROW_NUMBER() OVER (PARTITION BY USER_ID ORDER BY AMT DESC) RN, "
                + "SEQ_X.NEXTVAL S FROM TB_ORDER WHERE ROWNUM <= 10 AND AMT (+) = ? FOR UPDATE OF AMT", DICT)).containsExactlyInAnyOrder(
                "TB_ORDER.AMT R SELECT SINGLE_TABLE", "TB_ORDER.ORDER_ID R SELECT SINGLE_TABLE", "TB_ORDER.USER_ID R SELECT SINGLE_TABLE",
                "TB_ORDER.AMT R WHERE SINGLE_TABLE");
    }

    @Test
    void dynamicNamesAreNotGuessed() {
        assertThat(of("UPDATE ${kind.table} SET ${kind.column}_NM = #{n}, USE_AT = 'N' WHERE ${kind.column}_ID = #{id}", DICT))
                .containsExactly("?.USE_AT W SET LITERAL AMBIGUOUS");
        // a <choose> of tables: which one is written is not known
        assertThat(of("UPDATE TB_ORDER TB_USER SET USER_ID = #{u}", DICT)).containsExactly("?.USER_ID W SET BIND AMBIGUOUS");
        assertThat(of("UPDATE TB_X1 TB_X2 SET USER_ID = #{u}", Map.of())).containsExactly("?.USER_ID W SET BIND AMBIGUOUS");
        assertThat(of("SELECT TB_O.AMT FROM TB_ORDER TB_O", DICT)).containsExactly("TB_ORDER.AMT R SELECT QUALIFIED");
        // with one alias for all: every branch that has the column
        assertThat(of("SELECT A.USER_NM, A.DEPT_ID FROM TB_USER TB_DEPT A WHERE A.DEPT_NM = 1", DICT)).containsExactlyInAnyOrder("TB_USER.USER_NM R SELECT QUALIFIED",
                "TB_USER.DEPT_ID R SELECT QUALIFIED", "TB_DEPT.DEPT_ID R SELECT QUALIFIED", "TB_DEPT.DEPT_NM R WHERE QUALIFIED");
        assertThat(of("SELECT A.X FROM TB_X1 TB_X2 A", Map.of())).containsExactlyInAnyOrder("TB_X1.X R SELECT QUALIFIED", "TB_X2.X R SELECT QUALIFIED");
        SqlColumnExtractor.Result r = SqlColumnExtractor.of("SELECT D.OLD_NM FROM TB_DEPT D", DICT);
        assertThat(r.notInDictionary()).containsExactly("TB_DEPT.OLD_NM");
        assertThat(SqlColumnExtractor.of(null, DICT).uses()).isEmpty();
        assertThat(SqlColumnExtractor.of("SELECT ( FROM WHERE (", DICT).uses()).isEmpty();
    }
}
