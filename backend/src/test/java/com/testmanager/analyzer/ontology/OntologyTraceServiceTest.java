package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ontology.OntologyGraph.Entity;
import com.testmanager.analyzer.ontology.OntologyTraceService.Column;
import com.testmanager.analyzer.ontology.OntologyTraceService.Columns;
import com.testmanager.analyzer.ontology.OntologyTraceService.DataSpec;

/** CQ-03, 04, 09, 10, 11, 12: each with something found, with nothing, and with something that cannot be told. */
class OntologyTraceServiceTest {

    private final List<Entity> entities = new ArrayList<>();
    private final List<Object[]> links = new ArrayList<>();

    private Entity add(String cls, String key, Map<String, Object> props) {
        Entity e = new Entity(entities.size() + 1, cls, key, key.substring(key.lastIndexOf(':') + 1), props);
        entities.add(e);
        return e;
    }

    private void link(String rel, Entity a, Entity b) {
        link(rel, a, b, "-", "HIGH", "ASSERTED");
    }

    private void link(String rel, Entity a, Entity b, String q, String conf, String status) {
        links.add(new Object[] {rel, a.id(), b.id(), q, conf, status});
    }

    private OntologyGraph graph() {
        return new OntologyGraph(entities, links);
    }

    private static List<Map<String, Object>> list(Map<String, Object> m, String k) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> l = (List<Map<String, Object>>) m.get(k);
        return l;
    }

    // ------------------------------------------------------------------ CQ-03

    private final Entity table = add("DbTable", "table:LCS:O.T", Map.of("rawName", "T"));

    private Entity sql(String name, String type) {
        return add("SqlStatement", "sql:s:" + name, Map.of("stmtType", type));
    }

    @Test
    void readersOfAWrittenTableAreAffected() {
        Entity insert = sql("ins", "INSERT");
        Entity select = sql("sel", "SELECT");
        Entity flow = add("TransactionFlow", "flow:s:list", Map.of());
        link("writesTable", insert, table);
        link("readsTable", select, table);
        link("includesSql", flow, select);
        Map<String, Object> r = OntologyTraceService.tableReaders(graph(), table, null, new Columns(Map.of(), Map.of()));
        assertThat(r.get("answer")).isEqualTo("영향 있음");
        assertThat(list(r, "flows")).singleElement().satisfies(f -> assertThat(f).containsEntry("query", true).containsEntry("candidate", false));
    }

    @Test
    void anUpdateReachesOnlyTheReadersOfItsColumns() {
        Entity update = sql("upd", "UPDATE");
        Entity same = sql("same", "SELECT");
        Entity other = sql("other", "SELECT");
        Entity star = sql("star", "SELECT");
        link("writesTable", update, table);
        for (Entity q : List.of(same, other, star)) {
            Entity flow = add("TransactionFlow", "flow:s:" + q.name(), Map.of());
            link("readsTable", q, table);
            link("includesSql", flow, q);
        }
        Columns c = new Columns(Map.of(update.id(), Set.of("A")), Map.of(same.id(), Set.of("A", "B"), other.id(), Set.of("B")));
        Map<String, Object> r = OntologyTraceService.tableReaders(graph(), table, null, c);
        assertThat(list(r, "flows")).extracting(f -> f.get("name") + " " + f.get("candidate")).containsExactly("same false", "star true"); // its columns are unknown
        assertThat(list(r, "otherReaders")).extracting(x -> x.get("name")).containsExactly("other");
    }

    @Test
    void nobodyReadsTheTable() {
        link("writesTable", sql("ins", "INSERT"), table);
        assertThat(OntologyTraceService.tableReaders(graph(), table, null, new Columns(Map.of(), Map.of())).get("answer")).isEqualTo("영향 없음 확인");
        Entity dynamic = sql("dyn", "SELECT"); // may read any table
        link("limitsAnalysisOf", add("KnowledgeGap", "gap:s:1", Map.of("gapType", "SQL_DYNAMIC")), dynamic);
        Map<String, Object> r = OntologyTraceService.tableReaders(graph(), table, null, new Columns(Map.of(), Map.of()));
        assertThat(r).containsEntry("answer", "판단 불가").containsEntry("onlyCommonGaps", true);
    }

    // ------------------------------------------------------------------ CQ-04

    private Entity api() {
        return add("EntryPoint", "entry:s:GET /api/v1/items/{id}", Map.of("httpMethod", "GET", "url", "/api/v1/items/{id}"));
    }

    @Test
    void screensCallingAnApiBreak() {
        Entity api = api();
        Entity screen = add("Screen", "screen:s:Items", Map.of());
        link("callsApi", screen, api);
        Map<String, Object> r = OntologyTraceService.callers(graph(), api, Map.of(screen.id(), List.of(Map.of("name", "조회"))), true);
        assertThat(r.get("answer")).isEqualTo("영향 있음");
        assertThat(list(r, "screens").get(0).get("buttons")).isEqualTo(List.of(Map.of("name", "조회")));
    }

    @Test
    void anApiNoScreenCalls() {
        Entity api = api();
        assertThat(OntologyTraceService.callers(graph(), api, Map.of(), true).get("answer")).isEqualTo("영향 없음 확인");
        assertThat(OntologyTraceService.callers(graph(), api, Map.of(), false).get("answer")).isEqualTo("판단 불가"); // no screen analysis
        entities.add(new Entity(99, "KnowledgeGap", "gap:s:2", "ANY /api/v1/items/{*}", Map.of("gapType", "API_UNMATCHED")));
        link("limitsAnalysisOf", entities.get(entities.size() - 1), add("Screen", "screen:s:Other", Map.of()));
        assertThat(OntologyTraceService.callers(graph(), api, Map.of(), true).get("answer")).isEqualTo("판단 불가");
    }

    @Test
    void aScreenCallIsPlacedWhereItStarts() {
        Entity screen = new Entity(1, "Screen", "screen:s:Items", "Items", Map.of("filePath", "src/Items.tsx"));
        Entity old = new Entity(2, "KnowledgeGap", "gap:s:1", "GET ", Map.of("gapType", "API_UNMATCHED", "line", 56));
        Entity now = new Entity(3, "KnowledgeGap", "gap:s:2", "GET ", Map.of("gapType", "API_UNMATCHED", "filePath", "src/Files.tsx", "line", 33));
        assertThat(OntologyQueryService.gapFile(old, screen)).isEqualTo("src/Items.tsx");
        assertThat(OntologyQueryService.gapLine(old)).isNull(); // the line is in the shared wrapper, not in Items.tsx
        assertThat(OntologyQueryService.gapFile(now, screen)).isEqualTo("src/Files.tsx");
        assertThat(OntologyQueryService.gapLine(now)).isEqualTo(33);
    }

    @Test
    void anUnmatchedCallFitsByItsSegments() {
        Entity api = api();
        assertThat(OntologyTraceService.mayCall("{*} /api/v1/items/{*}", api)).isTrue();
        assertThat(OntologyTraceService.mayCall("POST /api/v1/items/{*}", api)).isFalse();
        assertThat(OntologyTraceService.mayCall("GET /api/v1/orders/{*}", api)).isFalse();
        assertThat(OntologyTraceService.mayCall("GET /api/v1/{*}/{*}", api)).isFalse(); // fits every API of that length
    }

    @Test
    void brokenCallsNeedAComparison() {
        assertThat(OntologyTraceService.broken(List.of(Map.of("severity", "HIGH")), true)).isEqualTo("있음");
        assertThat(OntologyTraceService.broken(List.of(Map.of("severity", "MEDIUM")), true)).isEqualTo("판단 불가");
        assertThat(OntologyTraceService.broken(List.of(), true)).isEqualTo("없음 확인");
        assertThat(OntologyTraceService.broken(List.of(), false)).isEqualTo("판단 불가");
    }

    // ------------------------------------------------------------------ CQ-09

    private Entity rule(Entity flow, String value, boolean option) {
        Entity r = add("BusinessRule", "rule:s:" + flow.name() + "|action|=|" + value, Map.of("path", "action", "op", "=", "value", value, "kind", "CODE", "listOption", option));
        Entity c = add("CodeValue", "code:s:C|action|" + flow.id() + value, Map.of("group", "C|action", "value", value));
        link("governsFlow", r, flow);
        link("comparesCode", r, c);
        return r;
    }

    private Entity testCase(Entity flow, String id, String status) {
        Entity sc = add("TestScenario", "scenario:*:S" + id, Map.of("status", "DRAFT"));
        Entity tc = add("TestCase", "testcase:*:" + id, Map.of("status", status));
        link("verifiesFlow", sc, flow);
        link("hasTestCase", sc, tc);
        return tc;
    }

    @Test
    void aRuleNoInputSatisfiesIsUntested() {
        Entity flow = add("TransactionFlow", "flow:s:f", Map.of());
        Entity bare = add("TransactionFlow", "flow:s:bare", Map.of());
        Entity tc = testCase(flow, "T1", "DRAFT");
        link("exercisesRule", tc, rule(flow, "A", false), "SATISFIED", "MEDIUM", "DERIVED");
        link("exercisesRule", tc, rule(flow, "B", false), "VIOLATED", "MEDIUM", "DERIVED");
        rule(bare, "C", false);
        rule(bare, "ASC", true);
        Map<String, Object> r = OntologyTraceService.untestedRules(graph(), Map.of(), "ALL", false);
        assertThat(r.get("answer")).isEqualTo("있음");
        assertThat(list(r, "rules")).extracting(x -> x.get("value")).containsExactly("B", "C"); // the flow that has a case first
        assertThat(list(r, "codes")).singleElement().satisfies(c -> assertThat(c).containsEntry("untested", List.of("B", "C")).containsEntry("tested", List.of("A")));
        assertThat(OntologyTraceService.untestedRules(graph(), Map.of(), "TESTED", false).get("counts").toString()).contains("rules=2", "untested=1");
        assertThat(OntologyTraceService.untestedRules(graph(), Map.of(), "AFFECTED", false).get("answer")).isEqualTo("없음 확인");
    }

    @Test
    void aRetiredCaseTestsNothing() {
        Entity flow = add("TransactionFlow", "flow:s:f", Map.of());
        link("exercisesRule", testCase(flow, "T1", "RETIRED"), rule(flow, "A", false), "SATISFIED", "MEDIUM", "DERIVED");
        assertThat(OntologyTraceService.untestedRules(graph(), Map.of(), "ALL", false).get("answer")).isEqualTo("있음");
    }

    @Test
    void rulesNotReadCannotBeTold() {
        assertThat(OntologyTraceService.untestedRules(graph(), Map.of(), "ALL", false)).containsEntry("answer", "판단 불가").containsEntry("loaded", false);
        Entity flow = add("TransactionFlow", "flow:s:f", Map.of());
        link("exercisesRule", testCase(flow, "T1", "DRAFT"), rule(flow, "A", false), "SATISFIED", "MEDIUM", "DERIVED");
        assertThat(OntologyTraceService.untestedRules(graph(), Map.of(), "ALL", false).get("answer")).isEqualTo("없음 확인");
        link("limitsAnalysisOf", add("KnowledgeGap", "gap:s:3", Map.of("gapType", "RULE_LIMIT")), flow);
        assertThat(OntologyTraceService.untestedRules(graph(), Map.of(), "ALL", false).get("answer")).isEqualTo("판단 불가");
    }

    // ------------------------------------------------------------------ CQ-10

    private void result(Entity tc, String id, String status, String at, String kind, boolean valid) {
        link("executesCase", add("TestResult", "result:*:" + id, Map.of("status", status, "executedAt", at, "kind", kind, "valid", valid)), tc);
    }

    @Test
    void aRequirementHasTheStateOfItsLatestOfficialResults() {
        Entity req = add("Requirement", "requirement:s:R1", Map.of());
        assertThat(OntologyTraceService.requirement(graph(), req)).containsEntry("state", "NO_CASE");
        Entity tc = testCase(add("TransactionFlow", "flow:s:f", Map.of()), "T1", "READY");
        Entity sc = entities.stream().filter(e -> e.key().equals("scenario:*:ST1")).findFirst().orElseThrow();
        link("coversRequirement", sc, req);
        assertThat(OntologyTraceService.requirement(graph(), req)).containsEntry("state", "NOT_RUN");
        result(tc, "1", "FAIL", "2026-01-01", "OFFICIAL", true);
        assertThat(OntologyTraceService.requirement(graph(), req)).containsEntry("state", "FAILED");
        result(tc, "2", "PASS", "2026-01-02", "OFFICIAL", true);
        result(tc, "3", "FAIL", "2026-01-03", "TRIAL", true);
        result(tc, "4", "FAIL", "2026-01-04", "OFFICIAL", false);
        assertThat(OntologyTraceService.requirement(graph(), req)).containsEntry("state", "PASSED");
        result(tc, "5", "BLOCK", "2026-01-05", "OFFICIAL", true); // stopped before it could judge
        assertThat(OntologyTraceService.requirement(graph(), req)).containsEntry("state", "NOT_RUN");
    }

    @Test
    void aLinkByPatternIsNoProof() {
        Entity req = add("Requirement", "requirement:s:R1", Map.of());
        result(testCase(add("TransactionFlow", "flow:s:f", Map.of()), "T1", "READY"), "1", "PASS", "2026-01-01", "OFFICIAL", true);
        link("coversRequirement", entities.stream().filter(e -> e.key().equals("scenario:*:ST1")).findFirst().orElseThrow(), req, "-", "LOW", "CANDIDATE");
        assertThat(OntologyTraceService.requirement(graph(), req)).containsEntry("state", "UNSURE");
    }

    // ------------------------------------------------------------------ CQ-11

    @Test
    void theDataOfATestCase() {
        Entity flow = add("TransactionFlow", "flow:s:f", Map.of());
        Entity tc = testCase(flow, "T1", "DRAFT");
        Entity detail = sql("detail", "SELECT");
        link("readsTable", detail, table);
        Map<Long, List<Column>> cols = Map.of(table.id(), List.of(new Column("ID", "VARCHAR2", 20, 1, false, Map.of()), new Column("STTUS", "CHAR", 1, null, false, Map.of("Y", false))));
        DataSpec spec = new DataSpec(Map.of("mode", "FIT_QUERY", "sqlKey", "detail", "binds", Map.of("id", Map.of("input", "id"))), "REFLECTED", 0);
        Map<String, Object> r = OntologyTraceService.testData(graph(), tc, spec, detail, cols, Map.of(table.id(), Set.of("ID")));
        assertThat(r).containsEntry("answer", "있음").containsEntry("incomplete", false);
        assertThat(list(r, "tables")).singleElement().satisfies(t -> assertThat(t).containsEntry("needed", true).containsEntry("keys", List.of("ID")).containsEntry("conditions", List.of("ID"))
                .containsEntry("required", List.of("STTUS CHAR(1)")).containsEntry("codes", List.of(Map.of("column", "STTUS", "values", List.of("Y"), "confirmed", false))));
        assertThat(OntologyTraceService.testData(graph(), tc, new DataSpec(Map.of(), "NOT_REFLECTED", 0), null, Map.of(), Map.of()).get("answer")).isEqualTo("없음 확인");
    }

    @Test
    void aChangeWithoutAWayToPickItsRowCannotBeTold() {
        Entity flow = add("TransactionFlow", "flow:s:f", Map.of());
        Entity tc = testCase(flow, "T1", "DRAFT");
        Entity update = sql("upd", "UPDATE");
        link("includesSql", flow, update);
        link("writesTable", update, table);
        link("checksTable", tc, table);
        Map<Long, List<Column>> cols = Map.of(table.id(), List.of(new Column("ID", "VARCHAR2", 20, 1, false, Map.of())));
        Map<String, Object> r = OntologyTraceService.testData(graph(), tc, new DataSpec(Map.of(), "REFLECTED", 0), null, cols, Map.of());
        assertThat(r.get("answer")).isEqualTo("판단 불가");
        assertThat(list(r, "gaps")).extracting(x -> x.get("type")).containsExactly("NO_DATA_PREP");
        assertThat(OntologyTraceService.testData(graph(), tc, new DataSpec(Map.of(), "NOT_REFLECTED", 0), null, cols, Map.of()).get("answer")).isEqualTo("없음 확인"); // nothing is to be changed
    }

    // ------------------------------------------------------------------ CQ-12

    @Test
    void noDefectIsSureOnlyWhenRunsWereJudgedAndNoFailureIsLeftOpen() {
        Entity flow = add("TransactionFlow", "flow:s:f", Map.of());
        Entity tc = testCase(flow, "T1", "READY");
        result(tc, "1", "BLOCK", "2026-01-01", "OFFICIAL", true);
        assertThat(OntologyTraceService.defects(graph(), flow)).containsEntry("answer", "판단 불가").containsEntry("officialRuns", 0).containsEntry("blockedRuns", 1);
        result(tc, "2", "PASS", "2026-01-02", "OFFICIAL", true);
        assertThat(OntologyTraceService.defects(graph(), flow).get("answer")).isEqualTo("없음 확인");
        result(tc, "3", "FAIL", "2026-01-03", "OFFICIAL", true);
        assertThat(OntologyTraceService.defects(graph(), flow)).containsEntry("answer", "판단 불가").containsEntry("failuresWithoutDefect", 1);
    }

    @Test
    void defectsAreCountedByTheRunsThatShowedThem() {
        Entity flow = add("TransactionFlow", "flow:s:f", Map.of());
        Entity other = add("TransactionFlow", "flow:s:other", Map.of());
        Entity tc = testCase(flow, "T1", "READY");
        testCase(other, "T2", "READY");
        link("checksTable", tc, table);
        assertThat(OntologyTraceService.defects(graph(), flow).get("answer")).isEqualTo("판단 불가"); // never run
        result(tc, "1", "FAIL", "2026-01-01", "OFFICIAL", true);
        result(tc, "2", "FAIL", "2026-01-05", "OFFICIAL", true);
        Entity d = add("Defect", "defect:*:D1", Map.of("severity", "MAJOR", "status", "OPEN"));
        entities.stream().filter(e -> "TestResult".equals(e.cls())).toList().forEach(e -> link("revealsDefect", e, d));
        for (Entity on : new Entity[] {null, flow, table}) {
            Map<String, Object> r = OntologyTraceService.defects(graph(), on);
            assertThat(r).containsEntry("answer", "있음").containsEntry("repeated", 1L);
            assertThat(list(r, "defects").get(0)).containsEntry("occurrences", 2).containsEntry("firstAt", "2026-01-01").containsEntry("lastAt", "2026-01-05");
        }
        assertThat(list(OntologyTraceService.defects(graph(), other), "defects")).isEmpty();
    }
}
