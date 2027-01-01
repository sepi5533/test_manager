package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ontology.ImpactRoutes.Route;
import com.testmanager.analyzer.ontology.OntologyGraph.Entity;

/** The chain shown for an API: complete, through real relations only, and grouped by where it leaves the changed class. */
class ImpactRoutesTest {

    private final List<Entity> entities = new ArrayList<>();
    private final List<Object[]> links = new ArrayList<>();

    private Entity method(String name, Map<String, Object> props) {
        Entity e = new Entity(entities.size() + 1, "Method", "method:s:p." + name.replace('.', '#') + "()", name, props);
        entities.add(e);
        return e;
    }

    private Entity method(String name) {
        return method(name, Map.of());
    }

    private Entity api(String name) {
        return method(name, Map.of("entry", "GET /" + name));
    }

    private void call(Entity from, Entity to) {
        link("callsMethod", from, to, "-", "ASSERTED");
    }

    private void link(String rel, Entity a, Entity b, String q, String status) {
        links.add(new Object[] {rel, a.id(), b.id(), q, "HIGH", status});
    }

    private Route route(Entity start, Entity end) {
        return new ImpactRoutes(new OntologyGraph(entities, links), List.of(start)).to(end.id());
    }

    private final Entity kind = method("Workflow.kind");
    private final Entity options = method("Workflow.options");
    private final Entity submit = method("Workflow.submit");
    private final Entity business = method("Receipt.submit");
    private final Entity api = api("ReceiptController.submit");

    @Test
    void everyStepIsShownAndTheGroupIsTheLastMethodOfTheChangedClass() {
        call(options, kind);
        call(submit, options);
        call(business, submit);
        call(api, business);
        Route r = route(kind, api);
        assertThat(r.path()).isEqualTo("Workflow.kind ← Workflow.options ← Workflow.submit ← Receipt.submit ← ReceiptController.submit");
        assertThat(r.calls()).isEqualTo(4);
        assertThat(r.via()).isEqualTo(submit);
        assertThat(r.direct()).isFalse();
        assertThat(r.candidate()).isFalse();
    }

    @Test
    void aCallFromAnotherClassIsDirect() {
        call(api, kind);
        Route r = route(kind, api);
        assertThat(r.via()).isEqualTo(kind);
        assertThat(r.direct()).isTrue();
    }

    @Test
    void theShortestChainIsKeptButASureOneComesFirst() {
        link("callsMethod", api, kind, "-", "CANDIDATE");
        call(submit, kind);
        call(api, submit);
        assertThat(route(kind, api)).satisfies(r -> {
            assertThat(r.path()).isEqualTo("Workflow.kind ← Workflow.submit ← ReceiptController.submit");
            assertThat(r.candidate()).isFalse();
        });
        links.remove(1);
        assertThat(route(kind, api)).satisfies(r -> {
            assertThat(r.calls()).isEqualTo(1);
            assertThat(r.candidate()).isTrue();
        });
    }

    @Test
    void aCallOfTheInterfaceReachesItsImplementation() {
        Entity port = method("Port.send", Map.of("abstract", true));
        link("implementsMethod", kind, port, OntologyMapping.OVERRIDE, "ASSERTED");
        call(api, port);
        assertThat(route(kind, api)).satisfies(r -> {
            assertThat(r.path()).isEqualTo("Workflow.kind ⇐ Port.send ← ReceiptController.submit");
            assertThat(r.via()).isEqualTo(kind);
        });
    }

    @Test
    void anSqlIsGroupedByTheClassCallingTheMapper() {
        Entity sql = new Entity(99, "SqlStatement", "sql:s:p.Mapper.kind", "Mapper.kind", Map.of());
        entities.add(sql);
        Entity mapper = method("Mapper.kind", Map.of("abstract", true));
        link("executesSql", mapper, sql, "-", "ASSERTED");
        call(kind, mapper);
        call(submit, kind);
        call(api, submit);
        assertThat(route(sql, api)).satisfies(r -> {
            assertThat(r.path()).isEqualTo("Mapper.kind ← Workflow.kind ← Workflow.submit ← ReceiptController.submit");
            assertThat(r.via()).isEqualTo(submit);
        });
    }

    @Test
    void noChainIsMadeUp() {
        call(submit, kind);
        assertThat(route(kind, api)).isNull();
        // a chain does not go on behind an API method
        Entity behind = api("Other.call");
        call(api, kind);
        call(behind, api);
        assertThat(route(kind, behind)).isNull();
    }

    @Test
    void callsInACircleEnd() {
        call(submit, kind);
        call(kind, submit);
        call(api, submit);
        assertThat(route(kind, api).calls()).isEqualTo(2);
    }
}
