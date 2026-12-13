package com.testmanager.analyzer.ai.structure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic Mermaid sequence diagram from a {@link FlowStructure} (design 10.3). The AI never
 * writes diagram syntax: it only supplies phases and labels. The same rules are ported to
 * {@code frontend/js/mermaid-render.js} for the step-3 editor.
 *
 * <ul>
 * <li>{@code sequenceDiagram} + {@code autonumber}; participants P1, P2 … per class, {@code DB} for
 * database steps, X1 … for external targets, actor {@code U} (screen or caller)</li>
 * <li>phases as {@code rect} blocks with a {@code Note over} header</li>
 * <li>steps deeper than {@code maxDepth} are folded into "…(n단계 생략)" notes</li>
 * <li>DB writes and external calls use {@code -)}, other calls {@code ->>}; no return arrows</li>
 * <li>more than {@code maxSteps} visible steps: one diagram per group of phases, separated by
 * {@code %% ---- part i/n ----}</li>
 * </ul>
 */
public final class MermaidRenderer {

    public static final String PART_SEPARATOR = "%% ---- part ";
    private static final String[] COLORS = {"rgb(238,243,251)", "rgb(255,244,229)"};

    private MermaidRenderer() {
    }

    public static String render(FlowStructure f, int maxDepth, int maxSteps, Integer onlyPhase) {
        List<FlowStructure.Node> visible = new ArrayList<>();
        for (FlowStructure.Node n : f.steps()) {
            if (n.depth() <= maxDepth) {
                visible.add(n);
            }
        }
        List<FlowStructure.Phase> phases = f.phases();
        if (onlyPhase != null) {
            phases = phases.stream().filter(p -> p.no() == onlyPhase).toList();
            List<FlowStructure.Phase> sel = phases;
            visible = visible.stream().filter(n -> sel.stream().anyMatch(p -> p.contains(n.seq()))).toList();
        }
        List<List<FlowStructure.Phase>> parts = new ArrayList<>();
        if (visible.size() > maxSteps && phases.size() > 1) {
            List<FlowStructure.Phase> cur = new ArrayList<>();
            int count = 0;
            for (FlowStructure.Phase p : phases) {
                int n = (int) visible.stream().filter(s -> p.contains(s.seq())).count();
                if (!cur.isEmpty() && count + n > maxSteps) {
                    parts.add(cur);
                    cur = new ArrayList<>();
                    count = 0;
                }
                cur.add(p);
                count += n;
            }
            parts.add(cur);
        } else {
            parts.add(phases);
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (parts.size() > 1) {
                out.append(PART_SEPARATOR).append(i + 1).append('/').append(parts.size()).append(" ----\n");
            }
            List<FlowStructure.Phase> ps = parts.get(i);
            boolean restrict = parts.size() > 1 || onlyPhase != null;
            out.append(diagram(f, maxDepth, ps, restrict));
            if (i + 1 < parts.size()) {
                out.append('\n');
            }
        }
        return out.toString();
    }

    private static String diagram(FlowStructure f, int maxDepth, List<FlowStructure.Phase> phases, boolean restrict) {
        Map<Integer, FlowStructure.Node> bySeq = new LinkedHashMap<>();
        f.steps().forEach(n -> bySeq.put(n.seq(), n));
        Participants parts = new Participants(f);
        List<FlowStructure.Node> steps = new ArrayList<>();
        for (FlowStructure.Node n : f.steps()) {
            if (!restrict || phases.stream().anyMatch(p -> p.contains(n.seq()))) {
                steps.add(n);
            }
        }
        // participants in first-use order
        for (FlowStructure.Node n : steps) {
            if (n.depth() <= maxDepth) {
                parts.of(n);
                FlowStructure.Node parent = n.parent() == null ? null : bySeq.get(n.parent());
                if (parent != null) {
                    parts.of(parent);
                }
            }
        }
        StringBuilder sb = new StringBuilder("sequenceDiagram\n  autonumber\n");
        sb.append("  actor U as ").append(esc(parts.actorLabel())).append('\n');
        for (Map.Entry<String, String> p : parts.declared().entrySet()) {
            sb.append("  participant ").append(p.getKey()).append(" as ").append(esc(p.getValue())).append('\n');
        }
        int colour = 0;
        FlowStructure.Phase open = null;
        int hidden = 0;
        String hiddenAnchor = null;
        for (FlowStructure.Node n : steps) {
            FlowStructure.Phase ph = phaseOf(phases, n.seq());
            if (ph != open) {
                if (hidden > 0) {
                    sb.append("  Note over ").append(hiddenAnchor).append(": …(").append(hidden).append("단계 생략)\n");
                    hidden = 0;
                }
                if (open != null) {
                    sb.append("  end\n");
                }
                if (ph != null) {
                    sb.append("  rect ").append(COLORS[colour++ % COLORS.length]).append('\n');
                    String[] span = span(steps, ph, parts, bySeq, maxDepth);
                    boolean verify = steps.stream().anyMatch(s -> ph.contains(s.seq()) && "Y".equals(s.suggest()));
                    sb.append("  Note over ").append(span[0]).append(span[1] == null ? "" : "," + span[1]).append(": ")
                            .append(ph.no()).append(". ").append(esc(ph.name())).append(verify ? " [검증]" : "").append('\n');
                }
                open = ph;
            }
            if (n.depth() > maxDepth) {
                FlowStructure.Node anchor = visibleAncestor(n, bySeq, maxDepth);
                String a = anchor == null ? "U" : parts.of(anchor);
                if (hidden > 0 && !a.equals(hiddenAnchor)) {
                    sb.append("  Note over ").append(hiddenAnchor).append(": …(").append(hidden).append("단계 생략)\n");
                    hidden = 0;
                }
                hiddenAnchor = a;
                hidden++;
                continue;
            }
            if (hidden > 0) {
                sb.append("  Note over ").append(hiddenAnchor).append(": …(").append(hidden).append("단계 생략)\n");
                hidden = 0;
            }
            FlowStructure.Node parent = n.parent() == null ? null : bySeq.get(n.parent());
            String from = parent == null ? "U" : parts.of(parent);
            String to = parts.of(n);
            String label = n.label() == null || n.label().isBlank() ? n.name() : n.label();
            if (parent == null && f.url() != null) {
                String ev = f.ui().stream().map(FlowStructure.Ui::event).filter(e -> e != null && !e.isBlank()).findFirst().orElse(null);
                label = (ev == null ? "" : ev + " → ") + label + " (" + (f.httpMethod() == null ? "" : f.httpMethod() + " ") + f.url() + ")";
            }
            sb.append("  ").append(from).append(n.write() ? "-)" : "->>").append(to).append(": ").append(esc(label))
                    .append("Y".equals(n.suggest()) ? " [검증]" : "").append('\n');
            if ("REVIEW".equals(n.suggest())) {
                sb.append("  Note right of ").append(to).append(": 검토 필요\n");
            }
        }
        if (hidden > 0) {
            sb.append("  Note over ").append(hiddenAnchor).append(": …(").append(hidden).append("단계 생략)\n");
        }
        if (open != null) {
            sb.append("  end\n");
        }
        return sb.toString();
    }

    private static FlowStructure.Phase phaseOf(List<FlowStructure.Phase> phases, int seq) {
        for (FlowStructure.Phase p : phases) {
            if (p.contains(seq)) {
                return p;
            }
        }
        return null;
    }

    private static FlowStructure.Node visibleAncestor(FlowStructure.Node n, Map<Integer, FlowStructure.Node> bySeq, int maxDepth) {
        FlowStructure.Node cur = n;
        while (cur != null && cur.depth() > maxDepth) {
            cur = cur.parent() == null ? null : bySeq.get(cur.parent());
        }
        return cur;
    }

    /** First and last participant (declaration order) touched in a phase; the second is null for one. */
    private static String[] span(List<FlowStructure.Node> steps, FlowStructure.Phase ph, Participants parts,
                                 Map<Integer, FlowStructure.Node> bySeq, int maxDepth) {
        Set<String> used = new LinkedHashSet<>();
        for (FlowStructure.Node n : steps) {
            if (!ph.contains(n.seq()) || n.depth() > maxDepth) {
                continue;
            }
            FlowStructure.Node parent = n.parent() == null ? null : bySeq.get(n.parent());
            used.add(parent == null ? "U" : parts.of(parent));
            used.add(parts.of(n));
        }
        List<String> order = new ArrayList<>();
        order.add("U");
        order.addAll(parts.declared().keySet());
        List<String> hit = order.stream().filter(used::contains).toList();
        if (hit.isEmpty()) {
            return new String[] {"U", null};
        }
        return new String[] {hit.get(0), hit.size() > 1 ? hit.get(hit.size() - 1) : null};
    }

    /** Escapes text for a Mermaid label or alias: no statement separators, entities or line breaks. */
    public static String esc(String s) {
        if (s == null) {
            return "";
        }
        String t = s.replace('\r', ' ').replace('\n', ' ').replace(';', ',').replace('#', '.')
                .replace('<', '‹').replace('>', '›').replace('"', '\'').replace("%%", "%");
        return t.replaceAll("\\s+", " ").strip();
    }

    /** Participant ids in first-use order. */
    private static final class Participants {
        private final FlowStructure f;
        private final Map<String, String> idByKey = new LinkedHashMap<>();
        private final Map<String, String> labelById = new LinkedHashMap<>();
        private int p;
        private int x;

        Participants(FlowStructure f) {
            this.f = f;
        }

        String of(FlowStructure.Node n) {
            String key;
            String label;
            if (n.db()) {
                key = "DB";
                label = dbLabel();
            } else if (n.ext()) {
                key = "X:" + (n.className() == null ? n.name() : n.className());
                label = "외부: " + (n.className() == null ? n.name() : n.className());
            } else {
                key = "C:" + (n.className() == null ? n.name() : n.className());
                label = n.className() == null ? n.name() : n.className();
            }
            String id = idByKey.get(key);
            if (id == null) {
                id = key.equals("DB") ? "DB" : key.startsWith("X:") ? "X" + (++x) : "P" + (++p);
                idByKey.put(key, id);
                labelById.put(id, label);
            }
            return id;
        }

        Map<String, String> declared() {
            return labelById;
        }

        String actorLabel() {
            if (!f.ui().isEmpty()) {
                String first = "화면: " + f.ui().get(0).menuPath();
                return f.ui().size() > 1 ? first + " 외 " + (f.ui().size() - 1) + "개" : first;
            }
            return "호출자 (" + (f.entryType() == null ? "ENTRY" : f.entryType()) + ")";
        }

        private String dbLabel() {
            Set<String> tables = new LinkedHashSet<>();
            for (FlowStructure.Node n : f.steps()) {
                if (n.db() && n.tables() != null) {
                    tables.addAll(n.tables());
                }
            }
            if (tables.isEmpty()) {
                return "DB";
            }
            List<String> l = new ArrayList<>(tables);
            String head = String.join(", ", l.subList(0, Math.min(3, l.size())));
            return "DB(" + head + (l.size() > 3 ? " 외 " + (l.size() - 3) : "") + ")";
        }
    }
}
