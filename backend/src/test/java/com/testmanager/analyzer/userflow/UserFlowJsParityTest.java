package com.testmanager.analyzer.userflow;

import static com.testmanager.analyzer.userflow.UserFlowFixtures.row;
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

import com.testmanager.analyzer.ai.MermaidLint;
import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.ai.structure.MermaidRenderer;
import com.testmanager.analyzer.common.JsonUtil;
import com.testmanager.analyzer.userflow.model.Issue;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;
import com.testmanager.analyzer.userflow.model.ValidationResult;

/**
 * Editor rules in both languages must agree (step3 7.2, 8.4, 17.1): frontend/js/flow-model.js
 * (toStructure + label + validate) and mermaid-render.js versus UserFlowStructureMapper +
 * MermaidRenderer + UserFlowValidator, on user-flow fixtures. Also runs frontend/js/flow-model.test.js.
 * Needs node on the PATH; skipped otherwise.
 */
class UserFlowJsParityTest {

    static final Path FRONT = Path.of("../frontend/js").toAbsolutePath().normalize();

    record Case(String name, List<UfRow> rows, List<UfPhase> phases, int maxDepth, int maxSteps, Integer onlyPhase) {
    }

    static List<Case> cases() {
        List<Case> out = new ArrayList<>();
        UserFlowFixtures.Raw a = UserFlowFixtures.raw();
        out.add(new Case("initial", a.rows(), a.phases(), 4, 150, null));

        UserFlowFixtures.Raw b = UserFlowFixtures.raw();
        row(b.rows(), 2).setExcluded(true);
        row(b.rows(), 2).setExcludeReason("TECH");
        row(b.rows(), 4).setExcluded(true);
        row(b.rows(), 4).setExcludeReason("LOG");
        row(b.rows(), 3).setBizTerm("입력 \"검증\"; #1 <필수>");
        row(b.rows(), 5).setBizTerm(null);
        row(b.rows(), 5).setDesc("휴일 정보를 TB_RESTDE 테이블에 저장하고 채번 결과를 돌려주는 매우 긴 설명입니다 %% 끝");
        row(b.rows(), 6).setReviewed("Y");
        row(b.rows(), 6).setVerify("N");
        out.add(new Case("excluded+labels", b.rows(), b.phases(), 4, 150, null));

        UserFlowFixtures.Raw c = UserFlowFixtures.raw();
        List<UfRow> moved = new ArrayList<>(c.rows());
        UfRow eight = row(moved, 8);
        moved.remove(eight);
        moved.add(1, eight);
        out.add(new Case("child-before-parent", moved, c.phases(), 2, 150, null));
        out.add(new Case("phase-only", c.rows(), c.phases(), 4, 150, 2));
        out.add(new Case("parts", c.rows(), c.phases(), 4, 3, null));

        UserFlowFixtures.Raw d = UserFlowFixtures.raw();
        row(d.rows(), 7).getFlags().add("NEW");
        row(d.rows(), 7).setVerify("N");
        row(d.rows(), 1).setExcluded(true);
        row(d.rows(), 1).setExcludeReason(null);
        row(d.rows(), 3).setPhaseNo(2);
        row(d.rows(), 3).setDesc("");
        out.add(new Case("invalid", d.rows(), d.phases(), 4, 150, null));
        return out;
    }

    @Test
    void jsModelMatchesJava() throws Exception {
        assumeTrue(Files.exists(FRONT.resolve("flow-model.js")), "flow-model.js not found");
        assumeTrue(nodeAvailable(), "node not on PATH");
        UserFlowStructureMapper.Meta meta = UserFlowUnitTest.META;
        List<Map<String, Object>> input = new ArrayList<>();
        List<String> expectedText = new ArrayList<>();
        List<ValidationResult> expectedValidation = new ArrayList<>();
        List<FlowStructure> expectedStructure = new ArrayList<>();
        for (Case c : cases()) {
            Map<String, Object> m = new LinkedHashMap<>();
            Map<String, Object> flow = new LinkedHashMap<>();
            flow.put("entryType", meta.entryType());
            flow.put("httpMethod", meta.httpMethod());
            flow.put("url", meta.url());
            flow.put("ui", meta.ui());
            flow.put("title", "휴일 등록");
            m.put("flow", flow);
            m.put("rows", c.rows());
            m.put("phases", c.phases());
            Map<String, Object> opts = new LinkedHashMap<>();
            opts.put("maxDepth", c.maxDepth());
            opts.put("maxSteps", c.maxSteps());
            opts.put("onlyPhase", c.onlyPhase());
            m.put("opts", opts);
            input.add(m);
            FlowStructure st = UserFlowStructureMapper.toStructure(meta, c.rows(), c.phases());
            expectedStructure.add(st);
            expectedText.add(MermaidRenderer.render(st, c.maxDepth(), c.maxSteps(), c.onlyPhase()));
            expectedValidation.add(UserFlowValidator.validate(c.rows(), c.phases(), "휴일 등록", null,
                    UserFlowValidator.Options.defaults(), UserFlowValidator.Mode.CONFIRM));
        }
        Path dir = Files.createDirectories(Path.of("target/userflow-parity"));
        Path in = dir.resolve("cases.json");
        Files.writeString(in, JsonUtil.toJson(input), StandardCharsets.UTF_8);
        Path script = dir.resolve("run.js");
        Files.writeString(script, """
                const M = require(process.argv[2] + '/flow-model.js');
                const R = require(process.argv[2] + '/mermaid-render.js');
                const cases = JSON.parse(require('fs').readFileSync(process.argv[3], 'utf8'));
                process.stdout.write(JSON.stringify(cases.map(c => {
                  const st = M.toStructure(c.flow, c.rows, c.phases);
                  return { structure: st, text: R.render(st, c.opts), validation: M.validate(c.rows, c.phases, c.flow.title, {}) };
                })));
                """, StandardCharsets.UTF_8);
        Process p = new ProcessBuilder("node", script.toAbsolutePath().toString(), FRONT.toString(), in.toAbsolutePath().toString())
                .redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(p.waitFor()).as(out).isZero();
        List<Object> actual = JsonUtil.toList(out);
        List<Case> cases = cases();
        for (int i = 0; i < cases.size(); i++) {
            @SuppressWarnings("unchecked")
            Map<String, Object> a = (Map<String, Object>) actual.get(i);
            String name = cases.get(i).name();
            assertThat(JsonUtil.toJson(a.get("structure"))).as(name + " structure")
                    .isEqualTo(JsonUtil.toJson(JsonUtil.parse(JsonUtil.toJson(expectedStructure.get(i)))));
            assertThat(a.get("text")).as(name + " mermaid").isEqualTo(expectedText.get(i));
            assertThat(MermaidLint.check(expectedText.get(i))).as(name + " lint").isEmpty();
            @SuppressWarnings("unchecked")
            Map<String, Object> v = (Map<String, Object>) a.get("validation");
            assertThat(issueKeys((List<?>) v.get("errors"))).as(name + " errors")
                    .isEqualTo(keys(expectedValidation.get(i).errors()));
            assertThat(issueKeys((List<?>) v.get("warnings"))).as(name + " warnings")
                    .isEqualTo(keys(expectedValidation.get(i).warnings()));
        }
    }

    @Test
    void flowModelNodeTests() throws Exception {
        Path test = FRONT.resolve("flow-model.test.js");
        assumeTrue(Files.exists(test), "flow-model.test.js not found");
        assumeTrue(nodeAvailable(), "node not on PATH");
        Process p = new ProcessBuilder("node", test.toString()).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(p.waitFor()).as(out).isZero();
        assertThat(out).contains("passed");
    }

    @Test
    void highlightDoesNotChangeOtherOutput() throws Exception {
        assumeTrue(nodeAvailable(), "node not on PATH");
        UserFlowFixtures.Raw a = UserFlowFixtures.raw();
        FlowStructure st = UserFlowStructureMapper.toStructure(UserFlowUnitTest.META, a.rows(), a.phases());
        Path dir = Files.createDirectories(Path.of("target/userflow-parity"));
        Path in = dir.resolve("highlight.json");
        Files.writeString(in, JsonUtil.toJson(st), StandardCharsets.UTF_8);
        Path script = dir.resolve("highlight.js");
        Files.writeString(script, """
                const R = require(process.argv[2] + '/mermaid-render.js');
                const st = JSON.parse(require('fs').readFileSync(process.argv[3], 'utf8'));
                const plain = R.render(st, {});
                const hl = R.renderWithMap(st, { highlightSeq: 5 });
                process.stdout.write(JSON.stringify({ plain, hl: hl.text, map: hl.parts }));
                """, StandardCharsets.UTF_8);
        Process p = new ProcessBuilder("node", script.toAbsolutePath().toString(), FRONT.toString(), in.toAbsolutePath().toString())
                .redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertThat(p.waitFor()).as(out).isZero();
        Map<String, Object> r = JsonUtil.toMap(out);
        String plain = (String) r.get("plain");
        String hl = (String) r.get("hl");
        assertThat(plain).isEqualTo(MermaidRenderer.render(st, 4, 150, null));
        assertThat(hl).contains("  rect rgba(255,214,0,0.35)\n");
        List<String> lines = new ArrayList<>(List.of(hl.split("\n", -1)));
        int at = lines.indexOf("  rect rgba(255,214,0,0.35)");
        lines.remove(at);
        int end = at + 1;
        while (!lines.get(end).equals("  end")) {
            end++;
        }
        lines.remove(end);
        assertThat(String.join("\n", lines)).isEqualTo(plain);
        assertThat(MermaidLint.check(hl)).isEmpty();
        assertThat(JsonUtil.toJson(r.get("map"))).isEqualTo("[[1,2,3,4,5,6,7,8]]");
    }

    private static List<String> keys(List<Issue> issues) {
        return issues.stream().map(i -> i.code() + ":" + i.originSeq() + ":" + i.field()).sorted().toList();
    }

    private static List<String> issueKeys(List<?> issues) {
        return issues.stream().map(o -> (Map<?, ?>) o).map(m -> m.get("code") + ":" + m.get("originSeq") + ":" + m.get("field"))
                .sorted().toList();
    }

    static boolean nodeAvailable() {
        try {
            return new ProcessBuilder("node", "--version").start().waitFor() == 0;
        } catch (Exception e) {
            return false;
        }
    }
}
