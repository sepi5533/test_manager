package com.testmanager.analyzer.extract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.model.MethodFact;

/** A method reference to a method of the project is a call of the method that passes it on. */
class MethodReferenceCallTest {

    private static void write(Path dir, String name, String text) throws Exception {
        Path f = dir.resolve("src/main/java/p/" + name + ".java");
        Files.createDirectories(f.getParent());
        Files.writeString(f, "package p;\nimport java.util.*;\nimport java.util.function.*;\n" + text);
    }

    private static List<String> calls(FixtureAnalysis.Result r, String method) {
        long id = r.java().methods().stream().filter(m -> m.getMethodName().equals(method) && m.getClassFqn().equals("p.Service")).mapToLong(MethodFact::getMethodId)
                .findFirst().orElseThrow();
        return r.java().calls().stream().filter(c -> c.getCallerMethodId() == id)
                .map(c -> c.getCallSeq() + " " + c.getCalleeKey() + " " + c.getResolveStatus() + " " + c.getCallKind()).toList();
    }

    @Test
    void referencesToProjectMethodsAreCalls(@TempDir Path dir) throws Exception {
        write(dir, "Store", "@org.apache.ibatis.annotations.Mapper\npublic interface Store { int bind(Map<String, Object> q); int load(String a); int load(String a, int b); }\n");
        write(dir, "Port", "public interface Port { void send(String s); }\n");
        write(dir, "PortImpl", "public class PortImpl implements Port { public void send(String s) { } }\n");
        write(dir, "Service", """
                public class Service {
                    private final Store store;
                    private final Port port;
                    record Row(String id) { }
                    Service(Store store, Port port) { this.store = store; this.port = port; }
                    static String clean(String s) { return s; }
                    private void own(String s) { }
                    void field() { run(store::bind); }
                    void self(List<String> l) { l.forEach(this::own); l.stream().map(Service::clean).toList(); }
                    void narrowed(List<String> l) { l.forEach(port::send); }
                    void overloaded(Object o) { BiFunction<String, Integer, Integer> f = store::load; }
                    void local() { Store other = store; run(other::bind); }
                    void lambda(List<String> l) { l.forEach(x -> run(store::bind)); }
                    void outside(List<Row> l) { l.stream().map(Row::id).map(String::trim).toList(); Function<String, Row> f = Row::new; }
                    void run(Function<Map<String, Object>, Integer> f) { }
                }
                """);
        FixtureAnalysis.Result r = FixtureAnalysis.analyze(dir, List.of());

        assertThat(calls(r, "field")).containsExactly("1 p.Service#run(java.util.function.Function) RESOLVED INTERNAL", "2 p.Store#bind(java.util.Map) INFERRED MAPPER");
        assertThat(calls(r, "self")).anyMatch(c -> c.contains("p.Service#own(java.lang.String) INFERRED INTERNAL"))
                .anyMatch(c -> c.contains("p.Service#clean(java.lang.String) INFERRED INTERNAL"));
        assertThat(calls(r, "narrowed")).anyMatch(c -> c.contains("p.PortImpl#send(java.lang.String) INFERRED INTERNAL"));
        assertThat(calls(r, "overloaded")).singleElement().asString().contains("AMBIGUOUS");
        assertThat(calls(r, "local")).anyMatch(c -> c.contains("p.Store#bind(java.util.Map)"));
        assertThat(calls(r, "lambda")).anyMatch(c -> c.contains("p.Store#bind(java.util.Map)"));
        assertThat(calls(r, "outside")).noneMatch(c -> c.contains("#id(") || c.contains("#trim(") || c.contains("Row#"));
    }
}
