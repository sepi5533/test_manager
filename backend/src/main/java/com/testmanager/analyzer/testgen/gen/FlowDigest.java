package com.testmanager.analyzer.testgen.gen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.ai.structure.MermaidRenderer;
import com.testmanager.analyzer.testgen.fact.TestGenFacts;

/**
 * Makes the flow readable in a scenario: calls that only read a value are left out and the same call repeated in a row
 * becomes one with its count. Only the text of the scenario changes; the confirmed flow and its steps stay as they are.
 */
final class FlowDigest {

    private FlowDigest() {
    }

    /** STEP_SEQ of the steps to leave out. A step with a description, a check, SQL or any kept child is never left out. */
    static Set<Integer> noise(TestGenFacts f) {
        Set<Integer> keptParents = new HashSet<>();
        Set<Integer> out = new HashSet<>();
        for (int i = f.getSteps().size() - 1; i >= 0; i--) { // children come after their parent
            TestGenFacts.Step s = f.getSteps().get(i);
            boolean plain = s.methodId() != null && f.getValueReaders().contains(s.methodId()) && !s.verifyPoint() && s.sqlKey() == null
                    && !s.external() && (s.bizTerm() == null || s.bizTerm().isBlank()) && !described(s);
            if (plain && !keptParents.contains(s.stepSeq())) {
                out.add(s.stepSeq());
            } else if (s.parentStepSeq() != null) {
                keptParents.add(s.parentStepSeq());
            }
        }
        return out;
    }

    /** The step name alone ("NotificationService#text") is what the rules fill in when there is no description. */
    private static boolean described(TestGenFacts.Step s) {
        return s.desc() != null && !s.desc().isBlank() && !s.desc().strip().equals(s.stepName());
    }

    /** Adds a procedure line, or counts it when it repeats the line before. */
    static final class Lines {
        private final List<String> lines = new ArrayList<>();
        private String last;
        private int count;

        void add(String line, boolean mergeable) {
            if (mergeable && line.equals(last)) {
                lines.set(lines.size() - 1, line + times(++count));
                return;
            }
            lines.add(line);
            last = mergeable ? line : null;
            count = 1;
        }

        /** "1. …" per line. */
        String numbered() {
            List<String> out = new ArrayList<>();
            for (int i = 0; i < lines.size(); i++) {
                out.add((i + 1) + ". " + lines.get(i));
            }
            return String.join("\n", out);
        }

        String text() {
            return String.join("\n", lines);
        }
    }

    private static String times(int n) {
        return " (×" + n + ")";
    }

    /** The diagram of the confirmed flow, drawn again without the noise; the confirmed text itself when nothing changes. */
    static String diagram(TestGenFacts f) {
        FlowStructure st = f.getStructure();
        String confirmed = f.getHeader().getMermaidText();
        if (st == null || confirmed == null) {
            return confirmed;
        }
        Set<Integer> noise = noise(f);
        List<FlowStructure.Node> nodes = new ArrayList<>();
        FlowStructure.Node last = null;
        int count = 1;
        for (FlowStructure.Node n : st.steps()) {
            if (noise.contains(n.seq())) {
                continue;
            }
            if (last != null && same(last, n) && phase(st, last.seq()) == phase(st, n.seq())) {
                count++;
                nodes.set(nodes.size() - 1, new FlowStructure.Node(last.seq(), last.parent(), last.depth(), last.className(), last.name(),
                        last.kind(), last.sqlType(), last.tables(), text(last) + times(count), last.suggest()));
                continue;
            }
            nodes.add(n);
            last = n;
            count = 1;
        }
        if (nodes.size() == st.steps().size()) {
            return confirmed;
        }
        return MermaidRenderer.render(new FlowStructure(st.entryType(), st.httpMethod(), st.url(), st.ui(), nodes, st.phases()),
                f.getMermaidMaxDepth(), f.getMermaidMaxSteps(), null);
    }

    private static int phase(FlowStructure st, int seq) {
        return st.phases().stream().filter(p -> p.contains(seq)).mapToInt(FlowStructure.Phase::no).findFirst().orElse(-1);
    }

    /** Next to each other under one caller in one phase, so a merged call never hides a step between. Checks stay single. */
    private static boolean same(FlowStructure.Node a, FlowStructure.Node b) {
        return a.parent() != null && a.parent().equals(b.parent()) && !"Y".equals(a.suggest()) && !"REVIEW".equals(a.suggest())
                && Objects.equals(a.suggest(), b.suggest()) && Objects.equals(a.className(), b.className())
                && Objects.equals(a.name(), b.name()) && Objects.equals(a.kind(), b.kind()) && text(a).equals(text(b));
    }

    private static String text(FlowStructure.Node n) {
        return n.label() == null || n.label().isBlank() ? String.valueOf(n.name()) : n.label();
    }
}
