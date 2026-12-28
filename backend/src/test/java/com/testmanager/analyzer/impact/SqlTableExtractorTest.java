package com.testmanager.analyzer.impact;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class SqlTableExtractorTest {

    private static List<String> of(String sql, String type) {
        return SqlTableExtractor.of(sql, type).stream().map(u -> u.table() + ":" + u.access()).toList();
    }

    @Test
    void writeTargetIsWriteEverythingElseRead() {
        assertThat(of("INSERT INTO TB_ORDER (ID, NM) SELECT ?, NM FROM TB_CUST WHERE ID = ?", "INSERT"))
                .containsExactlyInAnyOrder("TB_ORDER:WRITE", "TB_CUST:READ");
        assertThat(of("UPDATE cms.TB_ORDER SET ST = ? WHERE ID IN (SELECT ORDER_ID FROM TB_ITEM)", "UPDATE"))
                .containsExactlyInAnyOrder("CMS.TB_ORDER:WRITE", "TB_ITEM:READ");
        assertThat(of("DELETE FROM TB_ORDER WHERE ID = ?", "DELETE")).containsExactly("TB_ORDER:WRITE");
        assertThat(of("MERGE INTO TB_STOCK s USING (SELECT ? AS ID FROM DUAL) x ON (s.ID = x.ID) "
                + "WHEN MATCHED THEN UPDATE SET s.QTY = s.QTY + 1", "MERGE")).containsExactly("TB_STOCK:WRITE");
        assertThat(of("SELECT a.* FROM TB_ORDER a JOIN TB_CUST b ON a.CID = b.ID LEFT JOIN TB_ITEM c ON c.OID = a.ID", "SELECT"))
                .containsExactlyInAnyOrder("TB_ORDER:READ", "TB_CUST:READ", "TB_ITEM:READ");
    }

    @Test
    void functionsAndLockColumnsAreNoTables() {
        // <<x>> makes the statement unparsable, so the names come from the patterns
        assertThat(of("SELECT EXTRACT(YEAR FROM SYSDATE) FROM TB_A A JOIN JSON_TABLE(V_IN, '$[*]') J ON <<x>> WHERE A.ID = ? FOR UPDATE OF A.ID", "SELECT"))
                .containsExactly("TB_A:READ");
        assertThat(of("INSERT INTO TB_B(ID) SELECT ID FROM TB_A WHERE <<x>>", "INSERT")).containsExactlyInAnyOrder("TB_B:WRITE", "TB_A:READ");
    }

    @Test
    void tablesOfChooseBranchesAreAllUsed() {
        assertThat(of("UPDATE TB_BEFORE TB_AFTER SET X = ? WHERE ID = ?", "UPDATE")).containsExactlyInAnyOrder("TB_BEFORE:WRITE", "TB_AFTER:WRITE");
        assertThat(of("INSERT INTO TB_A TB_B TB_C (ID) SELECT ID FROM TB_S TB_U", "INSERT")).containsExactlyInAnyOrder("TB_A:WRITE", "TB_B:WRITE",
                "TB_C:WRITE", "TB_S:READ", "TB_U:READ");
        assertThat(of("SELECT TB_O.ID FROM TB_ORDER TB_O WHERE TB_O.ID = ?", "SELECT")).containsExactly("TB_ORDER:READ");
    }

    @Test
    void ctesDynamicNamesAndUnparsableSql() {
        assertThat(of("WITH recent AS (SELECT * FROM TB_ORDER WHERE DT > ?) SELECT * FROM recent r JOIN TB_CUST c ON c.ID = r.CID", "SELECT"))
                .containsExactlyInAnyOrder("TB_ORDER:READ", "TB_CUST:READ");
        assertThat(of("SELECT * FROM ${tableName} WHERE ID = ?", "SELECT")).isEmpty();
        List<SqlTableExtractor.Use> odd = SqlTableExtractor.of("SELECT * FROM TB_ORDER WHERE <<broken>> AND X IN (SELECT 1 FROM TB_LOG)", "SELECT");
        assertThat(odd).extracting(SqlTableExtractor.Use::table).containsExactlyInAnyOrder("TB_ORDER", "TB_LOG");
        assertThat(odd).extracting(SqlTableExtractor.Use::rule).containsOnly("PATTERN");
        assertThat(SqlTableExtractor.of(null, "SELECT")).isEmpty();
        // PL/SQL block with several statements: every DML target is written
        assertThat(of("BEGIN UPDATE TB_NOTICE SET DEL_AT = 'Y' WHERE ID = ?; DELETE FROM TB_NOTICE_TARGET WHERE ID = ?; END;", "UPDATE"))
                .containsExactlyInAnyOrder("TB_NOTICE:WRITE", "TB_NOTICE_TARGET:WRITE");
    }
}
