package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.testgen.data.DefaultValueGenerator;
import com.testmanager.analyzer.testgen.data.InputAssembler;
import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.data.ParamSchemaBuilder;
import com.testmanager.analyzer.testgen.data.PiiGuard;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;

/** ParamSchemaBuilder / DefaultValueGenerator / InputAssembler / PiiGuard (step4 8장, 21.1). */
class TestGenDataTest {

    @Test
    void dtoIsFlattenedWithAnnotations() {
        ParamSchema s = ParamSchemaBuilder.build(TestGenFixtures.vacctIssue(), List.of());
        assertThat(s.nodes()).extracting(ParamSchema.Node::path).containsExactly("courtCode", "amount", "acctNo");
        assertThat(s.byPath("courtCode").required()).isTrue();
        assertThat(s.byPath("amount").type()).isEqualTo("integer");
        assertThat(s.byPath("amount").required()).isTrue();
        assertThat(s.byPath("acctNo").required()).isFalse();
        assertThat(s.byPath("courtCode").id()).isEqualTo("P1");
        assertThat(s.resolve("req.courtCode")).isEqualTo("courtCode");
        assertThat(String.valueOf(s.jsonSchema().get("required"))).isEqualTo("[courtCode, amount]");
        // round trip through the stored JSON schema
        ParamSchema back = ParamSchema.fromJson(s.jsonSchema());
        assertThat(back.nodes()).extracting(ParamSchema.Node::path).containsExactly("courtCode", "amount", "acctNo");
        assertThat(back.byPath("amount").required()).isTrue();
    }

    @Test
    void mapParameterTakesScreenKeysAndConstraints() {
        ParamSchema s = ParamSchemaBuilder.build(TestGenFixtures.cosyRestde(), List.of());
        assertThat(s.nodes()).extracting(ParamSchema.Node::path).containsExactly("restdeDe", "restdeNm", "restdeSeCode");
        ParamSchema.Node de = s.byPath("restdeDe");
        assertThat(de.required()).isTrue();
        assertThat(de.maxLength()).isEqualTo(8);
        assertThat(de.label()).isEqualTo("휴일일자");
        assertThat(de.source()).isEqualTo("SCREEN");
    }

    @Test
    void mapWithoutScreenFallsBackToSqlBinds() {
        TestGenFacts f = TestGenFixtures.cosyRestde();
        f.getUiCalls().clear();
        ParamSchema s = ParamSchemaBuilder.build(f, List.of("restdeDe", "param.restdeNm"));
        assertThat(s.nodes()).extracting(ParamSchema.Node::path).containsExactly("restdeDe", "restdeNm");
        assertThat(s.warnings()).anyMatch(w -> w.startsWith("W3:"));
    }

    @Test
    void unannotatedParametersFollowSpringImplicitBinding() {
        TestGenFacts f = TestGenFixtures.vacctIssue();
        f.getParams().clear();
        String vo = "com.example.vacct.dto.IssueReq";
        f.getParams().add(new TestGenFacts.Param(1, "entity", "IssueReq", vo, "NONE", null, false, null));
        f.getParams().add(new TestGenFacts.Param(2, "entityList", "ArrayList<IssueReq>", "java.util.ArrayList", "NONE", null, false,
                List.of(Map.of("name", "CommandArray"))));
        f.getParams().add(new TestGenFacts.Param(3, "pageNo", "int", "int", "NONE", null, false, null));
        f.getParams().add(new TestGenFacts.Param(4, "request", "HttpServletRequest", "javax.servlet.http.HttpServletRequest", "NONE", null,
                false, null));
        f.getParams().add(new TestGenFacts.Param(5, "model", "ModelMap", "org.springframework.ui.ModelMap", "NONE", null, false, null));
        ParamSchema s = ParamSchemaBuilder.build(f, List.of());
        assertThat(s.nodes()).extracting(ParamSchema.Node::path).containsExactly("courtCode", "amount", "acctNo", "pageNo");
        assertThat(s.byPath("pageNo").type()).isEqualTo("integer");
        assertThat(s.warnings()).anyMatch(w -> w.startsWith("W3:") && w.contains("entityList"));
    }

    @Test
    void inheritedFieldsOnlyWhenSqlOrScreenUsesThem() {
        TestGenFacts f = TestGenFixtures.vacctIssue();
        String dto = "com.example.vacct.dto.IssueReq";
        String base = "com.example.common.CommonVO";
        f.getTypeFields().put(base, new java.util.ArrayList<>(List.of(
                new TestGenFacts.Field(base, 1, "sortSn", null, "String", "java.lang.String", false, null, List.of(), null),
                new TestGenFacts.Field(base, 2, "srchWrd", null, "String", "java.lang.String", false, null, List.of(), null),
                new TestGenFacts.Field(base, 3, "amount", null, "String", "java.lang.String", false, null, List.of(), null))));
        f.getTypeFields().put(dto, new java.util.ArrayList<>(f.getTypeFields().get(dto)));
        com.testmanager.analyzer.testgen.fact.FactCollector.mergeInherited(f.getTypeFields(), Map.of(dto, base));
        ParamSchema s = ParamSchemaBuilder.build(f, List.of("req.sortSn"));
        // own fields first, inherited sortSn (bound by SQL) added, srchWrd (unused) and the redeclared amount skipped
        assertThat(s.nodes()).extracting(ParamSchema.Node::path).containsExactly("courtCode", "amount", "acctNo", "sortSn");
    }

    @Test
    void stricterOfServerAndScreenLengthWins() {
        TestGenFacts f = TestGenFixtures.vacctIssue();
        String dto = "com.example.vacct.dto.IssueReq";
        f.getTypeFields().put(dto, List.of(new TestGenFacts.Field(dto, 1, "courtCode", null, "String", "java.lang.String", false, null,
                List.of(Map.of("name", "Size", "attrs", Map.of("max", List.of("20")))), "법원코드")));
        Map<String, TestGenFacts.Binding> b = new LinkedHashMap<>();
        b.put("courtCode", new TestGenFacts.Binding("courtCode", "FORM", null, null, 9L, "k", "input", "text", "법원", true, 10, "#courtCode",
                List.of(), "s"));
        f.getUiCalls().add(new TestGenFacts.UiCall(1, 1, "s", "s", "POST", "/x", "#btn", List.of(), null, null, b));
        ParamSchema s = ParamSchemaBuilder.build(f, List.of());
        assertThat(s.byPath("courtCode").maxLength()).isEqualTo(10);
        assertThat(s.byPath("courtCode").required()).isTrue();
        assertThat(s.warnings()).anyMatch(w -> w.contains("불일치"));
    }

    @Test
    void defaultValuesFollowNamesAndConstraints() {
        ParamSchema s = ParamSchemaBuilder.build(TestGenFixtures.cosyRestde(), List.of());
        Map<String, Object> v = DefaultValueGenerator.normal(s);
        assertThat(v.get("restdeDe")).isEqualTo(DefaultValueGenerator.TODAY);
        assertThat(v.get("restdeSeCode")).isEqualTo("01");
        assertThat(String.valueOf(v.get("restdeNm"))).endsWith("_TEST");
        assertThat(InputAssembler.validate(s, v, Set.of())).isEmpty();
        ParamSchema vac = ParamSchemaBuilder.build(TestGenFixtures.vacctIssue(), List.of());
        Map<String, Object> vv = DefaultValueGenerator.normal(vac);
        assertThat(vv.get("amount")).isEqualTo(10000L);
        assertThat(InputAssembler.validate(vac, vv, Set.of())).isEmpty();
    }

    @Test
    void assemblerAppliesOverridesOmitsAndRejectsBadAiValues() {
        ParamSchema s = ParamSchemaBuilder.build(TestGenFixtures.vacctIssue(), List.of());
        Map<String, Object> ai = new LinkedHashMap<>();
        ai.put("courtCode", "SEOUL_TEST");
        ai.put("amount", "many");            // wrong type → rejected
        ai.put("unknown", 1);                // not in schema → rejected
        InputAssembler.Result r = InputAssembler.assemble(s, Map.of("acctNo", "VA_TEST"), Set.of(), ai, PiiGuard.standard());
        assertThat(r.flat()).containsEntry("courtCode", "SEOUL_TEST").containsEntry("acctNo", "VA_TEST").containsEntry("amount", 10000L);
        assertThat(r.aiRejected()).hasSize(2);
        InputAssembler.Result miss = InputAssembler.assemble(s, Map.of(), Set.of("courtCode"), null, PiiGuard.standard());
        assertThat(miss.flat()).doesNotContainKey("courtCode");
        assertThat(InputAssembler.validate(s, miss.flat(), Set.of())).anyMatch(e -> e.startsWith("courtCode"));
        assertThat(InputAssembler.validate(s, miss.flat(), Set.of("courtCode"))).isEmpty();
    }

    @Test
    void nestAndFlattenAreInverse() {
        Map<String, Object> flat = new LinkedHashMap<>();
        flat.put("vo.a", 1);
        flat.put("vo.b", "x");
        flat.put("items[0].name", "n");
        Map<String, Object> nested = InputAssembler.nest(flat);
        assertThat(nested).containsKeys("vo", "items");
        assertThat(InputAssembler.flatten(nested)).isEqualTo(flat);
    }

    @Test
    void piiGuardReplacesRealLookingValues() {
        PiiGuard g = new PiiGuard(List.of("\\d{3}-\\d{2}-\\d{6}"));
        assertThat(g.sanitize("x", "주민 800101-1234567")).isEqualTo("주민 " + PiiGuard.RESERVED_RRN);
        assertThat(g.sanitize("card", "4111-1111-1111-1111")).isEqualTo("9999000000000000");
        assertThat(g.sanitize("card", "1234-5678-9012-3456")).isEqualTo("1234-5678-9012-3456"); // Luhn invalid: not a card
        assertThat(g.sanitize("tel", "010-1234-5678")).isEqualTo(PiiGuard.RESERVED_PHONE);
        assertThat(g.sanitize("mail", "hong@corp.co.kr")).isEqualTo(PiiGuard.RESERVED_EMAIL);
        assertThat(g.sanitize("acct", "110-23-456789")).isEqualTo(PiiGuard.RESERVED_ACCOUNT);
        assertThat(g.sanitize("password", "secret1")).isEqualTo("${secret:password}");
        assertThat(g.sanitize("x", "${today}")).isEqualTo("${today}");
        Object same = "SEOUL_TEST";
        assertThat(g.sanitize("courtCode", same)).isSameAs(same);
        assertThat(PiiGuard.mask("call 010-1234-5678 or a@b.com")).isEqualTo("call [PHONE] or [EMAIL]");
    }
}
