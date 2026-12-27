package com.testmanager.analyzer.testgen.sql;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** INSERT … SELECT, PL/SQL blocks and dynamic table choices found in the newcpms mappers. */
class SqlBlockTest {

    static final DmlStructureParser P = DmlStructureParser.standard();

    static List<String> statements(DmlStructure d) {
        return d.statements().stream().map(x -> x.dmlType() + " " + x.table()).toList();
    }

    @Test
    void readsInsertSelect() {
        DmlStructure d = P.parse("INSERT INTO TB_A (PLAN_ID, NM) SELECT #{planId}, B.NM FROM TB_B B WHERE B.USE_AT = 'Y'");
        assertThat(d.status()).isEqualTo("OK");
        assertThat(d.dmlType()).isEqualTo("INSERT_SELECT");
        assertThat(d.table()).isEqualTo("TB_A");
        assertThat(d.multiRow()).isTrue();
        assertThat(d.columns().get(0).kind()).isEqualTo(DmlStructure.Kind.BIND);
        assertThat(d.columns().get(0).path()).isEqualTo("planId");

        DmlStructure union = P.parse("INSERT INTO TB_A (PLAN_ID) SELECT ID FROM TB_B UNION ALL SELECT ID FROM TB_C");
        assertThat(union.dmlType()).isEqualTo("INSERT_SELECT");
        assertThat(union.columns()).extracting(DmlStructure.ColumnValue::column).containsExactly("PLAN_ID");
        assertThat(P.parse("INSERT INTO TB_A SELECT * FROM TB_B").table()).isEqualTo("TB_A");
    }

    @Test
    void readsEveryStatementOfABlock() {
        DmlStructure d = P.parse("""
                BEGIN
                /** 삭제; 후 복사 */
                DELETE FROM TB_A WHERE PLAN_ID = #{planId};
                -- it's a comment; not SQL
                UPDATE TB_B SET NM = 'a;DELETE FROM TB_X' WHERE ID = #{id};
                INSERT INTO TB_C (ID) SELECT ID FROM TB_D;
                MERGE INTO TB_E t USING DUAL ON (t.ID = #{id}) WHEN MATCHED THEN UPDATE SET t.NM = #{nm}
                  WHEN NOT MATCHED THEN INSERT (ID, NM) VALUES (#{id}, #{nm});
                END;""");
        assertThat(statements(d)).containsExactly("DELETE TB_A", "UPDATE TB_B", "INSERT_SELECT TB_C", "MERGE TB_E");
        assertThat(d.usable()).isFalse(); // no query of one statement stands for the whole block
        assertThat(d.message()).contains("DELETE 1건", "INSERT 1건");
        VerifySqlSynthesizer.Query q = VerifySqlSynthesizer.synthesize(d,
                new VerifySqlSynthesizer.Options(true, Set.of(), List.of(), Set.of(), p -> p, 100));
        assertThat(q.built()).isFalse();
        assertThat(q.warning()).contains("여러 SQL을 묶은 블록").contains("수동 작성");
    }

    @Test
    void blockOfOneStatementIsThatStatement() {
        DmlStructure d = P.parse("BEGIN DELETE FROM TB_A WHERE ID = #{id}; END;");
        assertThat(d.usable()).isTrue();
        assertThat(d.dmlType()).isEqualTo("DELETE");
        assertThat(d.where()).extracting(DmlStructure.ColumnValue::path).containsExactly("id");
    }

    @Test
    void readsStatementsInsideControlFlow() {
        DmlStructure d = P.parse("""
                DECLARE V_IN CLOB := #{payload,jdbcType=CLOB};
                CURSOR C1 IS SELECT ID FROM TB_X FOR UPDATE;
                BEGIN
                FOR r IN (SELECT ID FROM TB_X) LOOP
                  IF r.ID IS NULL THEN
                    INSERT INTO TB_A (ID) VALUES (SEQ_A.NEXTVAL);
                  ELSE
                    UPDATE TB_A SET NM = r.NM WHERE ID = r.ID;
                  END IF;
                END LOOP;
                END;""");
        assertThat(statements(d)).containsExactly("INSERT TB_A", "UPDATE TB_A");
        // one statement in a loop is not a plain single statement
        assertThat(P.parse("BEGIN FOR r IN (SELECT 1 A FROM DUAL) LOOP DELETE FROM TB_A WHERE ID = r.A; END LOOP; END;").usable())
                .isFalse();
        assertThat(P.parse("BEGIN PKG_X.RUN(#{id}); END;").status()).isEqualTo("FAILED");
    }

    @Test
    void readsDynamicTableChoice() {
        DmlStructure d = P.parse("DELETE FROM\nTB_A\nTB_B\nTB_C\nWHERE ID = #{id} AND\nA_SN\nB_SN\n= #{sn}");
        assertThat(statements(d)).containsExactly("DELETE TB_A", "DELETE TB_B", "DELETE TB_C");
        DmlStructure ins = P.parse("INSERT INTO TB_A TB_B TB_C (ID, A_SN B_SN, A_AMOUNT) VALUES (#{id}, #{sn}, #{a} #{b})");
        assertThat(ins.statements()).hasSize(3);
        assertThat(ins.statements().get(0).columns()).extracting(DmlStructure.ColumnValue::column)
                .containsExactly("ID", "A_SN", "B_SN", "A_AMOUNT");
        DmlStructure up = P.parse("UPDATE TB_A TB_B TB_C SET NM = #{nm}, A_AMOUNT = NVL(#{a}, '0') B_NM = #{b} WHERE ID = #{id}");
        assertThat(up.statements().get(0).columns()).extracting(DmlStructure.ColumnValue::column)
                .containsExactly("NM", "A_AMOUNT", "B_NM");
    }
}
