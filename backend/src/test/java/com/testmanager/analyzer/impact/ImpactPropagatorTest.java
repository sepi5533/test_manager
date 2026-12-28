package com.testmanager.analyzer.impact;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.impact.ImpactPropagator.Call;
import com.testmanager.analyzer.impact.ImpactPropagator.Change;
import com.testmanager.analyzer.impact.ImpactPropagator.Flow;
import com.testmanager.analyzer.impact.ImpactPropagator.Graph;
import com.testmanager.analyzer.impact.ImpactPropagator.Item;
import com.testmanager.analyzer.impact.ImpactPropagator.Method;
import com.testmanager.analyzer.impact.ImpactPropagator.Options;
import com.testmanager.analyzer.impact.ImpactPropagator.Scenario;
import com.testmanager.analyzer.impact.ImpactPropagator.Sql;
import com.testmanager.analyzer.impact.ImpactPropagator.UserFlow;

class ImpactPropagatorTest {

    // create (POST /orders) → OrderService.save → OrderMapper.insert ← SQL order.insert (writes TB_ORDER)
    // list (GET /orders) → OrderService.list → OrderMapper.select ← SQL order.select (reads TB_ORDER)
    // Job.run → OrderPort.save (interface, implemented by OrderService.save)
    private static final long CREATE = 1, SAVE = 2, INSERT = 3, LIST = 4, SVC_LIST = 5, SELECT = 6, PORT_SAVE = 7, JOB = 8, AUDIT = 9;

    private final Map<Long, Method> methods = new HashMap<>();
    private final List<Call> calls = new ArrayList<>();

    private void m(long id, String key, String entry, boolean abs) {
        methods.put(id, new Method(id, key, ChangeDetector.display(key), "src/" + key.substring(0, key.indexOf('#')) + ".java", 10, entry, abs));
    }

    private Graph graph(Map<String, List<String>> baseCallers) {
        m(CREATE, "a.OrderController#create(a.Order)", "POST /orders", false);
        m(SAVE, "a.OrderService#save(a.Order)", null, false);
        m(INSERT, "a.OrderMapper#insert(a.Order)", null, true);
        m(LIST, "a.OrderController#list(int)", "GET /orders", false);
        m(SVC_LIST, "a.OrderService#list(int)", null, false);
        m(SELECT, "a.OrderMapper#select(int)", null, true);
        m(PORT_SAVE, "a.OrderPort#save(a.Order)", null, true);
        m(JOB, "a.Job#run(java.lang.String)", null, false);
        m(AUDIT, "a.Audit#log(java.lang.String)", null, false);
        calls.addAll(List.of(new Call(CREATE, SAVE, "HIGH"), new Call(SAVE, INSERT, "HIGH"), new Call(LIST, SVC_LIST, "HIGH"),
                new Call(SVC_LIST, SELECT, "HIGH"), new Call(JOB, PORT_SAVE, "HIGH")));
        Map<Long, Sql> sqls = Map.of(11L, new Sql(11, "order.insert", "INSERT", "mapper/Order.xml", 3),
                12L, new Sql(12, "order.select", "SELECT", "mapper/Order.xml", 9));
        return new Graph(methods, calls, sqls, Map.of(11L, List.of(INSERT), 12L, List.of(SELECT)),
                Map.of(11L, List.of(new SqlTableExtractor.Use("TB_ORDER", "WRITE", "JSQLPARSER")),
                        12L, List.of(new SqlTableExtractor.Use("TB_ORDER", "READ", "JSQLPARSER"))),
                Map.of(101L, new Flow(101, CREATE, "h-create"), 102L, new Flow(102, LIST, "h-list")),
                Map.of(CREATE, List.of(101L), SAVE, List.of(101L), INSERT, List.of(101L), LIST, List.of(102L), SVC_LIST, List.of(102L),
                        SELECT, List.of(102L)),
                Map.of(11L, List.of(101L), 12L, List.of(102L)),
                List.of(new Scenario("ORD_001", "h-create", "주문 등록", new ArrayList<>(List.of("ORD_ORD_001_CASE_01", "ORD_ORD_001_CASE_02")),
                        new ArrayList<>(List.of("정상 등록", "필수값 누락")))),
                List.of(new UserFlow(701, "h-create", 2, "주문 등록 흐름")), baseCallers, Map.of());
    }

    private static Item find(List<Item> items, String type, String keyPart) {
        return items.stream().filter(i -> i.objType().equals(type) && i.key().contains(keyPart)).findFirst()
                .orElseThrow(() -> new AssertionError(type + " " + keyPart + " not in " + items.stream().map(i -> i.objType() + ":" + i.key()).toList()));
    }

    private static Change chg(long id, String type, String changeType, String key, Long objId, String file) {
        return new Change(id, "BACKEND", type, changeType, key, key, objId, file, "detail", null);
    }

    /** With inheritance facts only a declared override leads to the callers of the interface; the same signature alone does not. */
    @Test
    void declaredOverridesReplaceTheSignatureGuess() {
        Graph g = graph(Map.of());
        List<Change> change = List.of(chg(1, "METHOD", "MODIFIED", "a.OrderService#save(a.Order)", SAVE, "src/a.OrderService.java"));
        List<Item> declared = ImpactPropagator.propagate(with(g, Map.of(SAVE, List.of(PORT_SAVE))), change, Options.defaults()).items();
        assertThat(find(declared, "METHOD", "a.Job#run")).satisfies(i -> {
            assertThat(i.rule()).isEqualTo("R3");
            assertThat(i.conf()).isEqualTo("MEDIUM");
        });
        List<Item> unrelated = ImpactPropagator.propagate(with(g, Map.of()), change, Options.defaults()).items();
        assertThat(unrelated).noneMatch(i -> i.key().startsWith("a.Job#"));
    }

    private static Graph with(Graph g, Map<Long, List<Long>> overrides) {
        return new Graph(g.methods(), g.calls(), g.sqls(), g.methodsOfSql(), g.tablesOfSql(), g.flows(), g.flowsOfMethod(), g.flowsOfSql(), g.scenarios(), g.userFlows(),
                g.baseCallers(), g.baseSqlMethods(), g.members(), overrides);
    }

    @Test
    void sqlChangeReachesMethodsApisTablesFlowsAndTests() {
        List<Item> items = ImpactPropagator.propagate(graph(Map.of()), List.of(chg(1, "SQL", "MODIFIED", "order.insert", 11L, "mapper/Order.xml")),
                Options.defaults()).items();

        assertThat(find(items, "SQL", "order.insert").level()).isEqualTo("A");
        Item insert = find(items, "METHOD", "OrderMapper#insert");
        assertThat(insert.level()).isEqualTo("A");
        assertThat(insert.rule()).isEqualTo("R4");
        Item save = find(items, "METHOD", "OrderService#save");
        assertThat(save.level()).isEqualTo("B");
        assertThat(save.path()).isEqualTo("order.insert ← OrderMapper.insert(Order) ← OrderService.save(Order)");
        Item create = find(items, "ENTRY", "OrderController#create");
        assertThat(create.level()).isEqualTo("B");
        assertThat(create.name()).startsWith("POST /orders");
        // R3: Job calls the interface OrderService.save implements: one implementation → MEDIUM
        Item job = find(items, "METHOD", "Job#run");
        assertThat(job.rule()).isEqualTo("R3");
        assertThat(job.conf()).isEqualTo("MEDIUM");
        assertThat(job.level()).isEqualTo("C");
        // R5: the table the SQL writes and the SQL reading it
        assertThat(find(items, "TABLE", "TB_ORDER").level()).isEqualTo("B");
        Item reader = find(items, "SQL", "order.select");
        assertThat(reader.level()).isEqualTo("C");
        assertThat(reader.rule()).isEqualTo("R5");
        // R12: scenario, its test cases and the confirmed user flow of the create flow
        // their ids are text: they are in the key, OBJ_ID (a number) stays empty
        Item scenario = find(items, "SCENARIO", "SCENARIO:ORD_001");
        assertThat(scenario.level()).isEqualTo("B");
        assertThat(scenario.objId()).isNull();
        assertThat(items.stream().filter(i -> i.objType().equals("TC")).map(Item::key))
                .containsExactlyInAnyOrder("TC:ORD_ORD_001_CASE_01", "TC:ORD_ORD_001_CASE_02");
        assertThat(items.stream().filter(i -> i.objType().equals("TC")).map(Item::objId)).containsOnlyNulls();
        assertThat(find(items, "USER_FLOW", "UFLOW:701").reason()).contains("재기준화");
        // the list flow is not touched: its SQL only reads the table
        assertThat(items).noneMatch(i -> i.objType().equals("ENTRY") && i.key().contains("#list("));
        // ordered by level
        assertThat(items.get(0).level()).isEqualTo("A");
    }

    /** Every change that reaches an item is kept, also those the item does not name. */
    @Test
    void everyCauseOfAnItemIsKept() {
        ImpactPropagator.Result r = ImpactPropagator.propagate(graph(Map.of()), List.of(chg(1, "SQL", "MODIFIED", "order.insert", 11L, "mapper/Order.xml"),
                chg(2, "METHOD", "MODIFIED", "a.OrderService#save(a.Order)", SAVE, "src/a.OrderService.java"),
                chg(3, "METHOD", "MODIFIED", "a.OrderService#list(int)", SVC_LIST, "src/a.OrderService.java")), Options.defaults());
        for (Item i : List.of(find(r.items(), "ENTRY", "#create("), find(r.items(), "SCENARIO", "ORD_001"), find(r.items(), "TC", "CASE_01"), find(r.items(), "USER_FLOW", "701"))) {
            assertThat(r.causes().get(ImpactPropagator.ref(i))).as(i.key()).containsExactlyInAnyOrder(1L, 2L).contains(i.causeChgId());
            assertThat(i.causeCount()).isEqualTo(2);
        }
        assertThat(r.causes().get(ImpactPropagator.ref(find(r.items(), "ENTRY", "#list(")))).containsExactly(3L);
    }

    @Test
    void removedMethodClassLevelSettingsAndHubs() {
        Map<String, List<String>> baseCallers = Map.of("a.Audit#old(java.lang.String)", List.of("a.OrderService#save(a.Order)"));
        Graph g = graph(baseCallers);
        // AUDIT.log is called by 60 methods: a hub beyond the first step
        for (long i = 1000; i < 1060; i++) {
            m(i, "a.User" + i + "#go(int)", null, false);
            calls.add(new Call(i, AUDIT, "HIGH"));
        }
        calls.add(new Call(AUDIT, 999, "HIGH"));
        m(999, "a.Clock#now(int)", null, false);

        List<Change> cs = List.of(
                chg(1, "METHOD", "REMOVED", "a.Audit#old(java.lang.String)", null, "src/a.Audit.java"),
                chg(2, "CLASS", "CLASS_LEVEL", "src/a.OrderController.java", null, "src/a.OrderController.java"),
                chg(3, "CONFIG", "MODIFIED", "app.timeout", null, "src/main/resources/application.yml"),
                chg(4, "METHOD", "MODIFIED", "a.Clock#now(int)", 999L, "src/a.Clock.java"));
        List<Item> items = ImpactPropagator.propagate(g, cs, Options.defaults()).items();

        Item caller = find(items, "METHOD", "OrderService#save");
        assertThat(caller.level()).isEqualTo("A");
        assertThat(caller.rule()).isEqualTo("R2");
        // class level change of the controller: its methods are B and are entry points
        assertThat(find(items, "ENTRY", "OrderController#list").level()).isIn("B", "C");
        assertThat(find(items, "CONFIG", "app.timeout").level()).isEqualTo("D");
        // Clock.now ← Audit.log (B) ← 60 callers: Audit.log is a hub, its callers are not listed
        assertThat(find(items, "METHOD", "Audit#log").level()).isEqualTo("B");
        assertThat(find(items, "METHOD", "Audit#log").reason()).contains("60곳이라 더 따라가지 않음");
        assertThat(items).noneMatch(i -> i.key().startsWith("a.User"));
    }

    @Test
    void massChangesOnlyFollowOneStep() {
        Graph g = graph(Map.of());
        List<Change> cs = new ArrayList<>();
        for (long id : List.of(INSERT, SELECT, PORT_SAVE, AUDIT)) {
            cs.add(chg(id, "METHOD", "MODIFIED", methods.get(id).key(), id, methods.get(id).file()));
        }
        ImpactPropagator.Result r = ImpactPropagator.propagate(g, cs, Options.defaults());
        assertThat(r.notes()).anyMatch(n -> n.contains("전체 회귀"));
        assertThat(find(r.items(), "METHOD", "OrderService#save").level()).isEqualTo("B");
        assertThat(r.items()).noneMatch(i -> i.objType().equals("ENTRY") && i.rule().equals("R7"));
    }

    private Graph withMembers(Graph g, ImpactPropagator.Members members) {
        return new Graph(g.methods(), g.calls(), g.sqls(), g.methodsOfSql(), g.tablesOfSql(), g.flows(), g.flowsOfMethod(), g.flowsOfSql(),
                g.scenarios(), g.userFlows(), g.baseCallers(), g.baseSqlMethods(), members, null);
    }

    // record a.OrderController.Request(kind, id): OrderService.save builds one, OrderController.list reads kind(),
    // OrderController.create takes one as its request body
    private Graph recordGraph() {
        String t = "a.OrderController.Request";
        return withMembers(graph(Map.of()), new ImpactPropagator.Members(
                Map.of(t, List.of(new ImpactPropagator.Ref(SAVE, "NEW", "<init>", 2), new ImpactPropagator.Ref(LIST, "CALL", "kind", 0))),
                Map.of(t, List.of(CREATE))));
    }

    @Test
    void addedRecordComponentReachesOnlyTheConstructorCallers() {
        Change c = chg(1, "MEMBER", "ADDED", "COMP|a.OrderController.Request|desc", null, "src/a.OrderController.java");
        List<Item> items = ImpactPropagator.propagate(recordGraph(), List.of(c), Options.defaults()).items();

        Item save = find(items, "METHOD", "OrderService#save");
        assertThat(save.level()).isEqualTo("A");
        assertThat(save.rule()).isEqualTo("MBR");
        // a compile fix at the constructor call, not a change of behavior: its callers are not walked; the API taking the record
        // as its request body is listed for reference (D); the reader of another component is not affected
        assertThat(find(items, "ENTRY", "OrderController#create").level()).isEqualTo("D");
        assertThat(items).extracting(Item::key).containsExactlyInAnyOrder("a.OrderService#save(a.Order)", "a.OrderController#create(a.Order)");
    }

    @Test
    void removedRecordComponentReachesItsReadersAndTheRequestApis() {
        Change c = chg(1, "MEMBER", "REMOVED", "COMP|a.OrderController.Request|kind", null, "src/a.OrderController.java");
        List<Item> items = ImpactPropagator.propagate(recordGraph(), List.of(c), Options.defaults()).items();

        assertThat(find(items, "ENTRY", "OrderController#list").level()).isEqualTo("A"); // reads kind()
        assertThat(find(items, "METHOD", "OrderService#save").level()).isEqualTo("A"); // new Request(..)
        assertThat(find(items, "ENTRY", "OrderController#create").level()).isEqualTo("C"); // request body changed
        assertThat(items).noneMatch(i -> i.key().contains("OrderService#list"));
    }

    @Test
    void importOnlyChangeHasNoImpact() {
        Change c = chg(1, "MEMBER", "ADDED", "IMPORT|src/a/OrderController.java|java.util.List", null, "src/a/OrderController.java");
        assertThat(ImpactPropagator.propagate(recordGraph(), List.of(c), Options.defaults()).items()).isEmpty();
    }
}
