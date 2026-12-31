package com.testmanager.analyzer.target;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.testgen.gen.Spec;

class ApiCasesTest {

    private static ApiCases.Param q(String name, String type, boolean required) {
        return new ApiCases.Param(name, "QUERY", type, required);
    }

    @Test
    void listApi() {
        List<Spec.Case> c = ApiCases.of(new ApiCases.Input("GET /a", "GET", "/a,/a/search",
                List.of(q("type", "String", false), q("keyword", "String", false), q("page", "int", false)), null, null));
        assertThat(c).extracting(Spec.Case::getTcKey).containsExactly("U:API:NORMAL", "U:API:NO_LOGIN", "U:API:AUTH", "U:API:TYPE:page", "U:API:LONG:keyword");
        assertThat(c.get(0).getSteps().get(0).getTarget()).containsEntry("url", "/a").doesNotContainKey("required");
        assertThat(c.get(1).getSteps().get(0).getTarget()).containsEntry("anonymous", true);
        assertThat(c.get(2).getHeader()).containsEntry("testCategory", "AUTH");
    }

    @Test
    void detailApiTakesARealKeyForTheNormalCaseOnly() {
        Map<String, Object> pick = Map.of("mode", "PICK_EXISTING");
        List<Spec.Case> c = ApiCases.of(new ApiCases.Input("GET /x", "GET", "/{scope:m|s}/{id}/detail",
                List.of(new ApiCases.Param("scope", "PATH", "String", true), new ApiCases.Param("id", "PATH", "String", true), q("day", "String", true)),
                pick, "T.ID"));
        assertThat(c).extracting(Spec.Case::getTcKey).contains("U:API:NOT_FOUND", "U:API:MISSING:day");
        assertThat(c.get(0).getDataPrep()).isEqualTo(pick);
        assertThat(c.get(0).getSteps().get(0).getTarget().get("required")).isEqualTo(List.of("id", "day"));
        assertThat(c.get(0).getSteps().get(0).getInput()).containsEntry("scope", "m").containsEntry("id", null);
        Spec.Case missing = c.stream().filter(x -> x.getTcKey().endsWith("MISSING:day")).findFirst().orElseThrow();
        assertThat(missing.getSteps().get(0).getInput()).containsEntry("id", "TM_NOT_EXIST").doesNotContainKey("day");
        assertThat(missing.getDataPrep()).isNull();
    }

    @Test
    void readsKeyColumnsFromTheSelect() {
        KeyColumns.Hit h = KeyColumns.find("SELECT A.X FROM TB_LOG A LEFT JOIN TB_CODE C ON C.CODE_ID = A.KIND WHERE A.BATCH_ID = #{batchId} "
                + "AND A.SN = #{q.sequence,jdbcType=NUMERIC} AND C.G = #{id}", List.of("batchId", "sequence"));
        assertThat(h.columns()).containsEntry("batchId", "BATCH_ID").containsEntry("sequence", "SN");
        assertThat(h.pick().get("sql")).isEqualTo("SELECT BATCH_ID, SN FROM TB_LOG WHERE BATCH_ID IS NOT NULL AND SN IS NOT NULL ORDER BY 1 FETCH FIRST 1 ROWS ONLY");
        assertThat(KeyColumns.find("SELECT 1 FROM T WHERE GROUP_ID = #{groupId}", List.of("id")).columns()).containsEntry("id", "GROUP_ID");
        assertThat(KeyColumns.find("SELECT 1 FROM T WHERE AGENT_USER_ID = #{suserId}", List.of("id"))).isNull(); // the logged-in user
        assertThat(KeyColumns.find("SELECT 1 FROM F WHERE UNITY_ID = #{unityId} AND FILE_ID = #{fileId}", List.of("id", "fileId"))).isNull();
        assertThat(KeyColumns.find("SELECT 1 FROM A X JOIN B Y ON X.I = Y.I WHERE X.I = #{a} AND Y.J = #{b}", List.of("a", "b"))).isNull(); // two tables: no pair
    }
}
