package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.testgen.naming.BizCodeResolver;
import com.testmanager.analyzer.testgen.naming.IdAllocator;
import com.testmanager.analyzer.testgen.sql.DmlStructure;
import com.testmanager.analyzer.testgen.sql.DmlStructureParser;
import com.testmanager.analyzer.testgen.sql.SqlGuard;
import com.testmanager.analyzer.testgen.sql.VerifySqlSynthesizer;

/** DmlStructureParser / VerifySqlSynthesizer / SqlGuard / naming (step4 21.1). */
class TestGenSqlTest {

    static final DmlStructureParser P = DmlStructureParser.standard();

    static VerifySqlSynthesizer.Options opt(boolean reflected, Set<String> pk) {
        return new VerifySqlSynthesizer.Options(reflected, pk, VerifySqlSynthesizer.auditPatterns(List.of("*_REG_DT", "REG_*", "FRST_REGIST_*")),
                Set.of(), p -> p, 100);
    }

    @Test
    void parsesDmlKindsAndClassifiesValues() {
        DmlStructure ins = P.parse("INSERT INTO TB_RESTDE (RESTDE_NO, RESTDE_DE, USE_AT, FRST_REGIST_PNTTM, NM) "
                + "VALUES (SEQ_RESTDE.NEXTVAL, #{restdeVO.restdeDe,jdbcType=VARCHAR}, 'Y', SYSDATE, ${nm})");
        assertThat(ins.status()).isEqualTo("OK");
        assertThat(ins.table()).isEqualTo("TB_RESTDE");
        assertThat(ins.columns()).extracting(DmlStructure.ColumnValue::kind).containsExactly(DmlStructure.Kind.GENERATED,
                DmlStructure.Kind.BIND, DmlStructure.Kind.LITERAL, DmlStructure.Kind.GENERATED, DmlStructure.Kind.UNSAFE);
        assertThat(ins.columns().get(1).path()).isEqualTo("restdeVO.restdeDe");
        DmlStructure up = P.parse("UPDATE TB_VACCT a SET a.STAT_CD = #{status} WHERE a.ACCT_NO = #{acctNo} AND a.DEL_YN = 'N'");
        assertThat(up.dmlType()).isEqualTo("UPDATE");
        assertThat(up.where()).extracting(DmlStructure.ColumnValue::column).containsExactly("ACCT_NO", "DEL_YN");
        DmlStructure del = P.parse("DELETE FROM TB_VACCT WHERE ACCT_NO = #{acctNo}");
        assertThat(del.dmlType()).isEqualTo("DELETE");
        DmlStructure merge = P.parse("MERGE INTO TB_X t USING DUAL ON (t.ID = #{id}) WHEN MATCHED THEN UPDATE SET t.NM = #{nm} "
                + "WHEN NOT MATCHED THEN INSERT (ID, NM) VALUES (#{id}, #{nm})");
        assertThat(merge.dmlType()).isEqualTo("MERGE");
        assertThat(P.parse("INSERT ALL INTO TB_A (A) VALUES (#{a}) INTO TB_B (B) VALUES (#{b}) SELECT 1 FROM DUAL").status())
                .isNotEqualTo("FAILED");                      // JSqlParser gap → fallback tokenizer
        assertThat(P.parse("this is not sql").usable()).isFalse();
    }

    @Test
    void synthesizesKeyedSelectsAndCounts() {
        DmlStructure ins = P.parse("INSERT INTO TB_VACCT (ACCT_NO, COURT_CODE, AMOUNT, STAT_CD, REG_DT) "
                + "VALUES (#{acctNo}, #{courtCode}, #{amount}, '01', SYSDATE)");
        VerifySqlSynthesizer.Query q = VerifySqlSynthesizer.synthesize(ins, opt(true, Set.of()));
        assertThat(q.sql()).contains("WHERE ACCT_NO = :acctNo").endsWith("FETCH FIRST 100 ROWS ONLY");
        assertThat(q.guard().ok()).isTrue();
        assertThat(q.confidence()).isEqualTo("MEDIUM");
        VerifySqlSynthesizer.Query pk = VerifySqlSynthesizer.synthesize(ins, opt(true, Set.of("ACCT_NO")));
        assertThat(pk.confidence()).isEqualTo("HIGH");
        VerifySqlSynthesizer.Query none = VerifySqlSynthesizer.synthesize(ins, opt(false, Set.of()));
        assertThat(none.sql()).startsWith("SELECT COUNT(*) AS CNT");
        DmlStructure del = P.parse("DELETE FROM TB_VACCT WHERE ACCT_NO = #{acctNo}");
        assertThat(VerifySqlSynthesizer.synthesize(del, opt(true, Set.of())).expectedResult()).contains("삭제");
        DmlStructure noKey = P.parse("INSERT INTO TB_LOG (MSG_CD, REG_DT) VALUES ('X', SYSDATE)");
        VerifySqlSynthesizer.Query w4 = VerifySqlSynthesizer.synthesize(noKey, opt(true, Set.of()));
        assertThat(w4.built()).isFalse();
        assertThat(w4.warning()).contains("수동");
    }

    @Test
    void guardBlocksUnsafeSql() {
        Set<String> t = Set.of("TB_VACCT");
        assertThat(SqlGuard.check("SELECT ACCT_NO FROM TB_VACCT WHERE ACCT_NO = :a", t, Set.of("a"), 100).ok()).isTrue();
        assertThat(SqlGuard.check("SELECT 1 FROM TB_VACCT; DELETE FROM TB_VACCT", t, null, 100).ok()).isFalse();
        assertThat(SqlGuard.check("DELETE FROM TB_VACCT", t, null, 100).ok()).isFalse();
        assertThat(SqlGuard.check("SELECT * FROM TB_VACCT FOR UPDATE", t, null, 100).ok()).isFalse();
        assertThat(SqlGuard.check("SELECT * FROM TB_VACCT@LINK", t, null, 100).ok()).isFalse();
        assertThat(SqlGuard.check("SELECT * FROM ALL_TABLES", Set.of(), null, 100).ok()).isFalse();
        assertThat(SqlGuard.check("SELECT DBMS_RANDOM.VALUE FROM TB_VACCT", t, null, 100).ok()).isFalse();
        assertThat(SqlGuard.check("SELECT DBMS_RANDOM.VALUE() FROM TB_VACCT", t, null, 100).ok()).isFalse();
        assertThat(SqlGuard.check("SELECT SYSDATE, a.ACCT_NO FROM TB_VACCT a", t, null, 100).ok()).isTrue();
        assertThat(SqlGuard.check("SELECT * FROM TB_OTHER", t, null, 100).ok()).isFalse();
        assertThat(SqlGuard.check("SELECT * FROM TB_VACCT WHERE A = :x", t, Set.of(), 100).ok()).isFalse();
        assertThat(SqlGuard.check("SELECT * FROM TB_VACCT WHERE A = '${x}'", t, null, 100).ok()).isFalse();
        assertThat(SqlGuard.check("SELECT A FROM TB_VACCT", t, null, 100).sql()).endsWith("FETCH FIRST 100 ROWS ONLY");
    }

    @Test
    void bizCodeAndIds() {
        BizCodeResolver.Target t = new BizCodeResolver.Target("K", "/api/v1/vacct/issue", "com.x.VirtualAccountController", null, null);
        assertThat(BizCodeResolver.resolve(t, List.of()).bizCode()).isEqualTo("VACCT");
        assertThat(BizCodeResolver.resolve(t, List.of()).needsReview()).isTrue();
        BizCodeResolver.Rule rule = new BizCodeResolver.Rule(1, "VA", "가상계좌", "URL_PREFIX", "/api/v1/vacct", 10, "lee", true);
        assertThat(BizCodeResolver.resolve(t, List.of(rule)).source()).isEqualTo("RULE");
        assertThat(BizCodeResolver.resolve(new BizCodeResolver.Target("K", "/api/v1/vacct", null, null, "OLD"), List.of(rule)).bizCode())
                .isEqualTo("OLD");
        assertThat(BizCodeResolver.resolve(new BizCodeResolver.Target("K", null, "com.x.ApiController", null, null), List.of()).bizCode())
                .isEqualTo("API");
        assertThat(BizCodeResolver.resolve(new BizCodeResolver.Target("K", "/{id}", null, null, null), List.of()).bizCode()).isEqualTo("GEN");
        assertThat(BizCodeResolver.infer("/restde/save.do", null)).isEqualTo("RESTDE");
        assertThat(BizCodeResolver.infer(null, "com.x.VirtualAccountController")).isEqualTo("VIRTUALACC");
        assertThat(IdAllocator.scenarioId("VACCT", 1)).isEqualTo("VACCT_001");
        assertThat(IdAllocator.scenarioId("VACCT", 1000)).isEqualTo("VACCT_1000");
        assertThat(IdAllocator.tcId("VACCT", "VACCT_001", 1)).isEqualTo("VACCT_VACCT_001_CASE_01");
        assertThat(IdAllocator.tcId("VACCT", "VACCT_001", 100)).isEqualTo("VACCT_VACCT_001_CASE_100");
    }
}
