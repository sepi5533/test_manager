package com.testmanager.analyzer.target;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.target.TargetClassifier.Call;
import com.testmanager.analyzer.target.TargetClassifier.Input;
import com.testmanager.analyzer.target.TargetClassifier.Link;
import com.testmanager.analyzer.target.TargetClassifier.Method;
import com.testmanager.analyzer.target.TargetClassifier.Registered;
import com.testmanager.analyzer.target.TargetClassifier.Target;

class TargetClassifierTest {

    private static Method m(long id, String cls, String entry, String url) {
        return new Method(id, "k" + id, "com.ex." + cls, "run", "CLASS", false, entry, url == null ? null : "GET", url, null);
    }

    private static Target one(List<Target> all, String key) {
        return all.stream().filter(t -> t.key().equals(key)).findFirst().orElse(null);
    }

    @Test
    void firstTypeWinsAndTheOthersStayAsTraits() {
        List<Method> ms = List.of(m(1, "Job", "BATCH", null), m(2, "Api", "REST", "/a"), m(3, "Api2", "REST", "/b"), m(4, "Api3", "REST", "/c"));
        List<Target> out = TargetClassifier.classify(new Input(ms, List.of(new Call(1, null, "HTTP"), new Call(3, null, "MAIL")),
                Map.of(2L, new Link("LINKED", null), 3L, new Link("UNLINKED", null)), false, 3, Map.of(), null));
        assertThat(one(out, "k1").type()).isEqualTo("BATCH");
        assertThat(one(out, "k1").traits()).containsExactly("EXTERNAL");
        assertThat(one(out, "k2")).isNull(); // a screen calls it
        assertThat(one(out, "k3").type()).isEqualTo("EXTERNAL");
        assertThat(one(out, "k3").traits()).containsExactly("API");
        assertThat(one(out, "k4").type()).isEqualTo("API");
        assertThat(one(out, "k4").name()).isEqualTo("GET /c");
    }

    @Test
    void apisAreUnknownWithoutAScreenAnalysisUnlessTheSystemHasNoScreens() {
        List<Method> ms = List.of(m(1, "Api", "REST", "/a"));
        assertThat(TargetClassifier.classify(new Input(ms, List.of(), null, false, 3, Map.of(), null))).isEmpty();
        assertThat(TargetClassifier.classify(new Input(ms, List.of(), null, true, 3, Map.of(), null))).hasSize(1);
    }

    @Test
    void endpointsOtherSystemsCallAreExternal() {
        List<Method> ms = List.of(m(1, "Api", "REST", "/ext/orders/{id},/b"), m(2, "Api", "REST", "/b"));
        List<Target> out = TargetClassifier.classify(new Input(ms, List.of(), Map.of(), false, 3, Map.of(), null, List.of("/ext/**")));
        assertThat(one(out, "k1").type()).isEqualTo("EXTERNAL");
        assertThat(one(out, "k1").subKind()).isEqualTo("HTTP_IN");
        assertThat(one(out, "k2").type()).isEqualTo("API");
    }

    @Test
    void commonFunctionsCountCallingClassesNotCalls() {
        List<Method> ms = List.of(m(1, "Util", null, null), m(2, "A", null, null), m(3, "A", null, null), m(4, "B", null, null), m(5, "C", null, null));
        List<Call> two = List.of(new Call(2, 1L, "INTERNAL"), new Call(3, 1L, "INTERNAL"), new Call(4, 1L, "INTERNAL"), new Call(1, 1L, "INTERNAL"));
        assertThat(TargetClassifier.classify(new Input(ms, two, null, false, 3, Map.of(), null))).isEmpty();
        List<Call> three = new java.util.ArrayList<>(two);
        three.add(new Call(5, 1L, "INTERNAL"));
        assertThat(TargetClassifier.classify(new Input(ms, three, null, false, 3, Map.of(), null))).singleElement()
                .satisfies(t -> assertThat(t.callers()).isEqualTo(3));
    }

    @Test
    void jobsAreMatchedWithTheRegistry() {
        List<Target> out = TargetClassifier.classify(new Input(List.of(m(1, "A", "BATCH", null), m(2, "B", "BATCH", null)), List.of(), null, false, 3,
                Map.of("com.ex.A", "a", "com.ex.B", "b"), List.of(new Registered("1", "에이", "a", "Y"), new Registered("9", "없는 배치", "z", "Y"))));
        assertThat(one(out, "k1").registryState()).isEqualTo("MATCHED");
        assertThat(one(out, "k2").registryState()).isEqualTo("SOURCE_ONLY");
        assertThat(one(out, "registry:9").registryState()).isEqualTo("REGISTRY_ONLY");
        assertThat(out).hasSize(3);
    }

    @Test
    void profilesDecideWhetherATargetRuns() {
        List<String> now = List.of("local", "customer-b");
        assertThat(TargetClassifier.runnable(null, now)).isTrue();
        assertThat(TargetClassifier.runnable("@Profile(customer-a)", now)).isFalse();
        assertThat(TargetClassifier.runnable("@Profile(!customer-a)", now)).isTrue();
        assertThat(TargetClassifier.runnable("@Profile(customer-a, local)", now)).isTrue();
        assertThat(TargetClassifier.runnable("@Profile(customer-a)", List.of())).isNull();
        assertThat(TargetClassifier.runnable("@ConditionalOnProperty(x.on)", now)).isNull();
    }

    @Test
    void readsReturnedTextAndFollowsCalls() {
        assertThat(TargetClassifier.returnedText("public String n() { return \"sync\"; }")).isEqualTo("sync");
        assertThat(TargetClassifier.returnedText("if (x) return \"a\"; return \"b\";")).isNull();
        assertThat(TargetClassifier.reached(1, Map.of(1L, List.of(2L), 2L, List.of(1L, 3L)), Map.of(3L, Set.of("T3"), 9L, Set.of("T9")))).containsExactly("T3");
    }
}
