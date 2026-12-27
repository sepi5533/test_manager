package com.testmanager.analyzer.testgen.gen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.testgen.TestGenFixtures;
import com.testmanager.analyzer.testgen.data.ParamSchemaBuilder;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.sql.DmlStructureParser;

/** The risk level counts every statement of a mapper SQL, not only a text that is one statement. */
class CompoundSqlRiskTest {

    static HeaderBuilder.Profile profile(String sql) {
        TestGenFacts f = TestGenFixtures.cosyRestde();
        String key = "egov.restde.RestdeDAO.insertRestde";
        f.getSqls().put(key, new TestGenFacts.Sql(key, "INSERT", sql, false, false, null));
        QueryPlanner.Plan plan = QueryPlanner.plan(f, ParamSchemaBuilder.build(f, Set.of()), List.of(), 100, DmlStructureParser.standard());
        return HeaderBuilder.profile(f, plan, VerifyScope.classify(f, plan, List.of()));
    }

    @Test
    void deleteInABlockIsHigh() {
        HeaderBuilder.Profile p = profile("BEGIN DELETE FROM TB_RESTDE WHERE NO = #{no}; INSERT INTO TB_RESTDE (NO) VALUES (#{no}); END;");
        assertThat(p.risk()).isEqualTo("H");
        assertThat(p.riskReasons()).contains("데이터 삭제");
    }

    @Test
    void changesInABlockAreMediumAndCommonTablesDoNotCount() {
        HeaderBuilder.Profile p = profile("BEGIN UPDATE TB_RESTDE SET DEL_AT = 'Y' WHERE NO = #{no}; "
                + "DELETE FROM TB_CO_ATCH_FILE WHERE NO = #{no}; END;");
        assertThat(p.risk()).isEqualTo("M");
    }

    @Test
    void amountInABlockIsHighAndInsertSelectIsRated() {
        assertThat(profile("BEGIN UPDATE TB_RESTDE SET A = 1; UPDATE TB_RESTDE SET PAY_AMT = #{no}; END;").riskReasons())
                .contains("금액 컬럼 변경");
        assertThat(profile("INSERT INTO TB_RESTDE (NO) SELECT NO FROM TB_OTHER").risk()).isEqualTo("M");
    }
}
