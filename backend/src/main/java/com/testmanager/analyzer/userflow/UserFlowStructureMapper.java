package com.testmanager.analyzer.userflow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.testmanager.analyzer.ai.structure.FlowStructure;
import com.testmanager.analyzer.ai.structure.MermaidRenderer;
import com.testmanager.analyzer.ai.structure.StructureBuilder;
import com.testmanager.analyzer.userflow.model.UfPhase;
import com.testmanager.analyzer.userflow.model.UfRow;

/**
 * Editor state → {@link FlowStructure} (step3 7.2, 부록 C.1), the Java twin of {@code toStructure} in
 * frontend/js/flow-model.js. Included rows get seq 1..n in user order; the parent is the nearest included
 * ancestor; the depth is the root depth for parentless steps and parent depth + 1 otherwise (computed
 * through the parent chain, so a child moved before its parent (W1) still gets the right depth).
 */
public final class UserFlowStructureMapper {

    private UserFlowStructureMapper() {
    }

    public record Meta(String entryType, String httpMethod, String url, List<FlowStructure.Ui> ui) {
    }

    public static FlowStructure toStructure(Meta meta, List<UfRow> rows, List<UfPhase> phases) {
        List<UfRow> included = new ArrayList<>();
        Map<Integer, Integer> newSeq = new HashMap<>();
        Map<Integer, UfRow> byOrigin = new HashMap<>();
        int rootDepth = Integer.MAX_VALUE;
        for (UfRow r : rows) {
            byOrigin.put(r.getOriginSeq(), r);
            rootDepth = Math.min(rootDepth, r.getOriginDepth());
            if (!r.isExcluded()) {
                included.add(r);
                newSeq.put(r.getOriginSeq(), included.size());
            }
        }
        if (rootDepth == Integer.MAX_VALUE) {
            rootDepth = 0;
        }
        Integer[] parents = new Integer[included.size()];
        for (int i = 0; i < included.size(); i++) {
            Integer p = included.get(i).getOriginParentSeq();
            while (p != null && !newSeq.containsKey(p)) {
                UfRow up = byOrigin.get(p);
                p = up == null ? null : up.getOriginParentSeq();
            }
            parents[i] = p == null ? null : newSeq.get(p);
        }
        int[] depth = new int[included.size()];
        boolean[] done = new boolean[included.size()];
        for (int i = 0; i < included.size(); i++) {
            depth(i, parents, depth, done, rootDepth);
        }
        List<FlowStructure.Node> steps = new ArrayList<>();
        for (int i = 0; i < included.size(); i++) {
            UfRow r = included.get(i);
            steps.add(new FlowStructure.Node(i + 1, parents[i], depth[i], r.getClassName(), r.getStepName(), r.getCallKind(),
                    r.getSqlType(), r.getTables() == null ? List.of() : r.getTables(),
                    StructureBuilder.label(r.getBizTerm(), r.getDesc(), r.getStepName()), suggest(r)));
        }
        List<FlowStructure.Phase> outPhases = new ArrayList<>();
        for (UfPhase ph : phases) {
            int from = Integer.MAX_VALUE;
            int to = Integer.MIN_VALUE;
            for (int i = 0; i < included.size(); i++) {
                Integer no = included.get(i).getPhaseNo();
                if (no != null && no == ph.getNo()) {
                    from = Math.min(from, i + 1);
                    to = Math.max(to, i + 1);
                }
            }
            if (from != Integer.MAX_VALUE) {
                outPhases.add(new FlowStructure.Phase(ph.getNo(), ph.getName(), from, to));
            }
        }
        return new FlowStructure(meta.entryType(), meta.httpMethod(), meta.url(), meta.ui() == null ? List.of() : meta.ui(),
                steps, outPhases);
    }

    private static int depth(int i, Integer[] parents, int[] depth, boolean[] done, int rootDepth) {
        if (done[i]) {
            return depth[i];
        }
        done[i] = true; // guards against a (impossible) parent cycle
        depth[i] = parents[i] == null ? rootDepth : depth(parents[i] - 1, parents, depth, done, rootDepth) + 1;
        return depth[i];
    }

    /** verify=Y → Y; needs review and not reviewed → REVIEW; otherwise N (7.2). */
    public static String suggest(UfRow r) {
        if ("Y".equals(r.getVerify())) {
            return "Y";
        }
        return r.needsReview() && !"Y".equals(r.getReviewed()) ? "REVIEW" : "N";
    }

    public static String mermaid(Meta meta, List<UfRow> rows, List<UfPhase> phases, int maxDepth, int maxSteps) {
        return MermaidRenderer.render(toStructure(meta, rows, phases), maxDepth, maxSteps, null);
    }
}
