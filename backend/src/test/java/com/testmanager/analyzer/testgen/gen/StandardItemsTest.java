package com.testmanager.analyzer.testgen.gen;

import static org.assertj.core.api.Assertions.assertThat;

import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class StandardItemsTest {

    @Test
    void entityWordsAndSidePatterns() {
        TestGenFacts f = new TestGenFacts();
        f.setUrlPath("/cpcl/sataplcnt/delete.do");
        f.setEntryClassFqn("x.y.CpclSatAplcntController");
        assertThat(VerifyScope.entityWords(f)).contains("cpcl", "sataplcnt", "cpclsataplcnt");
        assertThat(VerifyScope.matches("TB_COCM_FILE", List.of())).isTrue();
        assertThat(VerifyScope.matches("TB_COSY_SANCTN_USER", List.of())).isTrue();
        assertThat(VerifyScope.matches("TB_CPCL_SAT_APLCNT", List.of())).isFalse();
        assertThat(VerifyScope.compact("CPMS.TB_CPCL_SAT_APLCNT")).isEqualTo("cpclsataplcnt");
    }

    @Test
    void requirementsFromDefinitionDocumentsMatchByControllerMenuAndScreenFile() {
        List<Map<String, Object>> reqs = List.of(
                Map.of("reqId", "BE-CpclSatAplcnt", "matchPattern", ".CpclSatAplcntController|/cpcl/sataplcnt/list.do"),
                Map.of("reqId", "BE-CpclSatAplcntMng", "matchPattern", ".CpclSatAplcntMngController"),
                Map.of("reqId", "FE-CNF_060401", "matchPattern", "CNF_060401|/CpclSatAplcntList.jsp"),
                Map.of("reqId", "FE-CpclSatAplcntModify_common", "matchPattern", "/CpclSatAplcntModify.jsp"),
                Map.of("reqId", "FE-OTHER", "matchPattern", "CNF_060402"));
        TestGenFacts f = new TestGenFacts();
        f.setUrlPath("/cpcl/sataplcnt/delete.do");
        f.setEntryClassFqn("com.tyli.cpms.cpcl.sataplcnt.CpclSatAplcntController");
        f.setScreenEvidence(new TestGenFacts.ScreenEvidence(82L, "BUTTON", "WEB-INF/jsp/cpcl/sataplcnt/CpclSatAplcntModify.jsp", 10,
                null, null, null, null, null, null, null, null, false));
        assertThat(HeaderBuilder.matchRequirements(f, reqs, "신고 대상자 관리 · 삭제", "CNF_060401"))
                .containsExactly("BE-CpclSatAplcnt", "FE-CNF_060401", "FE-CpclSatAplcntModify_common");
        // relink of a stored scenario: flow key class, TC menu IDs, screen path text
        assertThat(HeaderBuilder.matchRequirements("com.tyli.cpms.cpcl.sataplcnt.CpclSatAplcntMngController\nCNF_060402", reqs))
                .containsExactly("BE-CpclSatAplcntMng", "FE-OTHER");
        assertThat(HeaderBuilder.matchRequirements((String) null, reqs)).isEmpty();
    }

    @Test
    void priorityCapAndCategory() {
        assertThat(HeaderBuilder.priority(CaseCandidateDeriver.NORMAL, "H")).isEqualTo("H");
        assertThat(HeaderBuilder.priority(CaseCandidateDeriver.EXCEPTION, "L")).isEqualTo("L");
        assertThat(HeaderBuilder.priority(CaseCandidateDeriver.NORMAL, "L")).isEqualTo("M");
        assertThat(HeaderBuilder.maxCases(8, "H", 1.5, 0.75)).isEqualTo(12);
        assertThat(HeaderBuilder.maxCases(8, "L", 1.5, 0.75)).isEqualTo(6);
        assertThat(HeaderBuilder.maxCases(30, "H", 1.5, 0.75)).isEqualTo(20);
        assertThat(HeaderBuilder.category("X:abc123def456:NOT_FOUND", "EXCEPTION")).isEqualTo("NOT_FOUND");
        assertThat(HeaderBuilder.category("X:abc123def456:EXT_FAIL", "EXCEPTION")).isEqualTo("EXT_FAIL");
        assertThat(HeaderBuilder.category("E:acctNo:REQUIRED", "EXCEPTION")).isEqualTo("INPUT_ERROR");
        assertThat(HeaderBuilder.category("B:amount:MAX", "BOUNDARY")).isEqualTo("BOUNDARY");
    }

    @Test
    void dataPrepKeyFallsBackToColumnName() {
        assertThat(DataPrepBuilder.camel("APLCNT_USER_ID")).isEqualTo("aplcntUserId");
        assertThat(DataPrepBuilder.camel("T.SORT_SN")).isEqualTo("sortSn");
        com.testmanager.analyzer.testgen.data.ParamSchema schema = com.testmanager.analyzer.testgen.data.ParamSchema.fromJson(Map.of(
                "properties", Map.of("aplcntUserId", Map.of("type", "string"), "aplcntRmArr", Map.of("type", "array"))));
        assertThat(DataPrepBuilder.byColumnName(schema, "APLCNT_USER_ID")).isEqualTo("aplcntUserId");
        assertThat(DataPrepBuilder.byColumnName(schema, "DEPT_CD")).isNull();
    }

    @Test
    void dataPrepSql() {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("sortSn", "SORT_SN");
        DataPrepBuilder.Prep p = new DataPrepBuilder.Prep("TB_CPCL_SAT_APLCNT", "UPDATE", keys,
                List.of("SYS_SE = 'A'"), "DEL_YN", "Y", "h", 1);
        assertThat(p.softDelete()).isTrue();
        String pick = p.sql(false);
        assertThat(pick).contains("SELECT SORT_SN", "FROM TB_CPCL_SAT_APLCNT", "SYS_SE = 'A'",
                "(DEL_YN IS NULL OR DEL_YN <> 'Y')", "SORT_SN IS NOT NULL", "FETCH FIRST 1 ROWS ONLY");
        assertThat(p.sql(true)).contains("DEL_YN = 'Y'");
        Map<String, Object> spec = p.spec(true);
        assertThat(spec).containsEntry("mode", "PICK_PROCESSED").containsEntry("table", "TB_CPCL_SAT_APLCNT");
        assertThat(spec.get("map")).isEqualTo(keys);
    }
}
