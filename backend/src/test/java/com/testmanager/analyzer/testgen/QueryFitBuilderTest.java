package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.testgen.data.ParamSchema;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;
import com.testmanager.analyzer.testgen.gen.QueryFitBuilder;
import com.testmanager.analyzer.testgen.sql.DataFitSqlTest;

/** Where the parameters of the screen's SELECT come from: same-name input, the service's map / setter, the login user. */
class QueryFitBuilderTest {

    static final String SERVICE = """
            public Inbox inbox(String actor, InboxSearch search) {
                String year = Objects.toString(search.year(), "");
                var kinds = supportedKinds();
                var q = new HashMap<String, Object>(Map.<String, Object>of(
                        "suserId", actor,
                        "pageTy", "WT",
                        "srchYy", year,
                        "kind", Objects.toString(search.kind(), ""),
                        "field", field,
                        "supportedKinds", kinds));
                vo.setKeyword(search.getWord());
                return mapper.inbox(q);
            }
            """;

    @Test
    @SuppressWarnings("unchecked")
    void bindsFromTheServiceCode() throws Exception {
        TestGenFacts f = new TestGenFacts();
        f.getSnippets().put(1L, SERVICE);
        String key = "app.Inbox.inbox";
        f.getSqls().put(key, new TestGenFacts.Sql(key, "SELECT", "SELECT 1 FROM DUAL", true, false, null, DataFitSqlTest.template()));
        f.getSteps().add(new TestGenFacts.Step(1, 1, "h", null, 1, 1L, "Mapper", "inbox", "SQL", "MAPPER", key, "SELECT", List.of("TB_SIGN"),
                null, null, false, null, null, "inbox"));
        ParamSchema schema = ParamSchema.fromJson(Map.of("type", "object", "properties", Map.of(
                "year", Map.of("type", "string"), "kind", Map.of("type", "string"), "word", Map.of("type", "string"))));

        Map<String, Object> fit = QueryFitBuilder.build(f, schema);
        assertThat(fit).containsEntry("mode", "FIT_QUERY").containsEntry("sqlKey", key);
        Map<String, Map<String, Object>> b = (Map<String, Map<String, Object>>) fit.get("binds");
        assertThat(b.get("suserId")).containsEntry("login", true);
        assertThat(b.get("pageTy")).containsEntry("const", "WT");
        assertThat(b.get("srchYy")).containsEntry("input", "year");
        assertThat(b.get("kind")).containsEntry("input", "kind");
        assertThat(b.get("keyword")).containsEntry("input", "word");
        assertThat(b).doesNotContainKeys("supportedKinds", "offset", "limit");
        assertThat(String.valueOf(fit.get("note"))).contains("year→srchYy");
    }
}
