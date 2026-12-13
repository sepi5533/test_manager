package com.testmanager.analyzer.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.ai.structure.MermaidRenderer;
import com.testmanager.analyzer.common.JsonUtil;

/**
 * frontend/js/mermaid-render.js must produce the same text as {@link MermaidRenderer} (design 10.3).
 * Runs the JS port under node when node is on the PATH; skipped otherwise.
 */
class MermaidParityTest {

    static final Path JS = Path.of("../frontend/js/mermaid-render.js").toAbsolutePath().normalize();

    record Case(FlowStructure f, int maxDepth, int maxSteps, Integer onlyPhase) {
    }

    static FlowStructure wide() {
        List<FlowStructure.Node> n = new ArrayList<>();
        n.add(new FlowStructure.Node(1, null, 0, "BatchJob", "BatchJob#run", "INTERNAL", null, List.of(), "일괄 처리", "N"));
        List<FlowStructure.Phase> phases = new ArrayList<>();
        int seq = 2;
        for (int p = 0; p < 4; p++) {
            int from = seq;
            n.add(new FlowStructure.Node(seq++, 1, 1, "Svc" + p, "Svc" + p + "#step", "INTERNAL", null, List.of(), "구간 " + p, "N"));
            n.add(new FlowStructure.Node(seq++, from, 2, "Mapper" + p, "Mapper" + p + "#update", "MAPPER", "UPDATE",
                    List.of("TB_" + p, "TB_X"), null, "Y"));
            n.add(new FlowStructure.Node(seq++, from, 2, "Client", "Client#send", "HTTP", null, List.of(), "전송 \"x\" %% y", "REVIEW"));
            phases.add(new FlowStructure.Phase(p + 1, "구간 " + (p + 1) + "; 처리", p == 0 ? 1 : from, seq - 1));
        }
        return new FlowStructure("BATCH", null, null, List.of(), n, phases);
    }

    @Test
    void jsPortMatchesJava() throws Exception {
        assumeTrue(Files.exists(JS), "mermaid-render.js not found");
        assumeTrue(nodeAvailable(), "node not on PATH");
        List<Case> cases = List.of(
                new Case(AiUnitTest.sample(0), 4, 150, null),
                new Case(AiUnitTest.sample(4), 3, 150, null),
                new Case(AiUnitTest.sample(0), 4, 3, null),
                new Case(AiUnitTest.sample(0), 4, 150, 2),
                new Case(wide(), 4, 150, null),
                new Case(wide(), 1, 150, null),
                new Case(wide(), 4, 5, null),
                new Case(new FlowStructure("REST", "GET", "/a.do", List.of(new FlowStructure.Ui("A > B", "ENTRY", null),
                        new FlowStructure.Ui("C", "CALL", "fn CLICK")), AiUnitTest.sample(0).steps(), List.of()), 4, 150, null));
        List<Map<String, Object>> input = new ArrayList<>();
        List<String> expected = new ArrayList<>();
        for (Case c : cases) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("f", c.f());
            m.put("opts", opts(c));
            input.add(m);
            expected.add(MermaidRenderer.render(c.f(), c.maxDepth(), c.maxSteps(), c.onlyPhase()));
        }
        Path dir = Files.createDirectories(Path.of("target/mermaid-parity"));
        Path in = dir.resolve("cases.json");
        Files.writeString(in, JsonUtil.toJson(input), StandardCharsets.UTF_8);
        Path script = dir.resolve("run.js");
        Files.writeString(script, "const R = require(process.argv[2]);\n"
                + "const cases = JSON.parse(require('fs').readFileSync(process.argv[3], 'utf8'));\n"
                + "process.stdout.write(JSON.stringify(cases.map(c => R.render(c.f, c.opts))));\n", StandardCharsets.UTF_8);
        Process p = new ProcessBuilder("node", script.toAbsolutePath().toString(), JS.toString(), in.toAbsolutePath().toString())
                .redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(p.waitFor()).as(out).isZero();
        List<Object> actual = JsonUtil.toList(out);
        for (int i = 0; i < cases.size(); i++) {
            assertThat(actual.get(i)).as("case " + i).isEqualTo(expected.get(i));
            assertThat(MermaidLint.check(expected.get(i))).as("lint case " + i).isEmpty();
        }
    }

    private static Map<String, Object> opts(Case c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("maxDepth", c.maxDepth());
        m.put("maxSteps", c.maxSteps());
        m.put("onlyPhase", c.onlyPhase());
        return m;
    }

    private static boolean nodeAvailable() {
        try {
            return new ProcessBuilder("node", "--version").start().waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
