package com.testmanager.analyzer.ai.structure;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import com.testmanager.analyzer.ai.model.FlowPhase;
import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.model.FlowStep;

/**
 * Rule-based phases used when Pass 2 is off or failed (design 10.2): one phase per direct callee
 * subtree of the entry method (the entry step joins the first phase), at most 12 phases, the rest
 * merged into the last one. A flow without callees is one phase.
 */
public final class DefaultPhases {

    public static final int MAX_PHASES = 12;

    private DefaultPhases() {
    }

    /** @param label label of a step by STEP_SEQ (biz term, short description or method name) */
    public static List<FlowPhase> build(long flowId, List<FlowStep> steps, IntFunction<String> label) {
        List<FlowPhase> out = new ArrayList<>();
        if (steps.isEmpty()) {
            return out;
        }
        int last = steps.get(steps.size() - 1).getStepSeq();
        List<FlowStep> heads = new ArrayList<>();
        for (FlowStep s : steps) {
            if (s.getCallDepth() == 1) {
                heads.add(s);
            }
        }
        if (heads.isEmpty()) {
            out.add(new FlowPhase(flowId, 1, Texts.cut(label.apply(steps.get(0).getStepSeq()), 30), steps.get(0).getStepSeq(),
                    last, "흐름 전체", "RULE"));
            return out;
        }
        for (int i = 0; i < heads.size(); i++) {
            int from = i == 0 ? steps.get(0).getStepSeq() : heads.get(i).getStepSeq();
            int to = i + 1 < heads.size() ? heads.get(i + 1).getStepSeq() - 1 : last;
            if (out.size() == MAX_PHASES) {
                out.get(MAX_PHASES - 1).setToSeq(to);
                continue;
            }
            out.add(new FlowPhase(flowId, out.size() + 1, Texts.cut(label.apply(heads.get(i).getStepSeq()), 30), from, to,
                    null, "RULE"));
        }
        return out;
    }
}
