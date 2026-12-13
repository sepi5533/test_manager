package com.testmanager.analyzer.ai.structure;

import java.util.ArrayList;
import java.util.List;

import com.testmanager.analyzer.ai.model.FlowPhase;

/** Small helpers to assemble a {@link FlowStructure} from steps, phases and menu context (design 10.2). */
public final class StructureBuilder {

    private StructureBuilder() {
    }

    /** Message label: biz term, then the short description, then the method name. */
    public static String label(String bizTerm, String desc, String stepName) {
        if (bizTerm != null && !bizTerm.isBlank()) {
            return bizTerm.strip();
        }
        if (desc != null && !desc.isBlank()) {
            String d = desc.strip();
            return d.length() > 40 ? d.substring(0, 39) + "…" : d;
        }
        return method(stepName);
    }

    public static String className(String stepName) {
        if (stepName == null) {
            return null;
        }
        int i = stepName.indexOf('#');
        return i < 0 ? null : stepName.substring(0, i);
    }

    public static String method(String stepName) {
        if (stepName == null) {
            return "";
        }
        int i = stepName.indexOf('#');
        return i < 0 ? stepName : stepName.substring(i + 1);
    }

    public static List<FlowStructure.Phase> phases(List<FlowPhase> phases) {
        List<FlowStructure.Phase> out = new ArrayList<>();
        for (FlowPhase p : phases) {
            out.add(new FlowStructure.Phase(p.getPhaseNo(), p.getName(), p.getFromSeq(), p.getToSeq()));
        }
        return out;
    }
}
