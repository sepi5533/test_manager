package com.testmanager.analyzer.extract;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.testmanager.analyzer.FixtureAnalysis;
import com.testmanager.analyzer.model.MethodFact;

class InheritanceExtractorTest {

    private static void write(Path dir, String name, String text) throws Exception {
        Path f = dir.resolve("src/main/java/p/" + name + ".java");
        Files.createDirectories(f.getParent());
        Files.writeString(f, "package p;\n" + text);
    }

    @Test
    void declaredSupertypesAndOverriddenMethods(@TempDir Path dir) throws Exception {
        write(dir, "Callback", "public interface Callback { int apply(String s); default int lock(String s) { return 0; } static int of(String s) { return 1; } }\n");
        write(dir, "Base", "public abstract class Base implements Callback, java.io.Serializable { protected void hook() { } private void own() { } }\n");
        write(dir, "Plan", "public class Plan extends Base { public int apply(String s) { return 1; } public int lock(String s) { return 2; } protected void hook() { }"
                + " void own() { } static int of(String s) { return 3; } }\n");
        write(dir, "Other", "public class Other { int apply(String s) { return 0; } int lock(String s) { return 0; } }\n"); // same signatures, no relation
        write(dir, "Store", "public interface Store<T> { void put(T t); void put(T t, int n); }\n");
        write(dir, "PlanStore", "public class PlanStore implements Store<Plan> { public void put(Plan p) { } public void put(Plan p, int n) { } }\n");
        FixtureAnalysis.Result r = FixtureAnalysis.analyze(dir, List.of());

        assertThat(r.java().inheritance().types().stream().map(t -> t.type() + " " + t.kind() + " " + t.superType() + " " + t.project())).containsExactlyInAnyOrder(
                "p.Base IMPLEMENTS p.Callback true", "p.Base IMPLEMENTS java.io.Serializable false", "p.Plan EXTENDS p.Base true", "p.PlanStore IMPLEMENTS p.Store true");
        Map<Long, String> keys = r.java().methods().stream().collect(Collectors.toMap(MethodFact::getMethodId, MethodFact::getMethodKey));
        assertThat(r.java().inheritance().overrides().stream().map(o -> keys.get(o.methodId()) + " " + o.rule() + " " + keys.get(o.superMethodId()))).containsExactlyInAnyOrder(
                "p.Plan#apply(java.lang.String) SIGNATURE p.Callback#apply(java.lang.String)", "p.Plan#lock(java.lang.String) SIGNATURE p.Callback#lock(java.lang.String)",
                "p.Plan#hook() SIGNATURE p.Base#hook()", "p.PlanStore#put(p.Plan) ARITY " + keys.values().stream().filter(k -> k.startsWith("p.Store#put(") && !k.contains(",")).findFirst().orElseThrow(),
                "p.PlanStore#put(p.Plan,int) ARITY " + keys.values().stream().filter(k -> k.startsWith("p.Store#put(") && k.contains(",")).findFirst().orElseThrow());
    }
}
